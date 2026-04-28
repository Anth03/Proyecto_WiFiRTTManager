package com.example.wi_firtttiempodeida_vuelta

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.net.wifi.rtt.RangingRequest
import android.net.wifi.rtt.RangingResult
import android.net.wifi.rtt.RangingResultCallback
import android.net.wifi.rtt.WifiRttManager
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.wi_firtttiempodeida_vuelta.ui.theme.WiFiRTTTiempoDeIdavueltaTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var wifiManager: WifiManager
    private var wifiRttManager: WifiRttManager? = null
    private var scanReceiver: BroadcastReceiver? = null
    private var onPermissionsResult: (() -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onPermissionsResult?.invoke()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            wifiRttManager = applicationContext.getSystemService(WifiRttManager::class.java)
        }

        enableEdgeToEdge()
        setContent {
            WiFiRTTTiempoDeIdavueltaTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    RttScreen(
                        modifier = Modifier.padding(innerPadding),
                        hasPermissions = hasAllRequiredPermissions(),
                        supportsRtt = supportsWifiRtt(),
                        isWifiEnabled = wifiManager.isWifiEnabled,
                        isLocationEnabled = isLocationEnabled(),
                        onRequestPermissions = { afterResult -> requestRuntimePermissions(afterResult) },
                        onRefreshEnvironment = {
                            EnvironmentState(
                                hasPermissions = hasAllRequiredPermissions(),
                                wifiEnabled = wifiManager.isWifiEnabled,
                                locationEnabled = isLocationEnabled()
                            )
                        },
                        onStartScan = { callback ->
                            startWifiScan(callback)
                        },
                        onMeasureRtt = { selected, callback ->
                            startRttMeasurement(selected, callback)
                        },
                        onClearReceiver = {
                            clearScanReceiver()
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        clearScanReceiver()
    }

    private fun requestRuntimePermissions(afterResult: () -> Unit) {
        onPermissionsResult = afterResult
        permissionLauncher.launch(requiredPermissions())
    }

    private fun requiredPermissions(): Array<String> {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        return permissions.toTypedArray()
    }

    private fun hasAllRequiredPermissions(): Boolean {
        return requiredPermissions().all { permission ->
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun supportsWifiRtt(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT) && wifiRttManager != null
    }

    private fun isLocationEnabled(): Boolean {
        val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    private fun startWifiScan(onResult: (ScanResponse) -> Unit) {
        if (!hasAllRequiredPermissions()) {
            onResult(ScanResponse(error = "Faltan permisos para escanear Wi-Fi."))
            return
        }

        if (!wifiManager.isWifiEnabled) {
            onResult(ScanResponse(error = "Activa el Wi-Fi para continuar."))
            return
        }

        if (!isLocationEnabled()) {
            onResult(ScanResponse(error = "Activa la ubicacion del dispositivo para escanear redes."))
            return
        }

        clearScanReceiver()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val success = intent?.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false) ?: false
                val networks = wifiManager.scanResults.orEmpty()
                    .filter { it.is80211mcResponder }
                    .sortedByDescending { it.level }

                clearScanReceiver()

                if (!success && networks.isEmpty()) {
                    onResult(ScanResponse(error = "No se obtuvieron resultados del escaneo."))
                } else {
                    onResult(
                        ScanResponse(
                            accessPoints = networks,
                            error = if (networks.isEmpty()) {
                                "No hay puntos de acceso compatibles con Wi-Fi RTT cerca."
                            } else {
                                null
                            }
                        )
                    )
                }
            }
        }

        scanReceiver = receiver
        val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }

        val started = wifiManager.startScan()
        if (!started) {
            clearScanReceiver()
            onResult(ScanResponse(error = "No se pudo iniciar el escaneo. Intenta nuevamente."))
        }
    }

    @SuppressLint("MissingPermission")
    private fun startRttMeasurement(
        selectedAccessPoints: List<ScanResult>,
        onResult: (RttResponse) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onResult(RttResponse(error = "Este dispositivo no soporta Wi-Fi RTT."))
            return
        }

        if (!supportsWifiRtt()) {
            onResult(RttResponse(error = "Este dispositivo no soporta Wi-Fi RTT."))
            return
        }

        if (!hasAllRequiredPermissions()) {
            onResult(RttResponse(error = "Faltan permisos para medir con Wi-Fi RTT."))
            return
        }

        if (!isLocationEnabled()) {
            onResult(RttResponse(error = "Activa la ubicacion para usar Wi-Fi RTT."))
            return
        }

        if (selectedAccessPoints.isEmpty()) {
            onResult(RttResponse(error = "Selecciona al menos un punto de acceso."))
            return
        }

        startRttMeasurementApi28(selectedAccessPoints, onResult)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private fun startRttMeasurementApi28(
        selectedAccessPoints: List<ScanResult>,
        onResult: (RttResponse) -> Unit
    ) {
        val request = RangingRequest.Builder()
            .addAccessPoints(selectedAccessPoints.take(10))
            .build()

        wifiRttManager?.startRanging(
            request,
            mainExecutor,
            object : RangingResultCallback() {
                override fun onRangingFailure(code: Int) {
                    onResult(RttResponse(error = "Fallo de medicion RTT. Codigo: $code"))
                }

                override fun onRangingResults(results: MutableList<RangingResult>) {
                    val parsedResults = results.map { result ->
                        if (result.status == RangingResult.STATUS_SUCCESS) {
                            RttMeasurement(
                                bssid = result.macAddress?.toString() ?: "Desconocido",
                                distanceMeters = result.distanceMm / 1000.0,
                                rssiDbm = result.rssi
                            )
                        } else {
                            RttMeasurement(
                                bssid = result.macAddress?.toString() ?: "Desconocido",
                                distanceMeters = null,
                                rssiDbm = null,
                                error = "Medicion invalida (status ${result.status})"
                            )
                        }
                    }
                    onResult(RttResponse(measurements = parsedResults))
                }
            }
        )
    }

    private fun clearScanReceiver() {
        scanReceiver?.let { receiver ->
            try {
                unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
                // El receiver puede haberse desregistrado antes por condiciones de carrera.
            }
        }
        scanReceiver = null
    }
}

