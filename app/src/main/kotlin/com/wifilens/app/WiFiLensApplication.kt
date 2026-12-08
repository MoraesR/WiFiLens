package com.wifilens.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Host da injecao de dependencias (E0.4 / D5).
 *
 * Os modulos Hilt decidem em tempo de execucao entre os coletores do Modo Padrao (SDK)
 * e os do Modo Engenharia (ponte ADB), conforme RNF-02.
 */
@HiltAndroidApp
class WiFiLensApplication : Application()
