package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
    private var bubbleContainer: LinearLayout? = null
    private var compactView: LinearLayout? = null
    private var expandedView: LinearLayout? = null
    private var badgeText: TextView? = null
    private var hudTitleText: TextView? = null
    private var hudSubtitleText: TextView? = null
    private var hudPauseBtn: TextView? = null

    private var lockoutOverlayView: View? = null
    private var lockoutTimerTextView: TextView? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var trackingManager: TrackingManager

    private var isExpanded = false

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
            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            setupBubbleView(layoutType)
            setupLockoutOverlayView(layoutType)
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
                description = "Displays live floating scroll counter overlay over Instagram Reels & YouTube Shorts"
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
            .setContentTitle("ReelStop Floating Shield Active")
            .setContentText("Displaying live scroll counter over Reels & Shorts")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun setupBubbleView(layoutType: Int) {
        if (bubbleContainer != null) return

        val windowParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 60
            y = 220
        }

        // Parent container holding both Compact and Expanded HUD views
        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            visibility = View.VISIBLE
        }

        // --- COMPACT BUBBLE VIEW (BrainPal Style) ---
        compactView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(42, 24, 42, 24)
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.VISIBLE
            background = GradientDrawable().apply {
                setColor(0xEE2A1B12.toInt()) // Deep Warm Dark Espresso
                setStroke(5, 0xFFEAB308.toInt()) // Thicker Warm Golden Accent
                cornerRadius = 80f
            }
        }

        badgeText = TextView(this).apply {
            text = "🧠 0"
            setTextColor(0xFFFEF3C7.toInt()) // Warm Cream Text
            textSize = 22f // Larger, prominent text
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(4f, 0f, 2f, 0x88000000.toInt())
        }

        compactView?.addView(badgeText)

        // --- EXPANDED CONTROL HUD VIEW ---
        expandedView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 28, 32, 28)
            gravity = Gravity.START
            visibility = View.GONE
            background = GradientDrawable().apply {
                setColor(0xF21E1B18.toInt()) // Opaque Warm Dark Slate
                setStroke(3, 0xFFF59E0B.toInt()) // Golden Border Accent
                cornerRadius = 36f
            }
        }

        // Expanded Header Row
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 12)
        }

        hudTitleText = TextView(this).apply {
            text = "🛡️ ReelStop Shield HUD"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val minimizeBtn = TextView(this).apply {
            text = "❌"
            textSize = 12f
            setPadding(12, 0, 0, 0)
            setOnClickListener {
                toggleExpand(windowParams)
            }
        }

        headerRow.addView(hudTitleText)
        headerRow.addView(minimizeBtn)

        // Subtitle Metrics
        hudSubtitleText = TextView(this).apply {
            text = "0 / 15 Reels | SAFE"
            setTextColor(0xFF94A3B8.toInt())
            textSize = 12f
            setPadding(0, 0, 0, 16)
        }

        // Action Buttons Row
        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val addOneBtn = TextView(this).apply {
            text = "➕ +1 Reel"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(16, 12, 16, 12)
            background = GradientDrawable().apply {
                setColor(0xFF22D3EE.toInt())
                cornerRadius = 20f
            }
            setOnClickListener {
                val platform = trackingManager.trackingState.value.activePlatform ?: ShortFormPlatform.INSTAGRAM
                trackingManager.registerScrollEvent(platform)
            }
        }

        hudPauseBtn = TextView(this).apply {
            text = "⏸️ Pause 15m"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(16, 12, 16, 12)
            val btnParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(10, 0, 0, 0)
            }
            layoutParams = btnParams
            background = GradientDrawable().apply {
                setColor(0xFF475569.toInt())
                cornerRadius = 20f
            }
            setOnClickListener {
                val state = trackingManager.trackingState.value
                if (state.isPaused) {
                    trackingManager.resumeTracking()
                } else {
                    trackingManager.pauseTracking()
                }
            }
        }

        val openAppBtn = TextView(this).apply {
            text = "📱 Open App"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(16, 12, 16, 12)
            val btnParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(10, 0, 0, 0)
            }
            layoutParams = btnParams
            background = GradientDrawable().apply {
                setColor(0xFF6366F1.toInt())
                cornerRadius = 20f
            }
            setOnClickListener {
                val appIntent = Intent(this@FloatingBubbleService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(appIntent)
            }
        }

        actionsRow.addView(addOneBtn)
        actionsRow.addView(hudPauseBtn)
        actionsRow.addView(openAppBtn)

        expandedView?.addView(headerRow)
        expandedView?.addView(hudSubtitleText)
        expandedView?.addView(actionsRow)

        mainContainer.addView(compactView)
        mainContainer.addView(expandedView)

        bubbleContainer = mainContainer

        // Touch Listener for Dragging & Tapping
        mainContainer.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = windowParams.x
                    initialY = windowParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    windowParams.x = initialX + (event.rawX - touchX).toInt()
                    windowParams.y = initialY + (event.rawY - touchY).toInt()
                    try {
                        windowManager.updateViewLayout(view, windowParams)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val deltaX = Math.abs(event.rawX - touchX)
                    val deltaY = Math.abs(event.rawY - touchY)
                    if (deltaX < 14 && deltaY < 14) {
                        // Single tap toggles compact / expanded control HUD
                        toggleExpand(windowParams)
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager.addView(bubbleContainer, windowParams)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun toggleExpand(params: WindowManager.LayoutParams) {
        isExpanded = !isExpanded
        if (isExpanded) {
            compactView?.visibility = View.GONE
            expandedView?.visibility = View.VISIBLE
        } else {
            compactView?.visibility = View.VISIBLE
            expandedView?.visibility = View.GONE
        }
        try {
            bubbleContainer?.let { windowManager.updateViewLayout(it, params) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupLockoutOverlayView(layoutType: Int) {
        if (lockoutOverlayView != null) return

        val lockoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 96, 64, 96)
            visibility = View.GONE
            background = GradientDrawable().apply {
                setColor(0xFC0F172A.toInt()) // Opaque Slate Dark Shield
            }
        }

        val iconText = TextView(this).apply {
            text = "🔒"
            textSize = 48f
            gravity = Gravity.CENTER
        }

        val titleText = TextView(this).apply {
            text = "DEEP FOCUS LOCKOUT"
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 12)
        }

        val subText = TextView(this).apply {
            text = "Reels & Shorts video content is shielded during active Deep Focus Mode.\nYour app remains open so you can safely use chats & messages."
            setTextColor(0xCC94A3B8.toInt())
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }

        lockoutTimerTextView = TextView(this).apply {
            text = "Time Remaining: 60m 00s"
            setTextColor(0xFF22D3EE.toInt())
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }

        val exitButton = TextView(this).apply {
            text = "💬 Exit Reels / Back to Chats"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(40, 24, 40, 24)
            background = GradientDrawable().apply {
                setColor(0xFF6366F1.toInt())
                cornerRadius = 30f
            }
            setOnClickListener {
                ReelStopAccessibilityService.instance?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            }
        }

        container.addView(iconText)
        container.addView(titleText)
        container.addView(subText)
        container.addView(lockoutTimerTextView)
        container.addView(exitButton)

        lockoutOverlayView = container

        try {
            windowManager.addView(lockoutOverlayView, lockoutParams)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun observeState() {
        scope.launch {
            trackingManager.trackingState.collectLatest { state ->
                if (!state.isTrackingActive) {
                    lockoutOverlayView?.visibility = View.GONE
                    bubbleContainer?.visibility = View.GONE
                    return@collectLatest
                }

                val isStrictLock = state.isStrictLockActive && System.currentTimeMillis() < state.strictLockEndTimeMs
                val isFriendLocked = state.isFriendLocked
                val showLockout = (isStrictLock || isFriendLocked)

                if (showLockout) {
                    lockoutOverlayView?.visibility = View.VISIBLE
                    bubbleContainer?.visibility = View.GONE

                    if (isFriendLocked) {
                        lockoutTimerTextView?.text = "🔒 Friend Locked by ${state.friendLockedBy}\nMust be unlocked by Friend's PIN on this phone or via Partner screen"
                    } else {
                        val remainingMs = (state.strictLockEndTimeMs - System.currentTimeMillis()).coerceAtLeast(0)
                        val mins = (remainingMs / 1000) / 60
                        val secs = (remainingMs / 1000) % 60
                        lockoutTimerTextView?.text = String.format("Time Remaining: %02dm %02ds", mins, secs)
                    }
                } else {
                    lockoutOverlayView?.visibility = View.GONE
                    bubbleContainer?.visibility = View.VISIBLE

                    // Update Compact & Expanded Views
                    val scrolls = state.totalScrollsToday
                    val maxGoal = state.maxReelsGoal
                    val platformName = when (state.activePlatform) {
                        ShortFormPlatform.INSTAGRAM -> "IG REELS"
                        ShortFormPlatform.YOUTUBE -> "YT SHORTS"
                        else -> "REELS"
                    }

                    val brainEmoji = when {
                        scrolls < 15 -> "🧠"
                        scrolls < 35 -> "🧠⚡"
                        scrolls < 70 -> "🧠💥"
                        else -> "🧠💀"
                    }

                    val statusPrefix = if (state.isPaused) "⏸️" else brainEmoji
                    badgeText?.text = "$statusPrefix $scrolls"

                    // Dynamic stroke color for compact view
                    val strokeColor = when {
                        state.isOverGoal -> 0xFFEF4444.toInt() // Warning Red
                        scrolls >= maxGoal - 3 -> 0xFFF59E0B.toInt() // Amber Warning
                        else -> 0xFFEAB308.toInt() // Gold Accent
                    }

                    (compactView?.background as? GradientDrawable)?.apply {
                        setStroke(3, strokeColor)
                    }

                    // Expanded HUD text
                    hudTitleText?.text = "🛡️ $platformName Shield HUD"
                    val goalStatusText = if (state.isOverGoal) {
                        "⚠️ OVER LIMIT (+${state.excessScrolls} excess)"
                    } else {
                        "✅ SAFE (${maxGoal - scrolls} left)"
                    }
                    hudSubtitleText?.text = "Scrolled Today: $scrolls / $maxGoal Reels\n$goalStatusText"

                    hudPauseBtn?.text = if (state.isPaused) "▶️ Resume" else "⏸️ Pause 15m"
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bubbleContainer?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        lockoutOverlayView?.let {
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
