package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

object LocationResolver {

  fun hasLocationPermission(context: Context): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentCoordinates(context: Context): Pair<Double, Double>? {
    if (!hasLocationPermission(context)) return null
    val appCtx = context.applicationContext
    val manager = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

    val allProviders = runCatching { manager.allProviders }.getOrDefault(emptyList())
    val enabledProviders =
      buildList {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            allProviders.contains(LocationManager.FUSED_PROVIDER) &&
            runCatching { manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
          ) {
            add(LocationManager.FUSED_PROVIDER)
          }
          if (allProviders.contains(LocationManager.NETWORK_PROVIDER) &&
            runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
          ) {
            add(LocationManager.NETWORK_PROVIDER)
          }
          if (allProviders.contains(LocationManager.GPS_PROVIDER) &&
            runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
          ) {
            add(LocationManager.GPS_PROVIDER)
          }
        }
        .distinct()

    val fallbackProviders = (enabledProviders + allProviders).distinct()
    val bestLastKnown =
      fallbackProviders
        .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
        .maxByOrNull { it.time }

    if (bestLastKnown != null && System.currentTimeMillis() - bestLastKnown.time <= 120_000L) {
      return bestLastKnown.latitude to bestLastKnown.longitude
    }

    for (provider in enabledProviders) {
      val current =
        withTimeoutOrNull(3500L) { requestCurrentFromProvider(appCtx, manager, provider) }
      if (current != null) {
        return current.latitude to current.longitude
      }
    }

    return bestLastKnown?.let { it.latitude to it.longitude }
  }

  @SuppressLint("MissingPermission")
  private suspend fun requestCurrentFromProvider(
    context: Context,
    manager: LocationManager,
    provider: String,
  ): Location? = suspendCancellableCoroutine { cont ->
    val signal = CancellationSignal()
    cont.invokeOnCancellation { signal.cancel() }
    runCatching {
        LocationManagerCompat.getCurrentLocation(
          manager,
          provider,
          signal,
          ContextCompat.getMainExecutor(context),
        ) { location ->
          if (cont.isActive) cont.resume(location)
        }
      }
      .onFailure {
        if (cont.isActive) cont.resume(null)
      }
  }

  suspend fun reverseGeocodeCity(
    context: Context,
    latitude: Double,
    longitude: Double,
  ): Pair<String, String>? =
    withContext(Dispatchers.IO) {
      if (!Geocoder.isPresent()) return@withContext null
      val geocoder = Geocoder(context.applicationContext, Locale.CHINA)
      val address: Address? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          withTimeoutOrNull(3500L) {
            suspendCancellableCoroutine { cont ->
              runCatching {
                  geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                  }
                }
                .onFailure { if (cont.isActive) cont.resume(null) }
            }
          }
        } else {
          @Suppress("DEPRECATION")
          runCatching { geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull() }.getOrNull()
        }

      address?.let { addr ->
        val rawCity =
          addr.locality?.takeIf { it.isNotBlank() }
            ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
            ?: addr.adminArea?.takeIf { it.isNotBlank() }
            ?: addr.subLocality?.takeIf { it.isNotBlank() }
        val rawProvince = addr.adminArea?.takeIf { it.isNotBlank() } ?: rawCity.orEmpty()
        if (!rawCity.isNullOrBlank()) {
          cleanChineseLocationLabel(rawCity) to cleanChineseLocationLabel(rawProvince)
        } else {
          null
        }
      }
    }

  fun cleanChineseLocationLabel(raw: String): String {
    val trimmed = raw.trim()
    return when {
      trimmed.endsWith("特别行政区") && trimmed.length > 5 -> trimmed.removeSuffix("特别行政区")
      trimmed.endsWith("自治区") && trimmed.length > 3 -> trimmed.removeSuffix("自治区")
      trimmed.endsWith("市") && trimmed.length >= 3 -> trimmed.removeSuffix("市")
      trimmed.endsWith("省") && trimmed.length >= 3 -> trimmed.removeSuffix("省")
      trimmed.endsWith("地区") && trimmed.length >= 4 -> trimmed.removeSuffix("地区")
      else -> trimmed
    }
  }
}
