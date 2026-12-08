package com.wifilens.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wifilens.app.dashboard.DashboardViewModel
import com.wifilens.app.ui.theme.WiFiLensTheme
import com.wifilens.feature.dashboard.DashboardScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            WiFiLensTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DashboardRoute(contentPadding = innerPadding)
                }
            }
        }
    }
}

@Composable
private fun DashboardRoute(
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var permissionsGranted by remember { mutableStateOf(context.hasTelemetryPermissions()) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        // A localizacao e a unica realmente bloqueante: sem ela o Android esconde
        // SSID e BSSID e o app perde a razao de existir.
        permissionsGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!permissionsGranted) launcher.launch(requiredPermissions())
    }

    // Compartilha o arquivo exportado assim que ele fica pronto (RF-32).
    LaunchedEffect(Unit) {
        viewModel.exports.collect { export ->
            if (export.uri == null) {
                Toast.makeText(context, "Falha ao exportar: ${export.fileName}", Toast.LENGTH_LONG).show()
                return@collect
            }
            val share = Intent(Intent.ACTION_SEND).apply {
                type = export.mimeType
                putExtra(Intent.EXTRA_STREAM, export.uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(share, context.getString(R.string.export_share_title)),
            )
        }
    }

    if (!permissionsGranted) {
        PermissionGate(onRequest = { launcher.launch(requiredPermissions()) }, contentPadding = contentPadding)
        return
    }

    DashboardScreen(
        state = state,
        onToggleSession = viewModel::toggleSession,
        onManualTag = viewModel::addManualTag,
        onExportCsv = viewModel::exportCsv,
        onExportJson = viewModel::exportJson,
        contentPadding = contentPadding,
    )
}

@Composable
private fun PermissionGate(
    onRequest: () -> Unit,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = androidx.compose.ui.res.stringResource(R.string.permissions_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = androidx.compose.ui.res.stringResource(R.string.permissions_rationale),
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = onRequest) {
            Text(androidx.compose.ui.res.stringResource(R.string.permissions_grant))
        }
    }
}

/**
 * Permissoes de runtime por versao (E0.8 / RNF-01).
 *
 * NEARBY_WIFI_DEVICES so existe no Android 13+; pedi-la antes disso faz o sistema
 * devolver negacao permanente, o que trava o fluxo sem erro visivel.
 */
private fun requiredPermissions(): Array<String> = buildList {
    add(Manifest.permission.ACCESS_FINE_LOCATION)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(Manifest.permission.BLUETOOTH_SCAN)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.NEARBY_WIFI_DEVICES)
        add(Manifest.permission.POST_NOTIFICATIONS)
    }
}.toTypedArray()

private fun android.content.Context.hasTelemetryPermissions(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
