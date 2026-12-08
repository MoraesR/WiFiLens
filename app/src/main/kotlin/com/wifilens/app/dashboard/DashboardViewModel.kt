package com.wifilens.app.dashboard

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wifilens.app.service.TelemetryForegroundService
import com.wifilens.app.telemetry.TelemetryEngine
import com.wifilens.core.data.SessionExporter
import com.wifilens.core.model.TelemetryState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * Liga a UI ao motor de telemetria.
 *
 * A sessao em si vive no ForegroundService, nao aqui: girar a tela ou sair do app
 * nao pode interromper uma captura de 30 minutos (RNF-03).
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val engine: TelemetryEngine,
    private val exporter: SessionExporter,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val state: StateFlow<TelemetryState> = engine.uiState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TelemetryState())

    private val exportChannel = Channel<ExportResult>(Channel.BUFFERED)
    val exports: Flow<ExportResult> = exportChannel.receiveAsFlow()

    fun toggleSession() {
        if (state.value.running) {
            TelemetryForegroundService.stop(context)
        } else {
            TelemetryForegroundService.start(context)
        }
    }

    fun addManualTag(label: String) = engine.addManualTag(label)

    fun exportCsv() = export(Format.CSV)

    fun exportJson() = export(Format.JSON)

    private fun export(format: Format) {
        val sessionId = state.value.sessionId ?: return
        viewModelScope.launch {
            val result = runCatching {
                val directory = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(directory, "wifilens-${sessionId.take(8)}.${format.extension}")
                val rows = file.outputStream().use { stream ->
                    when (format) {
                        Format.CSV -> exporter.exportCsv(sessionId, stream)
                        Format.JSON -> exporter.exportJson(sessionId, stream)
                    }
                }
                ExportResult(
                    uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file),
                    mimeType = format.mimeType,
                    rows = rows,
                    fileName = file.name,
                )
            }.getOrElse { error ->
                ExportResult(uri = null, mimeType = format.mimeType, rows = 0, fileName = error.message ?: "falha")
            }
            exportChannel.send(result)
        }
    }

    data class ExportResult(
        val uri: Uri?,
        val mimeType: String,
        val rows: Int,
        val fileName: String,
    )

    private enum class Format(val extension: String, val mimeType: String) {
        CSV("csv", "text/csv"),
        JSON("json", "application/json"),
    }
}