private data class ScanResponse(
    val accessPoints: List<ScanResult> = emptyList(),
    val error: String? = null
)

private data class RttResponse(
    val measurements: List<RttMeasurement> = emptyList(),
    val error: String? = null
)

private data class RttMeasurement(
    val bssid: String,
    val distanceMeters: Double?,
    val rssiDbm: Int?,
    val error: String? = null
)

private data class EnvironmentState(
    val hasPermissions: Boolean,
    val wifiEnabled: Boolean,
    val locationEnabled: Boolean
)

@Composable
private fun RttScreen(
    modifier: Modifier = Modifier,
    hasPermissions: Boolean,
    supportsRtt: Boolean,
    isWifiEnabled: Boolean,
    isLocationEnabled: Boolean,
    onRequestPermissions: (() -> Unit) -> Unit,
    onRefreshEnvironment: () -> EnvironmentState,
    onStartScan: ((ScanResponse) -> Unit) -> Unit,
    onMeasureRtt: (List<ScanResult>, (RttResponse) -> Unit) -> Unit,
    onClearReceiver: () -> Unit
) {
    var permissionsGranted by remember { mutableStateOf(hasPermissions) }
    var wifiEnabled by remember { mutableStateOf(isWifiEnabled) }
    var locationEnabled by remember { mutableStateOf(isLocationEnabled) }
    val accessPoints = remember { mutableStateListOf<ScanResult>() }
    val selectedBssids = remember { mutableStateListOf<String>() }
    val measurements = remember { mutableStateListOf<RttMeasurement>() }

    var statusMessage by remember {
        mutableStateOf("Pulsa 'Escanear APs RTT' para buscar puntos compatibles.")
    }
    var isScanning by remember { mutableStateOf(false) }
    var isMeasuring by remember { mutableStateOf(false) }

    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Wi-Fi RTT - Tiempo de ida y vuelta",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            StatusCard(
                permissionsGranted = permissionsGranted,
                supportsRtt = supportsRtt,
                wifiEnabled = wifiEnabled,
                locationEnabled = locationEnabled
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onRequestPermissions {
                            val environment = onRefreshEnvironment()
                            permissionsGranted = environment.hasPermissions
                            wifiEnabled = environment.wifiEnabled
                            locationEnabled = environment.locationEnabled
                            statusMessage = if (permissionsGranted) {
                                "Permisos concedidos. Ya puedes escanear redes RTT."
                            } else {
                                "Permisos incompletos. La app no puede escanear ni medir sin ellos."
                            }
                        }
                    }
                ) {
                    Text("Permisos", maxLines = 1)
                }

                Button(
                    modifier = Modifier.weight(1f),
                    enabled = !isScanning,
                    onClick = {
                        isScanning = true
                        statusMessage = "Escaneando redes Wi-Fi compatibles con RTT..."
                        onStartScan { response ->
                            isScanning = false
                            accessPoints.clear()
                            accessPoints.addAll(response.accessPoints)
                            selectedBssids.retainAll(accessPoints.map { it.BSSID }.toSet())
                            statusMessage = response.error
                                ?: "Escaneo completado. APs RTT encontrados: ${response.accessPoints.size}."
                        }
                    }
                ) {
                    Text(if (isScanning) "Escaneando..." else "Escanear RTT", maxLines = 1)
                }

                Button(
                    modifier = Modifier.weight(1f),
                    enabled = !isMeasuring && selectedBssids.isNotEmpty(),
                    onClick = {
                        val selectedAps = accessPoints.filter { selectedBssids.contains(it.BSSID) }
                        isMeasuring = true
                        statusMessage = "Midiendo distancia RTT en APs seleccionados..."
                        onMeasureRtt(selectedAps) { response ->
                            isMeasuring = false
                            measurements.clear()
                            measurements.addAll(response.measurements)
                            statusMessage = response.error ?: "Medicion RTT finalizada."
                        }
                    }
                ) {
                    Text(if (isMeasuring) "Midiendo..." else "Medir", maxLines = 1)
                }
            }

            Text(text = statusMessage, style = MaterialTheme.typography.bodyMedium)

            Text(
                text = "Puntos de acceso RTT disponibles (${accessPoints.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
            ) {
                if (accessPoints.isEmpty()) {
                    item {
                        Text("No hay APs RTT cargados. Ejecuta un escaneo.")
                    }
                } else {
                    items(accessPoints, key = { it.BSSID }) { ap ->
                        val checked = selectedBssids.contains(ap.BSSID)
                        val ssid = ap.SSID.takeIf { it.isNotBlank() } ?: "SSID oculto"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) {
                                        selectedBssids.remove(ap.BSSID)
                                    } else {
                                        selectedBssids.add(ap.BSSID)
                                    }
                                }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = ssid, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${ap.BSSID} | RSSI ${ap.level} dBm | ${ap.frequency} MHz",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (!selectedBssids.contains(ap.BSSID)) selectedBssids.add(ap.BSSID)
                                    } else {
                                        selectedBssids.remove(ap.BSSID)
                                    }
                                }
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }

            Text(
                text = "Resultados de medicion",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (measurements.isEmpty()) {
                    item {
                        Text("Aun no hay mediciones. Selecciona APs y pulsa 'Medir'.")
                    }
                } else {
                    items(measurements, key = { it.bssid }) { item ->
                        MeasurementCard(item)
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onClearReceiver()
        }
    }
}

