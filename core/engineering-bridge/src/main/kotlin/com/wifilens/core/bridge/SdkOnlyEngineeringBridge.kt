package com.wifilens.core.bridge

import com.wifilens.core.model.SarState
import com.wifilens.core.model.TimelineEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementacao usada no Modo Padrao: nao ha host, entao nao ha telemetria privilegiada.
 *
 * Existir e o que importa — sem ela o grafo do Hilt precisaria de `@Nullable` ou de
 * checagens espalhadas pelo codigo de UI.
 */
@Singleton
class SdkOnlyEngineeringBridge @Inject constructor() : EngineeringBridge {

    private val _connected = MutableStateFlow(false)
    override val connected: StateFlow<Boolean> = _connected.asStateFlow()

    override fun events(): Flow<TimelineEvent> = emptyFlow()

    override fun sarStates(): Flow<SarState> = emptyFlow()

    override suspend fun connect() = Unit

    override suspend fun disconnect() = Unit
}
