package com.example.data

import android.app.*
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AutoTrackService : Service() {
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null
    
    private var startTimestamp = 0L
    private var totalDistanceKm = 0f
    private var lastLocation: Location? = null
    private var isTracking = false

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForeground(NOTIFICATION_ID, createNotification("AutoTrack: Monitoreando viaje...", "Iniciando registro de trayecto GPS."))
        }

        PreferenceManager.saveTrackingServiceActive(applicationContext, true)

        // A second ACL_CONNECTED broadcast (e.g. a brief BT hiccup) must not reset an
        // already-running trip's distance/time counters.
        if (!isTracking) {
            isTracking = true
            startTimestamp = System.currentTimeMillis()
            totalDistanceKm = 0f
            lastLocation = null
            startLocationUpdates()
        }

        return START_STICKY
    }

    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setMinUpdateIntervalMillis(2000)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {
                    if (lastLocation != null) {
                        val distance = lastLocation!!.distanceTo(location) // in meters
                        totalDistanceKm += distance / 1000f
                    }
                    lastLocation = location
                    updateNotification(
                        "Viaje en curso: ${String.format("%.2f", totalDistanceKm)} km",
                        "Registrando coordenadas en tiempo real."
                    )
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback!!,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            Log.e("AutoTrackService", "Permission missing for location updates", e)
        }
    }

    private fun createNotification(title: String, text: String): Notification {
        val channelId = "autotrack_service_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Registro de Viajes",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(title: String, text: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, createNotification(title, text))
    }

    override fun onDestroy() {
        super.onDestroy()
        PreferenceManager.saveTrackingServiceActive(applicationContext, false)
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }

        val durationMin = ((System.currentTimeMillis() - startTimestamp) / 60000).toInt().coerceAtLeast(1)
        val finalDistance = totalDistanceKm

        // Save trip to Room
        serviceScope.launch {
            val repository = AppDatabase.getRepository(applicationContext)
            repository.insertTrip(
                Trip(
                    durationMinutes = durationMin,
                    distanceKm = finalDistance,
                    routeData = "[]",
                    fuelConsumedLiters = finalDistance * 0.08f, // Avg 8L/100km
                    ecoScore = (85..100).random()
                )
            )
            
            // Trigger completion notification
            triggerTripFinishedNotification(applicationContext, finalDistance, durationMin)
        }
    }

    private fun triggerTripFinishedNotification(context: Context, distance: Float, duration: Int) {
        val channelId = "drivesync_bt_channel"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // NotificationManager silently drops any notification posted against a channel that was
        // never created (no crash, no log) — this channel must exist before notify() is called.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Viajes Finalizados", NotificationManager.IMPORTANCE_HIGH)
            )
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("🚗 Viaje Finalizado")
            .setContentText("Recorrido: ${String.format("%.2f", distance)} km en $duration min.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(2020, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 5005
    }
}
