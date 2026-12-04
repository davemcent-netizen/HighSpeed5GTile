package com.s22u.highspeed5g

import java.io.BufferedReader
import java.io.InputStreamReader

object BandController {

    private const val BB_PREFIX =
        "BB=/data/adb/ksu/bin/busybox; [ -x \"\$BB\" ] || BB=busybox; "

    private const val CMD_QUERY =
        "${BB_PREFIX}\"\$BB\" setuidgid 1001 service call isemtelephony 52 i32 1 i32 4 i32 67121154 i32 4096"

    private const val CMD_N78_SA =
        "${BB_PREFIX}\"\$BB\" setuidgid 1001 service call isemtelephony 52 i32 1 i32 6 i32 100675842 i32 333 i32 64"

    private const val CMD_B5_N28 =
        "${BB_PREFIX}\"\$BB\" setuidgid 1001 service call isemtelephony 52 i32 1 i32 8 i32 134230274 i32 18546763 i32 64"

    private fun runSu(cmd: String): String {
        return try {
            val proc = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val out = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            proc.waitFor()
            out
        } catch (_: Exception) {
            ""
        }
    }

    /** Decodes the ASCII column from `service call` Parcel hex output. */
    private fun decodeParcelAscii(raw: String): String {
        val sb = StringBuilder()
        val regex = Regex("'([^']*)'")
        for (line in raw.lineSequence()) {
            val match = regex.find(line) ?: continue
            sb.append(match.groupValues[1])
        }
        return sb.toString()
    }

    /** Returns true if Pure n78 SA is active (n78 enabled and n28 disabled). */
    fun isPureN78Active(): Boolean {
        val decoded = decodeParcelAscii(runSu(CMD_QUERY))
        if (decoded.isEmpty()) return false
        val n78On = Regex("(?i)(n78|nr5g[^;]*78)[^;]*,1").containsMatchIn(decoded)
        val n28On = Regex("(?i)(n28|nr5g[^;]*28)[^;]*,1").containsMatchIn(decoded)
        return n78On && !n28On
    }

    /** Applies Pure n78 SA (true) or B5+n28 (false) silently in background. */
    fun setPureN78(enable: Boolean): Boolean {
        val out = runSu(if (enable) CMD_N78_SA else CMD_B5_N28)
        return out.contains("0x00000000: 00000000")
    }
}
