// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.adb

/**
 * How a type went. [sent] is the TV's answer: true, false, or null when ADBKeyboard isn't on the TV
 * and the old path answered instead. [keyboard] says whether ADBKeyboard was there at all, so a
 * failure can be told apart from a missing app. [trace] is what the shell said on the way, kept for
 * the notice when the text doesn't land: it is the only evidence there is, since the app can't see
 * the TV's text box.
 */
data class TypeReport(val sent: Boolean?, val trace: String = "", val keyboard: Boolean = false) {
    val ok: Boolean get() = sent == true
}

/**
 * How a search went: [opened] is true only when the app it was sent to is the one on screen
 * afterwards, not merely when the shell accepted the command. [trace] is the command and what the
 * TV said, for the notice when it doesn't open.
 */
data class SearchReport(val opened: Boolean, val trace: String = "")
