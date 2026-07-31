package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.model.ShortFormPlatform
import com.example.tracker.TrackingManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FloatingBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var trackingManager: TrackingManager

    private var initialX = 0
    private var initialY = 0
    private var touchX = 0f
    private var touchY = 0f

    override fun onCreate() {
        super.onCreate()
        trackingManager = TrackingManager.getInstance(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildForegroundNotification())

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) {
            setupBubbleView()
            observeState()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ReelStop Floating Shield Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Displays floating scroll counter overlay over Instagram & YouTube"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ReelStop Anti-Scroll Shield Active")
            .setContentText("Monitoring Reel & Short scroll metrics in real time")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun setupBubbleView() {
        if (bubbleView != null) return

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80
            y = 260
        }

        // Horizontal pill container for high-visibility floating preview
        val bubbleContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(28, 16, 28, 16)
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xF00F172A.toInt()) // Sleek dark background
                setStroke(4, 0xFF6366F1.toInt()) // Glowing indigo border
                cornerRadius = 80f
            }
        }

        val iconText = TextView(this).apply {
            text = "🛡️"
            textSize = 14f
            setPadding(0, 0, 12, 0)
        }

        val badgeText = TextView(this).apply {
            id = View.generateViewId()
            text = "ReelStop Guard • 0 Scrolls"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 13f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        bubbleContainer.addView(iconText)
        bubbleContainer.addView(badgeText)
        bubbleView = bubbleContainer

        bubbleContainer.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).toInt()
                    params.y = initialY + (event.rawY - touchY).toInt()
                    try {
                        windowManager.updateViewLayout(view, params)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val deltaX = Math.abs(event.rawX - touchX)
                    val deltaY = Math.abs(event.rawY - touchY)
                    if (deltaX < 12 && deltaY < 12) {
                        // Open ReelStop App on click
                        val appIntent = Intent(this@FloatingBubbleService, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(appIntent)
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager.addView(bubbleView, params)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun observeState() {
        scope.launch {
            trackingManager.trackingState.collectLatest { state ->
                bubbleView?.let { view ->
                    val container = view as? LinearLayout ?: return@let
                    if (state.isTrackingActive) {
                        container.visibility = View.VISIBLE
                        val badge = container.getChildAt(1) as? TextView ?: return@let

                        val platformName = if (state.activePlatform == ShortFormPlatform.YOUTUBE) "Shorts" else "Reels"
                        val count = if (state.activePlatform == ShortFormPlatform.YOUTUBE) state.currentSessionShorts else state.currentSessionReels
                        val mins = state.currentSessionSeconds / 60
                        val secs = state.currentSessionSeconds % 60
                        val timeStr = String.format("%02d:%02d", mins, secs)

                        badge.text = "$platformName: $count • $timeStr"
                    } else {
                        container.visibility = View.GONE
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bubbleView?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "reelstop_overlay_channel"
        const val NOTIFICATION_ID = 2001
    }
}
