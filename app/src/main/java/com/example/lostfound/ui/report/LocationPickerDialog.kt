package com.example.lostfound.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import java.util.Locale

private const val OPENFREEMAP_STYLE_URL =
    "https://tiles.openfreemap.org/styles/liberty"

// Titik awal peta diarahkan ke kawasan Universitas Brawijaya.
// Pengguna tetap harus mengetuk peta untuk memilih koordinat report.
private const val CAMPUS_DEFAULT_LATITUDE = -7.95244
private const val CAMPUS_DEFAULT_LONGITUDE = 112.61292

private data class SelectedMapPoint(
    val latitude: Double,
    val longitude: Double
)

/**
 * Dialog pemilih titik lokasi menggunakan MapLibre Native + OpenFreeMap.
 * Pengguna mengetuk peta untuk menempatkan/memindahkan satu marker.
 * Kompatibel dengan pemanggilan dari ReportFormScreen yang sudah ada.
 */
@Suppress("DEPRECATION")
@Composable
fun LocationPickerDialog(
    initialLatitude: Double? = null,
    initialLongitude: Double? = null,
    onDismiss: () -> Unit,
    onConfirm: (latitude: Double, longitude: Double) -> Unit
) {
    var selectedPoint by remember(initialLatitude, initialLongitude) {
        mutableStateOf(
            if (initialLatitude != null && initialLongitude != null) {
                SelectedMapPoint(initialLatitude, initialLongitude)
            } else {
                null
            }
        )
    }

    val latestPointCallback by rememberUpdatedState<(Double, Double) -> Unit> { latitude, longitude ->
        selectedPoint = SelectedMapPoint(latitude, longitude)
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // MapLibre harus diinisialisasi sebelum MapView dibuat.
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(null)
        }
    }

    // Teruskan lifecycle Activity ke MapView dan pastikan MapView dihancurkan
    // ketika dialog ditutup agar resource renderer tidak tertinggal.
    DisposableEffect(mapView, lifecycleOwner) {
        var isStarted = false
        var isResumed = false
        var isDestroyed = false

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (!isStarted && !isDestroyed) {
                        mapView.onStart()
                        isStarted = true
                    }
                }

                Lifecycle.Event.ON_RESUME -> {
                    if (!isStarted && !isDestroyed) {
                        mapView.onStart()
                        isStarted = true
                    }
                    if (!isResumed && !isDestroyed) {
                        mapView.onResume()
                        isResumed = true
                    }
                }

                Lifecycle.Event.ON_PAUSE -> {
                    if (isResumed && !isDestroyed) {
                        mapView.onPause()
                        isResumed = false
                    }
                }

                Lifecycle.Event.ON_STOP -> {
                    if (isResumed && !isDestroyed) {
                        mapView.onPause()
                        isResumed = false
                    }
                    if (isStarted && !isDestroyed) {
                        mapView.onStop()
                        isStarted = false
                    }
                }

                Lifecycle.Event.ON_DESTROY -> {
                    if (isResumed && !isDestroyed) {
                        mapView.onPause()
                        isResumed = false
                    }
                    if (isStarted && !isDestroyed) {
                        mapView.onStop()
                        isStarted = false
                    }
                    if (!isDestroyed) {
                        mapView.onDestroy()
                        isDestroyed = true
                    }
                }

                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (isResumed && !isDestroyed) {
                mapView.onPause()
                isResumed = false
            }
            if (isStarted && !isDestroyed) {
                mapView.onStop()
                isStarted = false
            }
            if (!isDestroyed) {
                mapView.onDestroy()
                isDestroyed = true
            }
        }
    }

    // Ambil MapLibreMap setelah MapView siap, lalu muat style OpenFreeMap.
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.setStyle(OPENFREEMAP_STYLE_URL) {
                val startLatitude = initialLatitude ?: CAMPUS_DEFAULT_LATITUDE
                val startLongitude = initialLongitude ?: CAMPUS_DEFAULT_LONGITUDE

                map.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(startLatitude, startLongitude))
                    .zoom(16.0)
                    .build()

                var selectedMarker: Marker? = null

                // Jika form sudah memiliki koordinat sebelumnya, tampilkan marker awal.
                if (initialLatitude != null && initialLongitude != null) {
                    selectedMarker = map.addMarker(
                        MarkerOptions()
                            .position(LatLng(initialLatitude, initialLongitude))
                            .title("Lokasi barang")
                    )
                }

                // Ketukan baru memindahkan marker dan mengirim koordinat ke Compose.
                map.addOnMapClickListener { tappedPoint ->
                    selectedMarker?.let { marker -> map.removeMarker(marker) }
                    selectedMarker = map.addMarker(
                        MarkerOptions()
                            .position(tappedPoint)
                            .title("Lokasi barang")
                    )

                    latestPointCallback(
                        tappedPoint.latitude,
                        tappedPoint.longitude
                    )
                    true
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .height(650.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pilih Lokasi Barang",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Geser peta, lalu ketuk titik tempat barang hilang atau ditemukan."
                )

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { mapView }
                )

                Text(
                    text = "© OpenFreeMap · © OpenMapTiles · © OpenStreetMap contributors",
                    color = Color(0xFF617087)
                )

                val coordinateText = selectedPoint?.let { point ->
                    String.format(
                        Locale.US,
                        "Latitude: %.6f\nLongitude: %.6f",
                        point.latitude,
                        point.longitude
                    )
                } ?: "Belum ada titik dipilih. Ketuk peta untuk memasang pin."

                Text(
                    text = coordinateText,
                    fontWeight = FontWeight.Medium,
                    color = if (selectedPoint == null) {
                        Color(0xFF617087)
                    } else {
                        Color(0xFF182230)
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    ) {
                        Text("Batal")
                    }

                    Button(
                        modifier = Modifier.weight(1f),
                        enabled = selectedPoint != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2563A6)
                        ),
                        onClick = {
                            selectedPoint?.let { point ->
                                onConfirm(point.latitude, point.longitude)
                            }
                        }
                    ) {
                        Text("Gunakan Lokasi")
                    }
                }
            }
        }
    }
}