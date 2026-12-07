package com.ixeken.nierika.core.data.update

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.ixeken.nierika.core.domain.model.SemVerComparator
import com.ixeken.nierika.core.domain.model.UpdateCheckCache
import com.ixeken.nierika.core.domain.model.UpdateResult
import com.ixeken.nierika.core.domain.repository.AppUpdateChecker
import com.ixeken.nierika.core.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementacion ligera del verificador de actualizaciones contra GitHub Releases.
 * Combina enfriamiento de 24 horas en arranque, peticiones condicionales ETag HTTP 304
 * y respaldo por redireccion HTTP 302 sin cuota para evitar agotar el limite anonimo
 * de 60 peticiones por hora de api.github.com sin anadir librerias de red externas.
 */
@Singleton
class GitHubUpdateCheckerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository
) : AppUpdateChecker {

    private val _availableUpdate = MutableStateFlow<UpdateResult.NewVersion?>(null)
    override val availableUpdate: StateFlow<UpdateResult.NewVersion?> = _availableUpdate.asStateFlow()

    override suspend fun checkForUpdates(forceNetwork: Boolean): UpdateResult = withContext(Dispatchers.IO) {
        val prefs = userPreferencesRepository.userPreferences.first()
        val cache = prefs.updateCheckCache
        val currentVersion = resolveInstalledVersionName()
        val nowMs = System.currentTimeMillis()

        if (!forceNetwork && cache.tagName.isNotEmpty() && !SemVerComparator.shouldRunStartupCheck(
                checkUpdateOnStart = true,
                lastCheckedAtMs = cache.lastCheckedAtMs,
                nowMs = nowMs
            )
        ) {
            return@withContext evaluateAndPublish(
                currentVersion = currentVersion,
                tagName = cache.tagName,
                releaseUrl = cache.releaseUrl.ifBlank { FALLBACK_RELEASES_URL },
                changelog = cache.changelog.ifBlank { null }
            )
        }

        if (!isNetworkAvailable()) {
            return@withContext UpdateResult.NoInternet
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URI.create(REPO_LATEST_RELEASE_API).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", GITHUB_API_VERSION)
                setRequestProperty("User-Agent", USER_AGENT)
                if (cache.etag.isNotBlank()) {
                    setRequestProperty("If-None-Match", cache.etag)
                }
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
            }

            val responseCode = connection.responseCode
            val isRateLimited = responseCode == HTTP_TOO_MANY_REQUESTS ||
                (responseCode == HttpURLConnection.HTTP_FORBIDDEN &&
                    connection.getHeaderField("X-RateLimit-Remaining") == "0")

            when {
                responseCode == HttpURLConnection.HTTP_NOT_MODIFIED && cache.tagName.isNotEmpty() -> {
                    userPreferencesRepository.saveUpdateCheckCache(cache.copy(lastCheckedAtMs = nowMs))
                    evaluateAndPublish(
                        currentVersion = currentVersion,
                        tagName = cache.tagName,
                        releaseUrl = cache.releaseUrl.ifBlank { FALLBACK_RELEASES_URL },
                        changelog = cache.changelog.ifBlank { null }
                    )
                }
                responseCode == HttpURLConnection.HTTP_OK -> {
                    val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(responseText)
                    val tagName = json.optString("tag_name", "").trim()
                    val htmlUrl = json.optString("html_url", FALLBACK_RELEASES_URL).ifBlank { FALLBACK_RELEASES_URL }
                    val body = if (json.has("body") && !json.isNull("body")) json.getString("body") else null
                    val etag = connection.getHeaderField("ETag").orEmpty()

                    if (tagName.isEmpty()) {
                        return@withContext UpdateResult.RepoNotFoundOrPrivate
                    }

                    userPreferencesRepository.saveUpdateCheckCache(
                        UpdateCheckCache(
                            etag = etag,
                            tagName = tagName,
                            releaseUrl = htmlUrl,
                            changelog = body.orEmpty(),
                            lastCheckedAtMs = nowMs
                        )
                    )

                    evaluateAndPublish(
                        currentVersion = currentVersion,
                        tagName = tagName,
                        releaseUrl = htmlUrl,
                        changelog = body
                    )
                }
                isRateLimited -> {
                    fetchViaRedirectFallback(
                        currentVersion = currentVersion,
                        cache = cache,
                        nowMs = nowMs
                    )
                }
                responseCode == HttpURLConnection.HTTP_NOT_FOUND ||
                    responseCode == HttpURLConnection.HTTP_FORBIDDEN -> {
                    UpdateResult.RepoNotFoundOrPrivate
                }
                else -> UpdateResult.NoInternet
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: IOException) {
            UpdateResult.NoInternet
        } catch (_: Exception) {
            UpdateResult.NoInternet
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Consulta la redireccion HTTP 302 de la pagina publica de lanzamientos cuando la API REST
     * supera el limite de cuota por IP, obteniendo el tag real sin descargar HTML ni gastar cuota.
     */
    private suspend fun fetchViaRedirectFallback(
        currentVersion: String,
        cache: UpdateCheckCache,
        nowMs: Long
    ): UpdateResult {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URI.create(FALLBACK_RELEASES_URL).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
            }

            val code = connection.responseCode
            val location = connection.getHeaderField("Location")
            val tagName = SemVerComparator.extractTagFromReleaseLocation(location)

            when {
                code in 300..399 && tagName != null -> {
                    val releaseUrl = location ?: FALLBACK_RELEASES_URL
                    val preservedChangelog = if (tagName.equals(cache.tagName, ignoreCase = true)) {
                        cache.changelog.ifBlank { null }
                    } else {
                        null
                    }
                    userPreferencesRepository.saveUpdateCheckCache(
                        UpdateCheckCache(
                            etag = if (tagName.equals(cache.tagName, ignoreCase = true)) cache.etag else "",
                            tagName = tagName,
                            releaseUrl = releaseUrl,
                            changelog = preservedChangelog.orEmpty(),
                            lastCheckedAtMs = nowMs
                        )
                    )
                    evaluateAndPublish(
                        currentVersion = currentVersion,
                        tagName = tagName,
                        releaseUrl = releaseUrl,
                        changelog = preservedChangelog
                    )
                }
                code == HttpURLConnection.HTTP_NOT_FOUND -> UpdateResult.RepoNotFoundOrPrivate
                else -> UpdateResult.NoInternet
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            UpdateResult.NoInternet
        } finally {
            connection?.disconnect()
        }
    }

    private fun evaluateAndPublish(
        currentVersion: String,
        tagName: String,
        releaseUrl: String,
        changelog: String?
    ): UpdateResult {
        val comparison = SemVerComparator.compare(currentVersion, tagName)
            ?: return UpdateResult.RepoNotFoundOrPrivate

        val result = when {
            comparison < 0 -> UpdateResult.NewVersion(
                version = tagName,
                releaseUrl = releaseUrl,
                changelog = changelog
            )
            comparison > 0 -> UpdateResult.FutureVersion(
                currentVersion = currentVersion,
                latestVersion = tagName
            )
            else -> UpdateResult.UpToDate(currentVersion = currentVersion)
        }

        _availableUpdate.value = result as? UpdateResult.NewVersion
        return result
    }

    private fun resolveInstalledVersionName(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: FALLBACK_VERSION_NAME

    /**
     * Valida conectividad efectiva con salida real a internet para fallar rapido sin
     * agotar timeouts de socket cuando el dispositivo esta desconectado o en portal cautivo.
     */
    private fun isNetworkAvailable(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

    companion object {
        private const val REPO_LATEST_RELEASE_API = "https://api.github.com/repos/Ixeken-Studios/nierika-app/releases/latest"
        private const val FALLBACK_RELEASES_URL = "https://github.com/Ixeken-Studios/nierika-app/releases/latest"
        private const val GITHUB_API_VERSION = "2022-11-28"
        private const val USER_AGENT = "Nierika-Gallery-App"
        private const val FALLBACK_VERSION_NAME = "1.1.1"
        private const val TIMEOUT_MS = 10_000
        private const val HTTP_TOO_MANY_REQUESTS = 429
    }
}
