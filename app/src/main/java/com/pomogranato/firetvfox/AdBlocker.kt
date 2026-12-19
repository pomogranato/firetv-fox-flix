package com.pomogranato.firetvfox

import android.net.Uri

class AdBlocker(val hosts: Set<String>) {

    fun isBlocked(url: String): Boolean {
        val host = try {
            Uri.parse(url).host?.lowercase() ?: return false
        } catch (_: Exception) {
            return false
        }
        return hosts.any { host == it || host.endsWith(".$it") }
    }
}
