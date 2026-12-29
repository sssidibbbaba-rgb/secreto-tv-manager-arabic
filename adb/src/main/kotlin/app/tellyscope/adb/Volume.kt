// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.adb

import kotlin.math.roundToInt

/** The media stream's volume as the TV itself reports it. */
data class VolumeLevel(val index: Int, val min: Int, val max: Int) {
    /** Where [index] sits in the range: 0 at silent, 1 at the top. */
    val fraction: Float get() = if (max > min) ((index - min).toFloat() / (max - min)).coerceIn(0f, 1f) else 0f

    /** The index [fraction] of the way up the range, which is the one the TV takes. */
    fun at(fraction: Float): Int =
        if (max > min) (min + (fraction.coerceIn(0f, 1f) * (max - min))).roundToInt().coerceIn(min, max) else min
}

/**
 * The media stream's block in `dumpsys audio`, in either shape the dump has had: `Current: 7` with
 * `Min:` and `Max:` (Android 10 and older), or `Stream Volume: 7 / 0 / 15` (11 and later). Null when
 * the dump doesn't say, so the caller shows no level rather than guessing one.
 */
fun musicLevel(dump: String): VolumeLevel? {
    val start = dump.indexOf("- STREAM_MUSIC:").takeIf { it >= 0 } ?: return null
    val rest = dump.substring(start + 1)
    val end = listOf(rest.indexOf("\n- STREAM_"), rest.indexOf("\n  - STREAM_")).filter { it > 0 }.minOrNull() ?: rest.length
    val block = rest.substring(0, end)
    Regex("""Stream Volume:\s*(\d+)\s*/\s*(\d+)\s*/\s*(\d+)""").find(block)?.let {
        return VolumeLevel(it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toInt())
    }
    val index = Regex("""^\s*Current:\s*(\d+)""", RegexOption.MULTILINE).find(block)?.groupValues?.get(1)?.toIntOrNull() ?: return null
    val min = Regex("""^\s*Min:\s*(\d+)""", RegexOption.MULTILINE).find(block)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    val max = Regex("""^\s*Max:\s*(\d+)""", RegexOption.MULTILINE).find(block)?.groupValues?.get(1)?.toIntOrNull() ?: return null
    return VolumeLevel(index, min, max)
}
