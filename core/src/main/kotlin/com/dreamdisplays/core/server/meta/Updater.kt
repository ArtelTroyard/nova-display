package com.dreamdisplays.core.server.meta

import com.dreamdisplays.util.ModVersion
import com.dreamdisplays.util.asJsonArrayOrNull
import com.dreamdisplays.util.asJsonObjectOrNull
import com.dreamdisplays.util.json.DreamJson
import com.dreamdisplays.util.net.DreamHttpClient
import com.dreamdisplays.util.optBoolean
import com.dreamdisplays.util.optString
import org.slf4j.LoggerFactory
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Checks for updates of the mod / plugin from GitHub releases.
 */
object Updater {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * Fetches GitHub releases and stores the latest mod and plugin versions in [VersionState].
     *
     * Beta and alpha builds count only when [includeBetas] is on.
     *
     * Network errors are logged but never propagated, so a transient outage is harmless.
     */
    fun checkForUpdates(repoOwner: String, repoName: String, includeBetas: Boolean) {
        runCatching { fetchReleases(repoOwner, repoName, includeBetas) }
            .onSuccess { releases ->
                if (releases.isEmpty()) {
                    logger.warn("No releases found on GitHub. This may be due to network issues or API problems.")
                    return
                }

                val versions = releases.mapNotNull { parseVersion(it.tagName, includeBetas) }
                val latestMod = versions.maxOrNull()
                VersionState.modLatestVersion = latestMod

                VersionState.pluginLatestVersion = releases
                    .filter {
                        it.tagName.contains("spigot", ignoreCase = true) || it.tagName.contains(
                            "plugin",
                            ignoreCase = true
                        )
                    }
                    .mapNotNull { parseVersion(it.tagName, includeBetas)?.toString() }
                    .maxOrNull() ?: latestMod?.toString()
            }
            .onFailure { e ->
                val message = when (e) {
                    is UnknownHostException -> "Cannot reach GitHub (DNS resolution failed). It seems that your hosting environment cannot resolve GitHub's domain."
                    is ConnectException -> "Cannot connect to GitHub. It seems that your hosting environment is blocking connections or 443 port is closed."
                    is SocketTimeoutException -> "GitHub connection timed out. The GitHub API may be experiencing issues or your hosting environment has a very slow connection."
                    else -> "Unable to load versions from GitHub: ${e.javaClass.simpleName}: ${e.message}"
                }
                logger.warn(message)
            }
    }

    private fun fetchReleases(owner: String, repo: String, includeBetas: Boolean): List<Release> {
        val url = "https://api.github.com/repos/$owner/$repo/releases"
        val response = DreamHttpClient.execute(
            url,
            DreamHttpClient.RequestOptions(
                headers = DreamHttpClient.headersOf(
                    "Accept" to "application/vnd.github.v3+json",
                    "User-Agent" to "NovaDisplay-Updater",
                ),
                connectTimeoutMs = 10_000,
                readTimeoutMs = 10_000,
                callTimeoutMs = 10_000,
            ),
        )
        if (response.code != 200) return []

        return parseReleases(response.bodyString(), includeBetas)
    }

    /** Pre-releases are left out unless [includeBetas] is on: players shouldn't be told to install a test build. */
    internal fun parseReleases(body: String, includeBetas: Boolean): List<Release> =
        DreamJson.compact.parseToJsonElement(body)
            .asJsonArrayOrNull()
            ?.mapNotNull { element ->
                val obj = element.asJsonObjectOrNull() ?: return@mapNotNull null
                if (!includeBetas && obj.optBoolean("prerelease")) return@mapNotNull null
                Release(
                    tagName = obj.optString("tag_name").orEmpty(),
                    name = obj.optString("name").orEmpty(),
                )
            }
            ?.filter { it.tagName.isNotBlank() }
            ?: []

    internal fun parseVersion(tag: String, includeBetas: Boolean): ModVersion? =
        ModVersion.parseOrNull(tag)?.takeIf { includeBetas || it.isStable }

    data class Release(
        val tagName: String = "",
        val name: String = "",
    )
}
