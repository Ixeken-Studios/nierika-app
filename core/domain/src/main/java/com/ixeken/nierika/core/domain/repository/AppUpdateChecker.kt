package com.ixeken.nierika.core.domain.repository

import com.ixeken.nierika.core.domain.model.UpdateResult
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato minimalista para comprobar lanzamientos de Nierika en GitHub Releases
 * y compartir la ultima actualizacion detectada entre el arranque y la pantalla Acerca de
 * sin acoplar los modulos de feature a `core:data`.
 */
interface AppUpdateChecker {
    /** Ultima version nueva detectada en la sesion actual para mostrar avisos sutiles en UI. */
    val availableUpdate: StateFlow<UpdateResult.NewVersion?>

    /**
     * Consulta si existe una nueva version respecto a la compilacion instalada.
     *
     * @param forceNetwork Cuando es `true` omite el enfriamiento de 24 horas y valida contra
     * GitHub usando cache condicional ETag; cuando es `false` reutiliza el cache local vigente.
     */
    suspend fun checkForUpdates(forceNetwork: Boolean = false): UpdateResult
}
