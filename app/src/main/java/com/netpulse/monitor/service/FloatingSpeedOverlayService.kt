package com.netpulse.monitor.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.netpulse.monitor.MainActivity
import com.netpulse.monitor.NetPulseApp
import com.netpulse.monitor.domain.model.SpeedUnit
import com.netpulse.monitor.util.FormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Draggable floating speed pill displayed over other applications.
 */
class FloatingSpeedOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var downloadText: TextView? = null
    private var uploadText: TextView? = null
    private var currentUnit: SpeedUnit = SpeedUnit.BYTES
    private var currentOpacity: Float = 0.88f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createOverlayView()
        observeStreams()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createOverlayView() {
        val density = resources.displayMetrics.density
        val padH = (12f * density).toInt()
        val padV = (6f * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 24f * density
                setColor(Color.parseColor("#CC0A1628"))
                setStroke((1f * density).toInt(), Color.parseColor("#6600D2FF"))
            }
            alpha = currentOpacity
        }

        val dl = TextView(this).apply {
            text = "↓ 0 KB/s"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 11.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(0, 0, (10f * density).toInt(), 0)
        }

        val ul = TextView(this).apply {
            text = "↑ 0 KB/s"
            setTextColor(Color.parseColor("#10E5A0"))
            textSize = 11.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        container.addView(dl)
        container.addView(ul)
        downloadText = dl
        uploadText = ul

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (24f * density).toInt()
            y = (140f * density).toInt()
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager?.updateViewLayout(container, params) }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val open = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        runCatching { startActivity(open) }
                    }
                    true
                }

                else -> false
            }
        }

        overlayView = container
        runCatching { windowManager?.addView(container, params) }
    }

    private fun observeStreams() {
        val repository = NetPulseApp.instance.repository
        serviceScope.launch {
            repository.settings.collectLatest { settings ->
                currentUnit = settings.speedUnit
                currentOpacity = settings.overlayOpacity
                overlayView?.alpha = currentOpacity
            }
        }
        serviceScope.launch {
            repository.liveSpeed.collectLatest { snapshot ->
                val dl = FormatUtils.formatSpeed(snapshot.downloadBytesPerSec, currentUnit)
                val ul = FormatUtils.formatSpeed(snapshot.uploadBytesPerSec, currentUnit)
                downloadText?.text = "↓ $dl"
                uploadText?.text = "↑ $ul"
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            context.startService(Intent(context, FloatingSpeedOverlayService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingSpeedOverlayService::class.java))
        }
    }
}
