package com.wifilens.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.wifilens.app.MainActivity
import com.wifilens.app.R
import com.wifilens.app.telemetry.TelemetryEngine
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/**
 * Hospeda a coleta durante toda a sessao (E0.7 / RNF-03).
 *
 * Sem isso o Android suspenderia os coletores com a tela bloqueada — e testes de
 * roaming e de estresse costumam rodar exatamente assim, com o aparelho na bancada
 * ou dentro da caixa de RF.
 */
@AndroidEntryPoint
class TelemetryForegroundService : Service() {

    @Inject lateinit var engine: TelemetryEngine

    private val scope = CoroutineScope(SupervisorJob())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSession()
                return START_NOT_STICKY
            }

            else -> startSession()
        }
        return START_STICKY
    }

    private fun startSession() {
        ensureChannel()
        startForeground(
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        engine.start(scope)
    }

    private fun stopSession() {
        scope.launch { engine.stop() }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        // runBlocking e aceitavel aqui: o ultimo lote do Room precisa ser gravado antes
        // de o processo poder ser recolhido, e onDestroy nao espera corrotina.
        runCatching { runBlocking { engine.stop() } }
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle(getString(R.string.telemetry_notification_title))
        .setContentText(getString(R.string.telemetry_notification_text))
        .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
        .setOngoing(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .addAction(
            0,
            getString(R.string.telemetry_notification_stop),
            PendingIntent.getService(
                this,
                1,
                Intent(this, TelemetryForegroundService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .build()

    private fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.telemetry_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "wifilens_telemetry"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.wifilens.action.STOP_SESSION"

        fun start(context: Context) {
            context.startForegroundService(Intent(context, TelemetryForegroundService::class.java))
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, TelemetryForegroundService::class.java).setAction(ACTION_STOP),
            )
        }
    }
}
