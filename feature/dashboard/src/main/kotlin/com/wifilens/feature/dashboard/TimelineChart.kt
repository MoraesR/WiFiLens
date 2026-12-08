package com.wifilens.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.wifilens.core.model.TimelinePoint

/**
 * Grafico da Timeline Unificada: RSSI e latencia no mesmo eixo de tempo (RF-30).
 *
 * Escrito em Canvas e nao em Vico (decisao D3): os marcadores verticais de evento e a
 * escala dupla ainda vao exigir a biblioteca, mas para o MVP um desenho direto evita
 * recomposicao por frame e ja cumpre o RNF-04. A troca por Vico esta no E2.2.
 */
@Composable
fun TimelineChart(
    points: List<TimelinePoint>,
    modifier: Modifier = Modifier,
) {
    val rssiColor = MaterialTheme.colorScheme.primary
    val latencyColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Legend("RSSI (dBm)", rssiColor)
            Legend("Latência (ms)", latencyColor)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(top = 4.dp),
        ) {
            drawGrid(gridColor)
            if (points.size < 2) return@Canvas

            // RSSI tem faixa conhecida e estavel; fixa-la evita o grafico "respirar"
            // a cada amostra, o que atrapalha a leitura durante um teste de roaming.
            drawSeries(
                values = points.map { it.rssiDbm?.toFloat() },
                minValue = RSSI_FLOOR,
                maxValue = RSSI_CEILING,
                color = rssiColor,
            )

            val latencies = points.mapNotNull { it.latencyMs?.toFloat() }
            if (latencies.isNotEmpty()) {
                val maxLatency = maxOf(latencies.max(), MIN_LATENCY_SCALE)
                drawSeries(
                    values = points.map { it.latencyMs?.toFloat() },
                    minValue = 0f,
                    maxValue = maxLatency,
                    color = latencyColor,
                )
            }
        }

        val lastRssi = points.lastOrNull { it.rssiDbm != null }?.rssiDbm
        val lastLatency = points.lastOrNull { it.latencyMs != null }?.latencyMs
        Text(
            text = "Amostras: ${points.size} · RSSI ${lastRssi ?: "—"} dBm · " +
                "latência ${lastLatency?.fmt() ?: "—"} ms",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(modifier = Modifier.height(10.dp).padding(top = 4.dp)) {
            drawCircle(color = color, radius = 4f)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

private fun DrawScope.drawGrid(color: Color) {
    val lines = 4
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
    repeat(lines + 1) { index ->
        val y = size.height * index / lines
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f,
            pathEffect = dash,
        )
    }
}

/**
 * Desenha uma serie normalizada. Valores nulos interrompem a linha em vez de serem
 * interpolados — um buraco no grafico e informacao: significa amostra sem resposta.
 */
private fun DrawScope.drawSeries(
    values: List<Float?>,
    minValue: Float,
    maxValue: Float,
    color: Color,
) {
    if (values.size < 2 || maxValue <= minValue) return
    val stepX = size.width / (values.size - 1).toFloat()
    val path = Path()
    var started = false

    values.forEachIndexed { index, value ->
        if (value == null) {
            started = false
            return@forEachIndexed
        }
        val clamped = value.coerceIn(minValue, maxValue)
        val ratio = (clamped - minValue) / (maxValue - minValue)
        val x = stepX * index
        val y = size.height - (ratio * size.height)
        if (started) path.lineTo(x, y) else path.moveTo(x, y)
        started = true
    }

    drawPath(path = path, color = color, style = Stroke(width = 3f))
}

private const val RSSI_FLOOR = -100f
private const val RSSI_CEILING = -20f
private const val MIN_LATENCY_SCALE = 50f
