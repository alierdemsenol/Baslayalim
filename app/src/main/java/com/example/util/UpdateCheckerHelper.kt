/*
 * Başlayalım
 * Copyright (C) 2026 Ali Erdem Şenol
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

sealed class UpdateCheckResult {
    data object UpToDate : UpdateCheckResult()
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseUrl: String,
        val apkDownloadUrl: String?
    ) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object UpdateCheckerHelper {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/alierdemsenol/Baslayalim/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/alierdemsenol/Baslayalim/releases"

    private val ALLOWED_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "api.github.com"
    )

    fun isSafeReleaseUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            scheme == "https" && ALLOWED_HOSTS.any { host == it || host.endsWith(".$it") }
        } catch (_: Exception) {
            false
        }
    }

    fun normalizeVersion(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V").trim()
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = normalizeVersion(remoteVersion)
            .split(".", "-", "_")
            .mapNotNull { it.toIntOrNull() }
        val currentParts = normalizeVersion(currentVersion)
            .split(".", "-", "_")
            .mapNotNull { it.toIntOrNull() }
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    suspend fun checkForUpdates(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(LATEST_RELEASE_API)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Baslayalim/$currentVersion")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val obj = JSONObject(body)
            val tagName = obj.optString("tag_name", "").trim()
            val htmlUrl = obj.optString("html_url", RELEASES_PAGE_URL).trim()
                .takeIf { isSafeReleaseUrl(it) } ?: RELEASES_PAGE_URL

            var apkUrl: String? = null
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val dlUrl = asset.optString("browser_download_url", "").trim()
                    if (name.endsWith(".apk", ignoreCase = true) && isSafeReleaseUrl(dlUrl)) {
                        apkUrl = dlUrl
                        break
                    }
                }
            }

            val normalizedRemote = normalizeVersion(tagName)
            if (normalizedRemote.isNotBlank() && isNewerVersion(normalizedRemote, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    latestVersion = normalizedRemote,
                    releaseUrl = htmlUrl,
                    apkDownloadUrl = apkUrl
                )
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "network_error")
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Exception) {
            }
        }
    }
}
