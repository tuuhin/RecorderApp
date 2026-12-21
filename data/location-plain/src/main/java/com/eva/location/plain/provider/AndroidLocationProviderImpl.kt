package com.eva.location.plain.provider

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.core.content.getSystemService
import androidx.core.location.LocationManagerCompat
import com.eva.location.domain.BaseLocationModel
import com.eva.location.domain.exceptions.CannotFoundLastLocationException
import com.eva.location.domain.exceptions.CurrentLocationTimeoutException
import com.eva.location.domain.exceptions.LocationNotEnabledException
import com.eva.location.domain.exceptions.LocationPermissionNotFoundException
import com.eva.location.domain.exceptions.LocationProviderNotFoundException
import com.eva.location.domain.repository.LocationProvider
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

internal class AndroidLocationProviderImpl(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LocationProvider {

    private val _locationManager by lazy { context.getSystemService<LocationManager>() }

    private val _hasLocationPermission: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PermissionChecker.PERMISSION_GRANTED

    override val isLocationEnabled: Boolean
        get() = _locationManager?.let(LocationManagerCompat::isLocationEnabled) == true


    private val enabledCurrentProviders: List<String>
        get() = CURRENT_LOCATION_PROVIDERS.filter(::isProviderEnabled)

    private val enabledLastKnownProviders: List<String>
        get() = LAST_KNOWN_LOCATION_PROVIDERS.filter(::isProviderEnabled)

    override suspend fun invoke(fetchCurrentIfNotFound: Boolean): Result<BaseLocationModel> {
        return runCatching {
            val manager = _locationManager ?: throw LocationProviderNotFoundException()

            if (!_hasLocationPermission) throw LocationPermissionNotFoundException()
            if (!LocationManagerCompat.isLocationEnabled(manager))
                throw LocationNotEnabledException()

            val currentProviders = enabledCurrentProviders
            if (currentProviders.isEmpty()) throw LocationProviderNotFoundException()

            val lastKnownLocation = findLastKnownLocation(manager)
            if (lastKnownLocation != null && lastKnownLocation.isRecent)
                return@runCatching lastKnownLocation.toDomainModel()

            if (!fetchCurrentIfNotFound) {
                if (lastKnownLocation == null) throw CannotFoundLastLocationException()
                return@runCatching lastKnownLocation.toDomainModel()
            }

            val currentLocation = findCurrentLocation(manager, currentProviders)
            when {
                currentLocation != null -> currentLocation.toDomainModel()
                lastKnownLocation != null -> lastKnownLocation.toDomainModel()
                else -> throw CurrentLocationTimeoutException()
            }
        }.onFailure { err -> if (err is CancellationException) throw err }
    }

    @SuppressLint("MissingPermission")
    private fun findLastKnownLocation(manager: LocationManager): Location? =
        enabledLastKnownProviders
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }

    @SuppressLint("MissingPermission")
    private suspend fun findCurrentLocation(manager: LocationManager, providers: List<String>): Location? {
        for (provider in providers) {
            val location = try {
                manager.awaitCurrentLocation(provider)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (location != null) return location
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private suspend fun LocationManager.awaitCurrentLocation(provider: String): Location? =
        withTimeoutOrNull(CURRENT_LOCATION_TIMEOUT) {
            suspendCancellableCoroutine { continuation ->
                val cancellationSignal = CancellationSignal()
                LocationManagerCompat.getCurrentLocation(
                    this@awaitCurrentLocation,
                    provider, cancellationSignal,
                    ioDispatcher.asExecutor(),
                ) { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
                continuation.invokeOnCancellation { cancellationSignal.cancel() }
            }
        }

    private fun isProviderEnabled(provider: String): Boolean {
        val manager = _locationManager ?: return false

        return LocationManagerCompat.hasProvider(manager, provider)
            && manager.isProviderEnabled(provider)
    }

    private val Location.isRecent: Boolean
        get() = System.currentTimeMillis() - time <= MAX_LAST_KNOWN_AGE_MS

    private fun Location.toDomainModel() = BaseLocationModel(
        latitude = latitude,
        longitude = longitude,
        accuracy = if (hasAccuracy()) accuracy else .0f,
    )

    companion object {

        private const val MAX_LAST_KNOWN_AGE_MS = 10_000L
        private val CURRENT_LOCATION_TIMEOUT = 2.seconds

        private val CURRENT_LOCATION_PROVIDERS = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
        )

        private val LAST_KNOWN_LOCATION_PROVIDERS = CURRENT_LOCATION_PROVIDERS + LocationManager.PASSIVE_PROVIDER
    }
}
