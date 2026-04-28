# PRÁCTICA DE LABORATORIO
## Wi-Fi RTT (Round-Trip Time) — Medición de Distancia en Tiempo Real con Android

---

| **Institución**        | Universidad / Instituto Tecnológico                         |
|------------------------|-------------------------------------------------------------|
| **Asignatura**         | Redes Inalámbricas / Desarrollo Móvil Avanzado              |
| **Tema**               | Wi-Fi RTT — Tiempo de Ida y Vuelta                          |
| **Alumno**             | [Nombre del Estudiante]                                     |
| **Docente**            | [Nombre del Docente]                                        |
| **Fecha**              | Abril 2026                                                  |
| **Plataforma**         | Android (Kotlin + Jetpack Compose)                          |

---

## ÍNDICE

1. [Introducción](#1-introducción)
2. [Objetivos](#2-objetivos)
3. [Marco Teórico](#3-marco-teórico)
4. [Materiales y Herramientas](#4-materiales-y-herramientas)
5. [Diseño y Arquitectura de la Aplicación](#5-diseño-y-arquitectura-de-la-aplicación)
6. [Desarrollo — Procedimiento Paso a Paso](#6-desarrollo--procedimiento-paso-a-paso)
7. [Código Fuente Explicado](#7-código-fuente-explicado)
8. [Permisos y Manifiesto Android](#8-permisos-y-manifiesto-android)
9. [Resultados Esperados](#9-resultados-esperados)
10. [Análisis y Discusión](#10-análisis-y-discusión)
11. [Conclusiones](#11-conclusiones)
12. [Referencias](#12-referencias)

---

## 1. INTRODUCCIÓN

La localización en interiores (*Indoor Positioning*) representa uno de los desafíos más relevantes en el campo de las redes inalámbricas modernas. A diferencia del GPS, que funciona con precisión en exteriores, dentro de edificios la señal satelital se ve obstaculizada por paredes, techos y estructuras metálicas, lo que hace inviable su uso para aplicaciones de navegación o posicionamiento de precisión en ambientes cerrados.

**Wi-Fi RTT (Round-Trip Time)**, también conocido como **IEEE 802.11mc** o **Wi-Fi FTM (Fine Timing Measurement)**, es una tecnología de medición de distancia que aprovecha la infraestructura Wi-Fi existente para calcular la distancia entre un dispositivo móvil y los puntos de acceso (APs) cercanos. Esta tecnología fue introducida oficialmente en Android a partir de la versión **Android 9 (API 28 / Pie)** y permite medir con una precisión de **±1 a 2 metros** en condiciones normales, lo que representa una mejora significativa frente a los métodos tradicionales basados únicamente en RSSI (*Received Signal Strength Indicator*).

En esta práctica se desarrolla una aplicación Android completa que implementa Wi-Fi RTT para:

- Escanear puntos de acceso compatibles con la tecnología 802.11mc.
- Seleccionar uno o varios APs y lanzar mediciones de distancia RTT.
- Visualizar los resultados en tiempo real: distancia en metros y nivel de señal (RSSI) en dBm.
- Informar al usuario del estado del entorno (permisos, Wi-Fi, ubicación, soporte RTT).

---

## 2. OBJETIVOS

### 2.1 Objetivo General

Desarrollar una aplicación Android funcional que implemente la tecnología Wi-Fi RTT (IEEE 802.11mc) para medir la distancia entre el dispositivo y puntos de acceso Wi-Fi compatibles, comprendiendo el funcionamiento del protocolo y su implementación en el SDK de Android.

### 2.2 Objetivos Específicos

1. Comprender el principio de funcionamiento del protocolo Wi-Fi RTT / FTM (Fine Timing Measurement).
2. Implementar el flujo completo de escaneo de redes Wi-Fi usando `WifiManager` y `BroadcastReceiver`.
3. Filtrar únicamente los puntos de acceso que respondan al protocolo IEEE 802.11mc (`is80211mcResponder`).
4. Utilizar la API `WifiRttManager` (Android API 28+) para lanzar mediciones de distancia RTT.
5. Gestionar correctamente los permisos de tiempo de ejecución requeridos por Android 9+.
6. Construir una interfaz de usuario reactiva con Jetpack Compose que refleje el estado en tiempo real.
7. Analizar los resultados obtenidos y evaluar la precisión de la tecnología Wi-Fi RTT.

---

## 3. MARCO TEÓRICO

### 3.1 ¿Qué es Wi-Fi RTT?

Wi-Fi RTT (Round-Trip Time) es una tecnología de medición de distancia basada en el estándar **IEEE 802.11mc**, ratificado en 2016. También se le conoce como **Wi-Fi FTM (Fine Timing Measurement)**. El principio fundamental consiste en medir el tiempo que tarda un paquete de señal en ir del dispositivo móvil al punto de acceso y volver, similar al funcionamiento de un radar o del sonar.

**Fórmula básica de cálculo de distancia:**

```
Distancia (d) = (RTT × Velocidad de la luz) / 2

Donde:
  RTT  = Round-Trip Time (tiempo total de ida y vuelta en picosegundos)
  c    = 3 × 10⁸ m/s (velocidad de la luz)
  / 2  = se divide entre 2 porque el tiempo medido es de ida Y vuelta
```

El hardware Wi-Fi realiza esta medición con marcas de tiempo de alta precisión (a nivel de nanosegundos), lo que permite calcular distancias con una exactitud de **±1 a 2 metros**.

### 3.2 Diferencia entre Wi-Fi RTT y RSSI

| Característica          | RSSI                              | Wi-Fi RTT (IEEE 802.11mc)         |
|-------------------------|-----------------------------------|-----------------------------------|
| **Base de medición**    | Intensidad de señal               | Tiempo de vuelo de la señal       |
| **Precisión típica**    | ±3 a 10 metros                    | ±1 a 2 metros                     |
| **Afectación por obstrucciones** | Alta (paredes, interferencias) | Media (absorción de señal)   |
| **Requiere hardware especial** | No (todos los APs)          | Sí (AP compatible 802.11mc)       |
| **Disponibilidad Android** | Todas las versiones            | Android 9 (API 28) en adelante    |
| **Dirección de medición** | Unidireccional                  | Bidireccional (ida y vuelta)      |

### 3.3 ¿Qué son los AP's?

**AP** es la abreviatura de **Access Point** (Punto de Acceso). Un AP es un dispositivo de red que actúa como puerta de enlace inalámbrica, permitiendo que dispositivos con conectividad Wi-Fi se comuniquen entre sí y accedan a la red local o a Internet.

En el contexto de Wi-Fi RTT:
- Los **AP compatibles con 802.11mc** son aquellos cuyo firmware responde al protocolo FTM, permitiendo que el dispositivo móvil mida la distancia hacia ellos.
- En Android, se identifica si un AP es compatible mediante la propiedad `ScanResult.is80211mcResponder`.
- Cada AP se identifica por su **BSSID** (Basic Service Set Identifier), que es la dirección MAC del punto de acceso.
- El **SSID** (Service Set Identifier) es el nombre visible de la red Wi-Fi asociada a ese AP.

En la aplicación desarrollada, tras el escaneo, solo se listan los APs que responden al protocolo RTT, filtrando los demás que no son compatibles.

### 3.4 Arquitectura IEEE 802.11mc — Flujo de Medición FTM

```
Dispositivo Móvil                          Punto de Acceso (AP)
      |                                              |
      |---- FTM Request (solicitud) --------------->|
      |                                              | t1: marca de llegada
      |                                              | t2: marca de envío respuesta
      |<--- FTM Response (respuesta) ---------------|
      | t3: marca de llegada                         |
      |                                              |
      |---- ACK + FTM Follow-Up ------------------>|
      |                                              |
      | RTT = (t3 - t0) - (t2 - t1)                 |
      | Distancia = RTT × c / 2                      |
```

### 3.5 Posicionamiento con Múltiples APs — Trilateración

Cuando se utilizan **3 o más puntos de acceso RTT**, es posible determinar la posición 2D del dispositivo mediante **trilateración**:

- Cada AP proporciona una distancia *d*.
- Geométricamente, el dispositivo está en la intersección de tres circunferencias, cada una centrada en un AP con radio igual a la distancia medida.
- Este principio es el mismo utilizado por el GPS (con satélites en lugar de APs).

### 3.6 Android Wi-Fi RTT API

A partir de Android 9 (API 28), Google introdujo el paquete `android.net.wifi.rtt`:

| Clase / Interfaz          | Función                                                                 |
|---------------------------|-------------------------------------------------------------------------|
| `WifiRttManager`          | Servicio principal que gestiona las mediciones RTT                      |
| `RangingRequest`          | Objeto que define qué APs se van a medir (hasta 10 simultáneamente)    |
| `RangingRequest.Builder`  | Constructor del `RangingRequest`, se le añaden los APs                  |
| `RangingResultCallback`   | Interfaz de callback con `onRangingResults()` y `onRangingFailure()`    |
| `RangingResult`           | Resultado individual por AP: distancia en mm, RSSI, MAC, status        |
| `ScanResult`              | Resultado del escaneo Wi-Fi; incluye `is80211mcResponder`               |

### 3.7 Aplicaciones de Wi-Fi RTT en la Industria

- **Navegación en interiores**: Hospitales, aeropuertos, centros comerciales, museos.
- **Robótica y drones**: Posicionamiento en almacenes y fábricas (Amazon, FedEx).
- **Realidad Aumentada**: Anclar objetos virtuales en ubicaciones físicas exactas.
- **Seguridad**: Controlar zonas de acceso restringido en tiempo real.
- **Logística**: Rastreo de activos y personal en instalaciones industriales.
- **Juegos basados en localización**: Experiencias interactivas en recintos cerrados.

---

## 4. MATERIALES Y HERRAMIENTAS

### 4.1 Hardware

| Elemento                        | Especificación mínima                                      |
|---------------------------------|------------------------------------------------------------|
| Dispositivo Android             | Android 9.0 (API 28) o superior, con soporte Wi-Fi RTT    |
| Punto de acceso Wi-Fi           | Compatible con IEEE 802.11mc / FTM (ej. Google Nest WiFi) |
| Computadora de desarrollo       | Windows / macOS / Linux con al menos 8 GB RAM              |

> **Nota importante:** La mayoría de routers domésticos estándar **no** son compatibles con 802.11mc. Para pruebas reales se requiere hardware específico (Google Nest WiFi, algunos APs de Cisco, Aruba, etc.).

### 4.2 Software

| Herramienta                     | Versión utilizada         | Función                              |
|---------------------------------|---------------------------|--------------------------------------|
| Android Studio                  | Ladybug 2024.2 o superior | IDE principal de desarrollo          |
| Kotlin                          | 2.2.10                    | Lenguaje de programación             |
| Jetpack Compose BOM             | 2026.02.01                | Framework UI declarativa             |
| Android Gradle Plugin (AGP)     | 9.1.0                     | Sistema de construcción              |
| Compile SDK                     | API 36                    | SDK de compilación                   |
| Min SDK                         | API 24 (Android 7.0)      | Soporte mínimo de dispositivos       |
| Material 3 (Material You)       | Incluido en Compose BOM   | Sistema de diseño de la interfaz     |
| androidx.core-ktx               | 1.18.0                    | Extensiones Kotlin para AndroidX     |
| androidx.lifecycle-runtime-ktx  | 2.10.0                    | Ciclo de vida con coroutines         |
| JUnit 4                         | 4.13.2                    | Pruebas unitarias                    |
| Espresso                        | 3.7.0                     | Pruebas de instrumentación UI        |

---

## 5. DISEÑO Y ARQUITECTURA DE LA APLICACIÓN

### 5.1 Estructura del Proyecto

```
app/src/main/
├── AndroidManifest.xml                    ← Permisos y declaración de la Activity
└── java/com/example/wi_firtttiempodeida_vuelta/
    └── MainActivity.kt                    ← Lógica completa + UI Compose
        ├── MainActivity (ComponentActivity)
        │   ├── wifiManager                ← Acceso a la API Wi-Fi
        │   ├── wifiRttManager             ← Acceso a la API Wi-Fi RTT
        │   ├── scanReceiver               ← BroadcastReceiver para escaneos
        │   ├── startWifiScan()            ← Inicia escaneo de redes
        │   └── startRttMeasurement()      ← Inicia medición RTT
        │
        ├── RttScreen (Composable)         ← Pantalla principal
        ├── StatusCard (Composable)        ← Tarjeta de estado del entorno
        ├── MeasurementCard (Composable)   ← Tarjeta de resultado por AP
        │
        ├── ScanResponse (data class)      ← Resultado del escaneo
        ├── RttResponse (data class)       ← Resultado de la medición RTT
        ├── RttMeasurement (data class)    ← Dato de distancia por AP
        └── EnvironmentState (data class)  ← Estado del entorno (permisos, Wi-Fi)
```

### 5.2 Diagrama de Flujo General

```
┌─────────────────────────────────────────────────────────────┐
│                    INICIO DE LA APP                         │
└──────────────────────────┬──────────────────────────────────┘
                           ▼
┌─────────────────────────────────────────────────────────────┐
│         Verificar: Permisos + Wi-Fi + Ubicación + RTT       │
│                    → Mostrar StatusCard                     │
└──────────────────────────┬──────────────────────────────────┘
                           ▼
                  ┌────────────────┐
                  │  Botón Permisos│──► Solicitar permisos en runtime
                  └────────────────┘    y actualizar StatusCard
                           ▼
                  ┌────────────────┐
                  │ Botón Escanear │──► startScan() → BroadcastReceiver
                  └────────────────┘    ↳ Filtrar is80211mcResponder=true
                           ▼                ↳ Mostrar lista de APs RTT
                  ┌────────────────┐
                  │ Selección APs  │──► Checkboxes por cada AP en la lista
                  └────────────────┘
                           ▼
                  ┌────────────────┐
                  │  Botón Medir   │──► WifiRttManager.startRanging()
                  └────────────────┘    ↳ RangingResultCallback
                           ▼                ↳ distanceMm / 1000 = metros
                  ┌────────────────┐
                  │  Resultados    │──► MeasurementCard por AP
                  └────────────────┘    (Distancia en m + RSSI en dBm)
```

### 5.3 Patrón de Arquitectura

La aplicación sigue un patrón **unidireccional de datos** dentro de un único archivo, con separación clara de responsabilidades:

- **`MainActivity`** → Capa de acceso al sistema (hardware Wi-Fi, permisos, servicios Android).
- **`RttScreen` (Composable)** → Capa de presentación completamente declarativa.
- **Data classes** (`ScanResponse`, `RttResponse`, `RttMeasurement`, `EnvironmentState`) → Modelos de datos inmutables.
- **Callbacks** → Mecanismo de comunicación entre la Activity y los Composables (inyección de dependencias funcional).

---

## 6. DESARROLLO — PROCEDIMIENTO PASO A PASO

### Paso 1: Crear el Proyecto en Android Studio

1. Abrir Android Studio → **New Project**.
2. Seleccionar plantilla **Empty Activity (Compose)**.
3. Configurar:
   - **Name:** `WiFiRTT Tiempo de Ida y Vuelta`
   - **Package:** `com.example.wi_firtttiempodeida_vuelta`
   - **Language:** Kotlin
   - **Minimum SDK:** API 24 (Android 7.0)
4. Hacer clic en **Finish**.

### Paso 2: Configurar el Manifiesto (`AndroidManifest.xml`)

Agregar los permisos necesarios y la declaración del feature de hardware RTT:

```xml
<!-- Permisos de localización (obligatorios para Wi-Fi RTT) -->
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />

<!-- Permisos de Wi-Fi -->
<uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
<uses-permission android:name="android.permission.CHANGE_WIFI_STATE" />

<!-- Permiso de dispositivos cercanos (Android 13+) -->
<uses-permission android:name="android.permission.NEARBY_WIFI_DEVICES" />

<!-- Declarar soporte de hardware RTT (required=false para no excluir dispositivos) -->
<uses-feature
    android:name="android.hardware.wifi.rtt"
    android:required="false" />
```

> **¿Por qué `required="false"`?** Si se establece en `true`, Google Play filtraría la app y solo aparecería en dispositivos con hardware RTT, reduciendo el alcance de distribución. Con `false`, la app se instala en cualquier dispositivo y detecta en tiempo de ejecución si el hardware está disponible.

### Paso 3: Implementar la Activity Principal

La `MainActivity` extiende `ComponentActivity` y gestiona:

**3.1 — Solicitud de permisos en tiempo de ejecución:**
```kotlin
private val permissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
) {
    onPermissionsResult?.invoke()
}
```

**3.2 — Verificación de permisos requeridos:**
```kotlin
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
```

**3.3 — Verificar soporte RTT en tiempo de ejecución:**
```kotlin
private fun supportsWifiRtt(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
    return packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT)
        && wifiRttManager != null
}
```

### Paso 4: Escaneo de Redes Wi-Fi con Filtro RTT

```kotlin
// Registrar BroadcastReceiver para recibir resultados del escaneo
val receiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val networks = wifiManager.scanResults.orEmpty()
            .filter { it.is80211mcResponder }    // Solo APs compatibles RTT
            .sortedByDescending { it.level }     // Ordenar por intensidad de señal
        // ... notificar resultado
    }
}
// Iniciar escaneo
wifiManager.startScan()
```

### Paso 5: Medir Distancia con Wi-Fi RTT

```kotlin
val request = RangingRequest.Builder()
    .addAccessPoints(selectedAccessPoints.take(10)) // Máximo 10 APs por medición
    .build()

wifiRttManager?.startRanging(request, mainExecutor,
    object : RangingResultCallback() {
        override fun onRangingResults(results: MutableList<RangingResult>) {
            results.forEach { result ->
                if (result.status == RangingResult.STATUS_SUCCESS) {
                    val distancia = result.distanceMm / 1000.0  // Convertir mm → m
                    val rssi = result.rssi
                    // ... mostrar resultados
                }
            }
        }
        override fun onRangingFailure(code: Int) {
            // Manejar error
        }
    }
)
```

### Paso 6: Construcción de la Interfaz con Jetpack Compose

La UI se compone de tres secciones principales:

1. **`StatusCard`** → Tarjeta que muestra en tiempo real: permisos, soporte RTT, Wi-Fi activo, ubicación activa.
2. **`Row` de botones** → Tres acciones: *Solicitar Permisos*, *Escanear RTT*, *Medir*.
3. **`LazyColumn` de APs** → Lista scrolleable de puntos de acceso con checkboxes de selección.
4. **`LazyColumn` de mediciones** → Lista de `MeasurementCard` con resultados de distancia y RSSI.

---

## 7. CÓDIGO FUENTE EXPLICADO

### 7.1 Modelos de Datos

```kotlin
// Respuesta del escaneo Wi-Fi
data class ScanResponse(
    val accessPoints: List<ScanResult> = emptyList(),
    val error: String? = null  // null = éxito, String = mensaje de error
)

// Respuesta de la medición RTT
data class RttResponse(
    val measurements: List<RttMeasurement> = emptyList(),
    val error: String? = null
)

// Resultado individual por AP
data class RttMeasurement(
    val bssid: String,           // Dirección MAC del AP
    val distanceMeters: Double?, // null si la medición falló
    val rssiDbm: Int?,           // Nivel de señal en dBm
    val error: String? = null    // Descripción de error si status != SUCCESS
)

// Estado del entorno del dispositivo
data class EnvironmentState(
    val hasPermissions: Boolean,
    val wifiEnabled: Boolean,
    val locationEnabled: Boolean
)
```

### 7.2 Composable Principal — `RttScreen`

El composable `RttScreen` utiliza los siguientes estados reactivos de Compose:

| Estado                  | Tipo                           | Propósito                                          |
|-------------------------|--------------------------------|----------------------------------------------------|
| `permissionsGranted`    | `Boolean` (mutableStateOf)     | Refleja si los permisos han sido concedidos        |
| `wifiEnabled`           | `Boolean` (mutableStateOf)     | Indica si el Wi-Fi está activo                     |
| `locationEnabled`       | `Boolean` (mutableStateOf)     | Indica si la ubicación está activa                 |
| `accessPoints`          | `SnapshotStateList<ScanResult>`| Lista de APs RTT disponibles tras el escaneo       |
| `selectedBssids`        | `SnapshotStateList<String>`    | BSSIDs de los APs seleccionados para medir         |
| `measurements`          | `SnapshotStateList<RttMeasurement>` | Resultados de la última medición RTT          |
| `statusMessage`         | `String` (mutableStateOf)      | Mensaje de estado informativo para el usuario      |
| `isScanning`            | `Boolean` (mutableStateOf)     | Controla el estado del botón "Escanear"            |
| `isMeasuring`           | `Boolean` (mutableStateOf)     | Controla el estado del botón "Medir"               |

### 7.3 Gestión del Ciclo de Vida del BroadcastReceiver

```kotlin
// DisposableEffect limpia el receiver cuando el Composable se destruye
DisposableEffect(Unit) {
    onDispose {
        onClearReceiver()   // Desregistrar el BroadcastReceiver al salir
    }
}
```

Este patrón evita **fugas de memoria** (*memory leaks*) al garantizar que el `BroadcastReceiver` siempre se desregistre cuando la pantalla se destruye.

### 7.4 Conversión de Unidades

Wi-Fi RTT devuelve la distancia en **milímetros** (`distanceMm`). La conversión a metros se realiza dividiendo entre 1000:

```kotlin
val distanceMeters = result.distanceMm / 1000.0
```

El resultado se formatea con 2 decimales usando `String.format(Locale.US, "%.2f", distanceMeters)`.

---

## 8. PERMISOS Y MANIFIESTO ANDROID

### 8.1 Permisos Declarados

| Permiso                              | Versión mínima | Motivo de necesidad                                        |
|--------------------------------------|----------------|------------------------------------------------------------|
| `ACCESS_FINE_LOCATION`               | API 1          | Obligatorio para escanear redes Wi-Fi y usar RTT           |
| `ACCESS_COARSE_LOCATION`             | API 1          | Complementario para localización aproximada                |
| `ACCESS_WIFI_STATE`                  | API 1          | Leer estado del Wi-Fi y resultados de escaneo              |
| `CHANGE_WIFI_STATE`                  | API 1          | Iniciar escaneos con `WifiManager.startScan()`             |
| `NEARBY_WIFI_DEVICES`                | API 33+        | Reemplaza parte de los permisos de localización en Android 13+ |

### 8.2 Feature de Hardware

```xml
<uses-feature
    android:name="android.hardware.wifi.rtt"
    android:required="false" />
```

Declarar esta feature con `required="false"` es la práctica recomendada por Google para apps que usan RTT de forma opcional, con verificación en tiempo de ejecución mediante `PackageManager.hasSystemFeature()`.

### 8.3 Compatibilidad de Versiones

| API Level | Android   | Soporte en la App                              |
|-----------|-----------|------------------------------------------------|
| 24–27     | 7.0–8.1   | Escaneo Wi-Fi disponible, RTT no soportado     |
| 28–32     | 9.0–12    | RTT completamente soportado                    |
| 33+       | 13+       | RTT soportado + permiso NEARBY_WIFI_DEVICES    |

---

## 9. RESULTADOS ESPERADOS

### 9.1 Interfaz de Usuario

Al ejecutar la aplicación, el usuario verá:

**Pantalla principal con 4 secciones:**

```
┌────────────────────────────────────────────┐
│   Wi-Fi RTT — Tiempo de ida y vuelta       │
├────────────────────────────────────────────┤
│ Estado del entorno                         │
│  Permisos:    OK / Faltan                  │
│  Soporte RTT: Disponible / No disponible   │
│  Wi-Fi:       Activo / Inactivo            │
│  Ubicación:   Activa / Inactiva            │
├────────────────────────────────────────────┤
│ [Permisos] [Escanear RTT] [Medir]          │
├────────────────────────────────────────────┤
│ Estado: "Pulsa 'Escanear APs RTT'..."      │
├────────────────────────────────────────────┤
│ Puntos de acceso RTT disponibles (N)       │
│  ☑ SSID_Red_1  | AA:BB:CC:DD | -55 dBm    │
│  ☐ SSID_Red_2  | 11:22:33:44 | -72 dBm    │
├────────────────────────────────────────────┤
│ Resultados de medición                     │
│  AA:BB:CC:DD                               │
│  Distancia: 3.47 m                         │
│  RSSI: -55 dBm                             │
└────────────────────────────────────────────┘
```

### 9.2 Flujo de Uso Esperado

1. **Sin permisos** → StatusCard muestra "Permisos: Faltan". Los botones de escaneo y medición están disponibles pero mostrarán error descriptivo.
2. **Pulsar "Permisos"** → Android muestra el diálogo nativo de permisos.
3. **Pulsar "Escanear RTT"** → El botón cambia a "Escaneando..." y se buscan APs.
4. **Lista de APs RTT** → Se muestran solo los APs que responden 802.11mc.
5. **Seleccionar APs** → El botón "Medir" se activa.
6. **Pulsar "Medir"** → El botón cambia a "Midiendo..." y se lanza `startRanging()`.
7. **Resultados** → Aparecen tarjetas con distancia en metros y RSSI por cada AP.

### 9.3 Escenario sin Hardware RTT Compatible

En dispositivos o entornos sin APs 802.11mc:
- El escaneo devolverá una lista vacía.
- El mensaje mostrará: *"No hay puntos de acceso compatibles con Wi-Fi RTT cerca."*
- Los resultados RTT pueden devolver `status != STATUS_SUCCESS`, mostrando el error detallado.

---

## 10. ANÁLISIS Y DISCUSIÓN

### 10.1 Ventajas de Wi-Fi RTT frente a RSSI

| Aspecto                      | RSSI tradicional                  | Wi-Fi RTT                        |
|------------------------------|-----------------------------------|----------------------------------|
| Precisión                    | ±3–10 m (variable)                | ±1–2 m (condiciones normales)    |
| Consistencia                 | Baja (afectada por multi-path)    | Alta (basada en tiempo, no amplitud) |
| Infraestructura requerida    | Cualquier AP Wi-Fi                | AP compatible 802.11mc           |
| Costo de implementación      | Bajo                              | Medio-alto (hardware específico) |
| Requisito de Android         | Cualquier versión                 | API 28+ (Android 9)              |

### 10.2 Limitaciones Identificadas

1. **Disponibilidad de hardware:** El estándar 802.11mc no es universal. La mayoría de routers domésticos no lo soportan aún, aunque su adopción crece progresivamente en entornos empresariales.

2. **Degradación de señal en interiores:** Paredes de hormigón, metal y vidrio absorben y reflejan la señal Wi-Fi, lo que puede incrementar el margen de error de la medición.

3. **Número máximo de APs simultáneos:** La API `RangingRequest` limita a **10 puntos de acceso** por solicitud. Para entornos con más APs, se deben realizar múltiples solicitudes.

4. **Frecuencia de actualización:** Las mediciones no son continuas en tiempo real; deben lanzarse manualmente o mediante un temporizador.

5. **Consumo de batería:** Realizar escaneos y mediciones RTT frecuentes incrementa el consumo energético del dispositivo.

6. **Obsolescencia de `WifiManager.startScan()`:** A partir de Android 9+, esta API tiene limitaciones de frecuencia por el sistema para ahorrar batería.

### 10.3 Casos Reales de Aplicación

- **Hospital:** Los médicos y enfermeras pueden ser localizados en tiempo real en el piso correcto y la habitación correcta.
- **Almacén:** Sistemas de gestión que saben exactamente dónde están los pallets y estanterías.
- **Aeropuerto:** Guía de pasajeros dentro de terminales complejas con indicaciones paso a paso.
- **Museos:** Activación de contenido multimedia cuando el visitante se acerca a una obra específica.

---

## 11. CONCLUSIONES

1. **Wi-Fi RTT es una tecnología madura y estandarizada** (IEEE 802.11mc) que representa un avance significativo en posicionamiento en interiores, superando ampliamente la precisión de los métodos basados en RSSI.

2. **Android ofrece soporte nativo desde API 28** con una API bien estructurada (`WifiRttManager`, `RangingRequest`, `RangingResultCallback`) que facilita la integración sin necesidad de librerías externas.

3. **La gestión de permisos en Android moderno es compleja**, requiriendo verificaciones en tiempo de ejecución, manejo condicional por versión de API (TIRAMISU para `NEARBY_WIFI_DEVICES`) y retroalimentación clara al usuario.

4. **Jetpack Compose resultó ser un framework eficaz** para construir interfaces reactivas que responden dinámicamente a los cambios de estado sin necesidad de gestión manual de vistas.

5. **El filtrado de APs mediante `is80211mcResponder`** es el paso crítico para asegurar que solo se intenten mediciones RTT en puntos de acceso realmente compatibles, evitando errores innecesarios.

6. **La limitación principal de la tecnología no es el software sino el hardware disponible.** A medida que más fabricantes adopten el estándar 802.11mc en sus dispositivos de red, las aplicaciones basadas en Wi-Fi RTT se volverán más viables y comunes.

7. **La aplicación desarrollada constituye una base funcional sólida** que puede extenderse para incluir trilateración, historial de mediciones, exportación de datos, o integración con mapas de planta para posicionamiento 2D completo.

---

## 12. REFERENCIAS

1. **Google Developers.** (2024). *Wi-Fi location: ranging with RTT*. Android Developer Documentation. https://developer.android.com/develop/connectivity/wifi/wifi-rtt

2. **Google Developers.** (2024). *WifiRttManager — Android API Reference*. https://developer.android.com/reference/android/net/wifi/rtt/WifiRttManager

3. **IEEE Standards Association.** (2016). *IEEE 802.11mc — Amendment: Medium Access Control (MAC) and Physical Layer (PHY) Specifications*. https://standards.ieee.org/ieee/802.11mc/

4. **Android Developers Blog.** (2018). *Improve indoor positioning with Wi-Fi RTT in Android P*. https://android-developers.googleblog.com/2018/03/improve-indoor-positioning-with-wi-fi.html

5. **Google Developers.** (2024). *RangingRequest.Builder — Android API Reference*. https://developer.android.com/reference/android/net/wifi/rtt/RangingRequest.Builder

6. **JetBrains.** (2024). *Kotlin Documentation*. https://kotlinlang.org/docs/home.html

7. **Google Developers.** (2024). *Jetpack Compose — Overview*. https://developer.android.com/develop/ui/compose

8. **Google Developers.** (2024). *Request app permissions — Android Developers*. https://developer.android.com/training/permissions/requesting

9. **Zafari, F., Gkelias, A., & Leung, K. K.** (2019). *A Survey of Indoor Localization Systems and Technologies*. IEEE Communications Surveys & Tutorials, 21(3), 2568–2599. https://doi.org/10.1109/COMST.2019.2911558

10. **Cisek, K., Quasi, U. S., & Bhatt, M.** (2020). *Wi-Fi Round Trip Time: Enabling Indoor Positioning on Android*. Proceedings of IEEE INFOCOM Workshops.

---

*Documento elaborado como práctica académica para la asignatura de Redes Inalámbricas / Desarrollo Móvil Avanzado.*
*Fecha: Abril 2026*

