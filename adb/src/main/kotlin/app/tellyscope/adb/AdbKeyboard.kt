// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.adb

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Base64

/**
 * Types what `input text` has no key for, anything past ASCII, through ADBKeyboard's broadcast
 * receiver: https://github.com/senzhk/ADBKeyBoard, package com.android.adbkeyboard.
 *
 * `ADB_INPUT_B64` takes the text base64-encoded as UTF-8; its `ADB_INPUT_TEXT` extra drops anything
 * past ASCII on Android 9. Two things make this delicate, both from that app's own source: the
 * receiver is registered in its input method service's `onCreate`, so the service has to be running,
 * and `onReceive` commits through `getCurrentInputConnection()` and does nothing at all, silently,
 * when that is null. So the app is made the TV's input method, the TV is given time to attach a
 * client to it, the broadcast goes out, and the keyboard is held for a moment after it so the input
 * connection can't be taken away before the commit runs. Only then is the TV's own keyboard put back.
 *
 * Everything it learns goes into the [TypeReport]'s trace: which of the three existence checks
 * answered, what the input method commands printed, and what the broadcast printed. Nothing about
 * this path is visible from the phone otherwise.
 */
class AdbKeyboard(private val session: AdbSession) {

    /**
     * Types [text] into the TV's focused text box. A null `sent` means ADBKeyboard isn't on the TV and
     * nothing was tried. Throws if the link is gone.
     */
    suspend fun type(text: String): TypeReport {
        val (there, found) = find()
        if (!there) return TypeReport(null, trace = found, keyboard = false)
        val ime = found.substringAfter("ime=").substringBefore(";").takeIf { it != "(none)" } ?: IME
        val trace = StringBuilder(found)
        val previous = session.shell("settings get secure default_input_method").output.trim()
        // His own keyboard, worked out before anything is switched and never the ADB one: a TV left on
        // a headless keyboard has no keys on screen at all, which is worse than the bug being fixed.
        val own = ownKeyboard(ime, previous)
        trace.append("; prev=").append(previous.ifEmpty { "?" }).append("; own=").append(own?.substringAfterLast('/') ?: "(none)")
        var sent = false
        try {
            if (switch(ime, trace)) {
                val out = session.shell(broadcast(text))
                sent = out.exitCode == 0
                trace.append("; bcast=").append(out.exitCode).append(' ').append(last(out.output))
                // The receiver commits on the IME's own thread, after the broadcast call has returned:
                // hold the keyboard so the connection it commits through is still there.
                if (sent) delay(HOLD)
            } else {
                trace.append("; not switched")
            }
        } finally {
            withContext(NonCancellable) { runCatching { restore(own, ime, trace) } }
        }
        return TypeReport(sent, trace.toString(), keyboard = true)
    }

    /**
     * Whether the TV has the app, and what each check said. Three, in the order that says the most:
     * the input method the system has registered (the one `ime set` needs), the package's own path,
     * and the filtered package list. Any of them saying yes counts, and all three go in the trace so
     * a check that lies can be seen.
     */
    private suspend fun find(): Pair<Boolean, String> {
        val ime = session.shell("ime list -s")
        val listed = ime.output.lineSequence().map { it.trim() }.firstOrNull { it.contains("adbkeyboard", ignoreCase = true) }
        val path = session.shell("pm path $PACKAGE")
        val pathOut = path.output.trim().lines().firstOrNull { it.isNotBlank() }.orEmpty()
        val pm = session.shell("pm list packages $PACKAGE")
        val pmOut = pm.output.trim().lines().filter { it.isNotBlank() }.joinToString(" ")
        val there = listed != null ||
            (path.exitCode == 0 && pathOut.startsWith("package:")) ||
            pmOut.split(' ').any { it == "package:$PACKAGE" }
        val said = "ime=" + (listed ?: "(none)") +
            "; path=" + path.exitCode + " " + pathOut.ifEmpty { "(none)" } +
            "; pm=" + pm.exitCode + " " + pmOut.ifEmpty { "(none)" }
        return there to said
    }