@Composable
private fun StatusCard(
    permissionsGranted: Boolean,
    supportsRtt: Boolean,
    wifiEnabled: Boolean,
    locationEnabled: Boolean
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Estado del entorno", fontWeight = FontWeight.SemiBold)
            Text("Permisos: ${if (permissionsGranted) "OK" else "Faltan"}")
            Text("Soporte RTT: ${if (supportsRtt) "Disponible" else "No disponible"}")
            Text("Wi-Fi: ${if (wifiEnabled) "Activo" else "Inactivo"}")
            Text("Ubicacion: ${if (locationEnabled) "Activa" else "Inactiva"}")
        }
    }
}

@Composable
private fun MeasurementCard(item: RttMeasurement) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = item.bssid, fontWeight = FontWeight.SemiBold)
            if (item.error != null) {
                Text(text = item.error)
            } else {
                Text(text = "Distancia: ${String.format(Locale.US, "%.2f", item.distanceMeters)} m")
                Text(text = "RSSI: ${item.rssiDbm} dBm")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RttScreenPreview() {
    WiFiRTTTiempoDeIdavueltaTheme {
        RttScreen(
            hasPermissions = true,
            supportsRtt = true,
            isWifiEnabled = true,
            isLocationEnabled = true,
            onRequestPermissions = {},
            onRefreshEnvironment = {
                EnvironmentState(
                    hasPermissions = true,
                    wifiEnabled = true,
                    locationEnabled = true
                )
            },
            onStartScan = {},
            onMeasureRtt = { _, _ -> },
            onClearReceiver = {}
        )
    }
}