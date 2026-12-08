package com.wifilens.core.bridge.di

import com.wifilens.core.bridge.EngineeringBridge
import com.wifilens.core.bridge.SdkOnlyEngineeringBridge
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Ponto unico de troca entre Modo Padrao e Modo Engenharia (E0.4).
 *
 * Quando o E7 entregar o cliente WebSocket, basta trocar o binding aqui — ou
 * substitui-lo por um `@Provides` que escolha em tempo de execucao conforme a
 * ponte ADB estiver ou nao respondendo.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class BridgeModule {

    @Binds
    @Singleton
    abstract fun bindEngineeringBridge(impl: SdkOnlyEngineeringBridge): EngineeringBridge
}