    /**
     * Makes [ime] the TV's input method and waits until the TV has it and has a client attached to it:
     * without a client the receiver's `getCurrentInputConnection()` is null and the text is dropped
     * without a word. False when the TV wouldn't take the input method at all.
     */
    private suspend fun switch(ime: String, trace: StringBuilder): Boolean {
        val enable = session.shell("ime enable $ime")
        val set = session.shell("ime set $ime")
        trace.append("; en=").append(enable.exitCode).append(" set=").append(set.exitCode).append(' ').append(last(set.output))
        if (set.exitCode != 0) return false
        var id: String? = null
        var client: String? = null
        var sees = true
        repeat(POLLS) { i ->
            val state = session.shell(DUMP).output
            id = CUR.find(state)?.groupValues?.get(1)
            client = CLIENT.find(state)?.groupValues?.get(1)?.trim()
            // A dump that names neither: this TV doesn't report it, so give it a fixed wait instead.
            if (i == 0 && !state.contains("mCurClient=") && !state.contains("mInputShown=")) sees = false
            if (id == ime && (client.attached() || !sees)) {
                trace.append("; ime=ADB@").append(i + 1).append(" client=").append(client ?: "?")
                if (!sees) delay(SETTLE)
                return true
            }
            delay(POLL_DELAY)
        }
        trace.append("; ime=").append(id ?: "?").append(" client=").append(client ?: "?")
        // The service is up even if the client line never showed: let the send try anyway.
        return id == ime
    }

    /**
     * The TV's own keyboard: the default input method when that isn't ADBKeyboard, and otherwise the
     * first real keyboard the TV lists. Read fresh each send, so a TV another build left on ADBKeyboard
     * still goes back to something with keys on screen.
     */
    private suspend fun ownKeyboard(ime: String, current: String): String? {
        if (real(current, ime)) return current
        return session.shell("ime list -s").output.lineSequence()
            .map { it.trim() }
            .firstOrNull { real(it, ime) }
    }

    /** A keyboard that shows keys: a full component name, and not ADBKeyboard. */
    private fun real(id: String, ime: String): Boolean =
        '/' in id && id != ime && !id.contains("adbkeyboard", ignoreCase = true)

    /** Puts [own] back and says in the trace whether the TV really took it. */
    private suspend fun restore(own: String?, ime: String, trace: StringBuilder) {
        if (own == null) {
            trace.append("; back=none")
            return
        }
        session.shell("ime set $own")
        var now = session.shell("settings get secure default_input_method").output.trim()
        if (now == ime) {
            // It didn't take: one more try before the TV is left without a keyboard.
            session.shell("ime set $own")
            now = session.shell("settings get secure default_input_method").output.trim()
        }
        trace.append("; back=").append(own.substringAfterLast('/')).append(if (now == own) " ok" else " -> ").append(if (now == own) "" else now.ifEmpty { "?" })
    }

    /** `ADB_INPUT_B64` with the text's UTF-8 bytes in base64; its alphabet needs no quoting. */
    private fun broadcast(text: String): String {
        val b64 = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
        return "am broadcast -a ADB_INPUT_B64 --es msg '$b64'"
    }

    private fun last(output: String): String =
        output.trim().lines().lastOrNull { it.isNotBlank() }?.trim().orEmpty().take(80)

    /** `mCurClient=...` is a ClientState; anything starting with "null" is no client. */
    private fun String?.attached(): Boolean = this != null && !startsWith("null")

    companion object {
        const val PACKAGE = "com.android.adbkeyboard"

        /** The app's input method, as `ime list` names it. */
        const val IME = "com.android.adbkeyboard/.AdbIME"

        /** The input method the TV is on, and whether it has a client to type into. */
        private const val DUMP = "dumpsys input_method 2>/dev/null | grep -E 'mCurMethodId=|mCurId=|mCurClient=|mInputShown='"

        /** `mCurId=...`, or `mCurMethodId=...` on builds that name it that way. */
        private val CUR = Regex("""mCur(?:Method)?Id=([^\s,]+)""")

        private val CLIENT = Regex("""mCurClient=(.+)$""", RegexOption.MULTILINE)

        /** Polls for the TV to take the input method and give it a client: up to 3 s. */
        private const val POLLS = 12
        private const val POLL_DELAY = 250L

        /** A TV that doesn't report its client gets this wait after the switch instead. */
        private const val SETTLE = 600L

        /** How long the keyboard stays up after the broadcast, so the commit can't be cut off. */
        private const val HOLD = 1_500L

    }
}
