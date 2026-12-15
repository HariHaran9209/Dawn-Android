package com.hari.assistant.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hari.assistant.MainActivity
import com.hari.assistant.R
import com.hari.assistant.model.LocationTimeWindows
import com.hari.assistant.model.LocationZonePoint
import com.hari.assistant.model.TaskLocation
import com.hari.assistant.model.TodoItem
import java.time.LocalTime

data class GpsReading(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val speedMps: Float?,
    val source: String = "PHONE",
)

class LocationReminderManager(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private var activeListener: LocationListener? = null

    init {
        ensureNotificationChannel()
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownReading(): GpsReading? {
        val manager = locationManager ?: return null
        if (!hasLocationPermission()) return null
        val candidates = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
        val best = candidates.maxByOrNull { it.time } ?: return null
        return GpsReading(
            latitude = best.latitude,
            longitude = best.longitude,
            accuracyMeters = best.accuracy,
            speedMps = if (best.hasSpeed()) best.speed else null,
        )
    }

    @SuppressLint("MissingPermission")
    fun requestSingleFix(
        onFix: (GpsReading) -> Unit,
        onError: (String) -> Unit,
    ) {
        val manager = locationManager ?: run {
            onError("Location service unavailable.")
            return
        }
        if (!hasLocationPermission()) {
            onError("Location permission not granted.")
            return
        }
        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> {
                getBestLastKnownReading()?.let(onFix) ?: onError("Enable GPS/Location in phone settings.")
                return
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                manager.getCurrentLocation(
                    provider,
                    null,
                    appContext.mainExecutor,
                ) { location ->
                    if (location != null) {
                        onFix(
                            GpsReading(
                                latitude = location.latitude,
                                longitude = location.longitude,
                                accuracyMeters = location.accuracy,
                                speedMps = if (location.hasSpeed()) location.speed else null,
                            ),
                        )
                    } else {
                        getBestLastKnownReading()?.let(onFix)
                            ?: onError("Could not obtain GPS fix yet — try stepping near a window.")
                    }
                }
            }.onFailure {
                getBestLastKnownReading()?.let(onFix)
                    ?: onError(it.localizedMessage ?: "Failed to read GPS location.")
            }
        } else {
            getBestLastKnownReading()?.let(onFix)
                ?: onError("No recent GPS fix available — turn on GPS tracking briefly.")
        }
    }

    @SuppressLint("MissingPermission")
    fun startGpsTracking(
        zonePoints: List<LocationZonePoint>,
        timeWindows: LocationTimeWindows,
        isOnLeaveProvider: () -> Boolean,
        onReading: (GpsReading) -> Unit = {},
        onZoneDetected: (TaskLocation, Float?) -> Unit,
    ) {
        val manager = locationManager ?: return
        if (!hasLocationPermission()) return
        stopGpsTracking()

        if (isOnLeaveProvider()) return

        val listener = LocationListener { location ->
            if (isOnLeaveProvider()) return@LocationListener
            onReading(
                GpsReading(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyMeters = location.accuracy,
                    speedMps = if (location.hasSpeed()) location.speed else null,
                ),
            )
            val zone = evaluateSmartLocation(
                latitude = location.latitude,
                longitude = location.longitude,
                speedMps = if (location.hasSpeed()) location.speed else null,
                zonePoints = zonePoints,
                nowTime = LocalTime.now(),
                timeWindows = timeWindows,
                isOnLeave = isOnLeaveProvider(),
            )
            if (zone != null) {
                onZoneDetected(zone, if (location.hasSpeed()) location.speed else null)
            }
        }
        activeListener = listener

        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        for (provider in providers) {
            runCatching {
                if (manager.isProviderEnabled(provider)) {
                    manager.getLastKnownLocation(provider)?.let { lastKnown ->
                        onReading(
                            GpsReading(
                                latitude = lastKnown.latitude,
                                longitude = lastKnown.longitude,
                                accuracyMeters = lastKnown.accuracy,
                                speedMps = if (lastKnown.hasSpeed()) lastKnown.speed else null,
                            ),
                        )
                        val zone = evaluateSmartLocation(
                            latitude = lastKnown.latitude,
                            longitude = lastKnown.longitude,
                            speedMps = if (lastKnown.hasSpeed()) lastKnown.speed else null,
                            zonePoints = zonePoints,
                            nowTime = LocalTime.now(),
                            timeWindows = timeWindows,
                            isOnLeave = isOnLeaveProvider(),
                        )
                        if (zone != null) {
                            onZoneDetected(zone, if (lastKnown.hasSpeed()) lastKnown.speed else null)
                        }
                    }
                    manager.requestLocationUpdates(
                        provider,
                        15_000L,
                        25f,
                        listener,
                        Looper.getMainLooper(),
                    )
                }
            }
        }
    }

    fun stopGpsTracking() {
        val listener = activeListener ?: return
        runCatching {
            locationManager?.removeUpdates(listener)
        }
        activeListener = null
    }

    fun sendLocationReminderNotification(
        location: TaskLocation,
        matchingTodos: List<TodoItem>,
    ): Boolean {
        if (matchingTodos.isEmpty() || !hasNotificationPermission()) return false

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_NAVIGATE_DESTINATION, MainActivity.DEST_TODOS)
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            location.ordinal + 200,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val previewLines = matchingTodos.take(3).joinToString("\n") { "• ${it.title}" }
        val extraCount = (matchingTodos.size - 3).coerceAtLeast(0)
        val body = if (extraCount > 0) "$previewLines\n+$extraCount more" else previewLines

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("${location.reminderTitle} • ${matchingTodos.size} reminder(s)")
            .setContentText(matchingTodos.first().title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID_BASE + location.ordinal, notification)
            true
        }.getOrDefault(false)
    }

    private fun ensureNotificationChannel() {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Location Reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Reminds you of location-tagged to-dos at Home, Outside, Bus, or College."
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "location_reminders"
        private const val NOTIFICATION_ID_BASE = 4100

        private fun toMinutes(hhmm: String, fallback: Int): Int {
            val parts = hhmm.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: return fallback
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            return h * 60 + m
        }

        private fun inWindow(nowMins: Int, startMins: Int, endMins: Int): Boolean {
            return if (startMins <= endMins) {
                nowMins in startMins until endMins
            } else {
                nowMins >= startMins || nowMins < endMins
            }
        }

        private fun isInsideZone(
            latitude: Double,
            longitude: Double,
            zone: LocationZonePoint?,
        ): Boolean {
            if (zone == null || !zone.isConfigured) return false
            val results = FloatArray(1)
            Location.distanceBetween(latitude, longitude, zone.latitude, zone.longitude, results)
            return results[0] <= zone.radiusMeters
        }

        fun evaluateSmartLocation(
            latitude: Double,
            longitude: Double,
            speedMps: Float?,
            zonePoints: List<LocationZonePoint>,
            nowTime: LocalTime = LocalTime.now(),
            timeWindows: LocationTimeWindows = LocationTimeWindows(),
            isOnLeave: Boolean = false,
        ): TaskLocation? {
            if (isOnLeave) return null

            val homeZone = zonePoints.firstOrNull { it.location == TaskLocation.HOME }
            val collegeZone = zonePoints.firstOrNull { it.location == TaskLocation.COLLEGE }
            val inHome = isInsideZone(latitude, longitude, homeZone)
            val inCollege = isInsideZone(latitude, longitude, collegeZone)
            val isMovingFast = speedMps != null && speedMps >= 5.0f

            val nowMins = nowTime.hour * 60 + nowTime.minute
            val eveningStart = toMinutes(timeWindows.homeEveningStart, 18 * 60 + 30)
            val morningEnd = toMinutes(timeWindows.homeMorningEnd, 8 * 60)
            val mBusStart = toMinutes(timeWindows.morningBusStart, 8 * 60)
            val mBusEnd = toMinutes(timeWindows.morningBusEnd, 9 * 60)
            val collegeStart = toMinutes(timeWindows.collegeStart, 9 * 60)
            val collegeEnd = toMinutes(timeWindows.collegeEnd, 16 * 60 + 30)
            val eBusStart = toMinutes(timeWindows.eveningBusStart, 16 * 60 + 30)
            val eBusEnd = toMinutes(timeWindows.eveningBusEnd, 19 * 60)

            if (inWindow(nowMins, eveningStart, morningEnd)) {
                if (inWindow(nowMins, eBusStart, eBusEnd) && isMovingFast) {
                    return TaskLocation.BUS
                }
                if (homeZone?.isConfigured == true) {
                    return if (inHome) TaskLocation.HOME else TaskLocation.OUTSIDE
                }
                return if (isMovingFast) TaskLocation.BUS else TaskLocation.HOME
            }

            if (inWindow(nowMins, mBusStart, mBusEnd) || inWindow(nowMins, eBusStart, eBusEnd)) {
                if (inHome) return TaskLocation.HOME
                if (inCollege) return TaskLocation.COLLEGE
                return TaskLocation.BUS
            }

            if (inWindow(nowMins, collegeStart, collegeEnd)) {
                if (isMovingFast) return TaskLocation.BUS
                if (collegeZone?.isConfigured == true) {
                    return when {
                        inCollege -> TaskLocation.COLLEGE
                        inHome -> TaskLocation.HOME
                        else -> TaskLocation.OUTSIDE
                    }
                }
                return TaskLocation.COLLEGE
            }

            return when {
                inHome -> TaskLocation.HOME
                inCollege -> TaskLocation.COLLEGE
                else -> TaskLocation.OUTSIDE
            }
        }
    }
}
