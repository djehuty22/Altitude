package com.oddrelay.altitude.ui.mountain

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Rimouski, utilisée si la position n'est pas disponible. */
val DEFAULT_COORDINATES = 48.45 to -68.52

fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** Position approximative (latitude, longitude), ou null. */
@SuppressLint("MissingPermission")
suspend fun currentCoordinates(context: Context): Pair<Double, Double>? {
    if (!hasLocationPermission(context)) return null
    return withTimeoutOrNull(10_000L) {
        suspendCancellableCoroutine { continuation ->
            val cancellation = CancellationTokenSource()
            continuation.invokeOnCancellation { cancellation.cancel() }
            LocationServices.getFusedLocationProviderClient(context)
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
                .addOnCompleteListener { task ->
                    val location = if (task.isSuccessful) task.result else null
                    if (continuation.isActive) {
                        continuation.resume(location?.let { it.latitude to it.longitude })
                    }
                }
        }
    }
}
