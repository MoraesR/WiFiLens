package com.wifilens.feature.dashboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wifilens.core.model.TelemetryState

/**
 * Barra de status fixa com os badges da conexao atual (RF-29).
 *
 * E a leitura de 1 segundo que o operador faz sem parar o teste: Wi-Fi 7, MLO,
 * pilha IP, Passpoint, DFS e presenca da ponte ADB.
 */
@Composable
fun StatusBadgeBar(
    state: TelemetryState,
    modifier: Modifier = Modifier,
) {
    val badges = state.badges

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (badges.isEmpty()) {
            Text(
                text = "Sem conexão Wi-Fi",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Row
        }
        badges.forEach { badge ->
            AssistChip(
                onClick = {},
                label = { Text(badge, style = MaterialTheme.typography.labelSmall) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            )
        }
    }
}
