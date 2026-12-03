package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable

/**
 * Resultado inmutable de la comprobacion de versiones contra GitHub Releases.
 * Se marca como [@Immutable] para permitir saltos de recomposicion en los dialogos
 * de Compose sin evaluaciones redundantes de igualdad estructural.
 */
@Immutable
sealed interface UpdateResult {
    /** Existe un lanzamiento publico superior a la version instalada. */
    @Immutable
    data class NewVersion(
        val version: String,
        val releaseUrl: String,
        val changelog: String?
    ) : UpdateResult

    /** La version instalada coincide con el ultimo lanzamiento publico. */
    @Immutable
    data class UpToDate(val currentVersion: String) : UpdateResult

    /** La compilacion instalada va adelantada respecto al ultimo lanzamiento publico. */
    @Immutable
    data class FutureVersion(
        val currentVersion: String,
        val latestVersion: String
    ) : UpdateResult

    /** El repositorio no existe, es privado o aun no tiene un lanzamiento estable publicado. */
    @Immutable
    data object RepoNotFoundOrPrivate : UpdateResult

    /** Sin salida a internet o error transitorio de red al contactar a GitHub. */
    @Immutable
    data object NoInternet : UpdateResult
}

/**
 * Instantanea persistente del ultimo lanzamiento consultado en GitHub.
 * Conserva el encabezado ETag y la marca de tiempo para responder en cero bytes
 * mediante HTTP 304 o enfriamiento local de 24 horas sin agotar la cuota de la API.
 */
@Immutable
data class UpdateCheckCache(
    val etag: String = "",
    val tagName: String = "",
    val releaseUrl: String = "",
    val changelog: String = "",
    val lastCheckedAtMs: Long = 0L
)

/**
 * Utilidad pura de comparacion SemVer, parseo de redirecciones 302 y reglas de enfriamiento.
 * Se aisla en dominio para garantizar comportamiento determinista bajo pruebas unitarias
 * sin acoplar la logica de versiones a Android SDK ni a sockets HTTP.
 */
object SemVerComparator {

    const val DEFAULT_STARTUP_COOLDOWN_MS: Long = 24L * 60L * 60L * 1000L

    private val SEMVER_REGEX = Regex("""^(\d+)(?:\.(\d+))?(?:\.(\d+))?(?:-([0-9A-Za-z.-]+))?(?:\+[0-9A-Za-z.-]+)?$""")

    private data class ParsedVersion(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val preRelease: List<String>
    )

    /**
     * Compara la version instalada frente al tag remoto siguiendo precedencia SemVer 2.0.
     * Devuelve negativo si [latest] es mas nueva, cero si son equivalentes, positivo si
     * [current] va adelantada, o `null` cuando alguna etiqueta no es una version valida
     * para evitar falsos avisos de version futura ante respuestas vacias.
     */
    fun compare(current: String, latest: String): Int? {
        val curr = parse(current) ?: return null
        val lat = parse(latest) ?: return null

        val coreDiff = when {
            curr.major != lat.major -> curr.major.compareTo(lat.major)
            curr.minor != lat.minor -> curr.minor.compareTo(lat.minor)
            curr.patch != lat.patch -> curr.patch.compareTo(lat.patch)
            else -> 0
        }
        if (coreDiff != 0) return coreDiff

        return when {
            curr.preRelease.isEmpty() && lat.preRelease.isEmpty() -> 0
            curr.preRelease.isEmpty() -> 1
            lat.preRelease.isEmpty() -> -1
            else -> comparePreRelease(curr.preRelease, lat.preRelease)
        }
    }

    /**
     * Extrae el tag de lanzamiento desde la cabecera `Location` devuelta por
     * `https://github.com/{owner}/{repo}/releases/latest` en redirecciones HTTP 302.
     * Permite detectar versiones sin consumir cuota de `api.github.com`.
     */
    fun extractTagFromReleaseLocation(location: String?): String? {
        if (location.isNullOrBlank()) return null
        val marker = "/releases/tag/"
        val idx = location.indexOf(marker)
        if (idx == -1) return null
        val rawTag = location.substring(idx + marker.length)
            .substringBefore('?')
            .substringBefore('#')
            .trimEnd('/')
            .trim()
        return rawTag.takeIf { it.isNotEmpty() && parse(it) != null }
    }

    /**
     * Determina si la comprobacion automatica al inicio debe tocar la red respetando
     * el enfriamiento minimo de 24 horas para reducir trafico y preservar bateria.
     */
    fun shouldRunStartupCheck(
        checkUpdateOnStart: Boolean,
        lastCheckedAtMs: Long,
        nowMs: Long,
        minIntervalMs: Long = DEFAULT_STARTUP_COOLDOWN_MS
    ): Boolean {
        if (!checkUpdateOnStart) return false
        if (lastCheckedAtMs <= 0L) return true
        val elapsed = nowMs - lastCheckedAtMs
        return elapsed < 0L || elapsed >= minIntervalMs
    }

    /**
     * Evalua si el usuario decidio omitir explicitamente el tag remoto normalizando
     * el prefijo opcional `v` para evitar reapariciones por formato distinto.
     */
    fun isVersionSkipped(tagName: String, skippedVersion: String): Boolean {
        val cleanTag = normalizeTag(tagName)
        val cleanSkipped = normalizeTag(skippedVersion)
        return cleanTag.isNotEmpty() && cleanTag.equals(cleanSkipped, ignoreCase = true)
    }

    private fun normalizeTag(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    private fun parse(raw: String): ParsedVersion? {
        val cleaned = normalizeTag(raw)
        if (cleaned.isEmpty()) return null
        val match = SEMVER_REGEX.matchEntire(cleaned) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: 0
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        val preReleaseRaw = match.groupValues[4]
        val preRelease = if (preReleaseRaw.isEmpty()) emptyList() else preReleaseRaw.split(".")
        return ParsedVersion(major = major, minor = minor, patch = patch, preRelease = preRelease)
    }

    private fun comparePreRelease(curr: List<String>, lat: List<String>): Int {
        val limit = maxOf(curr.size, lat.size)
        for (i in 0 until limit) {
            val a = curr.getOrNull(i) ?: return -1
            val b = lat.getOrNull(i) ?: return 1
            if (a == b) continue
            val aNum = a.toIntOrNull()
            val bNum = b.toIntOrNull()
            val diff = when {
                aNum != null && bNum != null -> aNum.compareTo(bNum)
                aNum != null -> -1
                bNum != null -> 1
                else -> a.compareTo(b)
            }
            if (diff != 0) return diff
        }
        return 0
    }
}
