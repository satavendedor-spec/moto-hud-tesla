package com.motohud.tesla

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.IBinder
import android.view.*
import android.widget.TextView
import androidx.core.app.NotificationCompat

class OverlayService : Service(), LocationListener {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private lateinit var locationManager: LocationManager

    private lateinit var rpmGauge: GaugeView
    private lateinit var speedGauge: GaugeView
    private lateinit var shiftLight: ShiftLightView
    private lateinit var txtDist: TextView
    private lateinit var txtShiftAlert: TextView
    private lateinit var gearViews: List<TextView>

    private var lastLocation: Location? = null
    private var totalMeters = 0f

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("ClickableViewAccessibility", "MissingPermission")
    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayView = LayoutInflater.from(this).inflate(R.layout.overlay_hud, null)

        rpmGauge = overlayView.findViewById(R.id.rpmGauge)
        speedGauge = overlayView.findViewById(R.id.speedGauge)
        shiftLight = overlayView.findViewById(R.id.shiftLight)
        txtDist = overlayView.findViewById(R.id.txtDist)
        txtShiftAlert = overlayView.findViewById(R.id.txtShiftAlert)
        gearViews = listOf(
            overlayView.findViewById(R.id.g1),
            overlayView.findViewById(R.id.g2),
            overlayView.findViewById(R.id.g3),
            overlayView.findViewById(R.id.g4),
            overlayView.findViewById(R.id.g5)
        )

        rpmGauge.maxValue = 11000f
        rpmGauge.redZoneStart = 8500f
        rpmGauge.unitLabel = "RPM"

        speedGauge.maxValue = 140f
        speedGauge.redZoneStart = 110f
        speedGauge.unitLabel = "km/h"

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 140 // Fica logo abaixo da barra superior da 99 sem tampar o mapa
        }

        // Permitir arrastar o painel com o dedo
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        overlayView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(overlayView, params)
                    true
                }
                else -> false
            }
        }

        overlayView.findViewById<TextView>(R.id.btnClose).setOnClickListener {
            stopSelf()
        }

        windowManager.addView(overlayView, params)
        updateTelemetry(0f)

        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 400L, 0f, this)
    }

    override fun onLocationChanged(location: Location) {
        val speedKmh = location.speed * 3.6f
        lastLocation?.let {
            val d = it.distanceTo(location)
            if (d in 1f..100f) totalMeters += d
        }
        lastLocation = location
        txtDist.text = String.format("Rodado: %.1f km", totalMeters / 1000f)
        updateTelemetry(speedKmh)
    }

    private fun updateTelemetry(speedKmh: Float) {
        speedGauge.currentValue = speedKmh

        // Estimativa de marcha (1 a 5) e relação de RPM para moto 160cc
        val (gear, ratio) = when {
            speedKmh < 24f -> 1 to 260f
            speedKmh < 44f -> 2 to 175f
            speedKmh < 65f -> 3 to 132f
            speedKmh < 88f -> 4 to 105f
            else -> 5 to 86f
        }

        val estimatedRpm = if (speedKmh < 2f) 1450f else (speedKmh * ratio).coerceIn(1500f, 10800f)
        rpmGauge.currentValue = estimatedRpm
        shiftLight.rpmRatio = (estimatedRpm - 2000f) / 7500f

        // Destaca a marcha ativa (1 a 5) em neon azul
        gearViews.forEachIndexed { index, tv ->
            if (index + 1 == gear) {
                tv.setBackgroundColor(Color.parseColor("#00B0FF"))
                tv.setTextColor(Color.WHITE)
            } else {
                tv.setBackgroundColor(Color.TRANSPARENT)
                tv.setTextColor(Color.parseColor("#606A78"))
            }
        }

        if (estimatedRpm >= 8200f && gear < 5) {
            txtShiftAlert.text = "▲ TROCAR MARCHA (${gear}→${gear + 1})"
            txtShiftAlert.setTextColor(Color.parseColor("#FF1744"))
        } else {
            txtShiftAlert.text = "MARCHA $gear ATIVA"
            txtShiftAlert.setTextColor(Color.parseColor("#00E676"))
        }
    }

    private fun startForegroundNotification() {
        val channelId = "motohud_channel"
        val channel = NotificationChannel(channelId, "MotoHUD Flutuante", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("MotoHUD Tesla Ativo")
            .setContentText("Painel flutuante rodando sobre a tela")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
        startForeground(101, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        locationManager.removeUpdates(this)
        if (::overlayView.isInitialized) windowManager.removeView(overlayView)
    }
}
