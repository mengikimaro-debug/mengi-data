/*
 * Copyright (c) 2024–2026 Mr Reg Kimaro · VaultLedger™ (tz.mengidata.app).
 * All Rights Reserved / Hatimiliki Zote Zimehifadhiwa.
 *
 * Proprietary software. Unauthorized copying, cloning, or reverse engineering is prohibited.
 */
package tz.mengidata.app

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Choreographer
import android.view.View
import android.view.WindowManager
import android.view.animation.PathInterpolator
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import tz.mengidata.app.backup.AndroidSystemBackupScheduler
import tz.mengidata.app.security.UninstallProtectionManager
import tz.mengidata.app.system.DevicePerformanceProfile
import tz.mengidata.app.system.DevicePerformanceTier
import tz.mengidata.app.ui.MengiApp
import tz.mengidata.app.viewmodel.MengiViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : FragmentActivity() {
    private val viewModel: MengiViewModel by viewModels()

    private var systemPerfListenersRegistered: Boolean = false
    private var thermalListener: PowerManager.OnThermalStatusChangedListener? = null
    private var powerSaveReceiver: BroadcastReceiver? = null
    private var displayListener: DisplayManager.DisplayListener? = null

    private var frameMonitorActive: Boolean = false
    private var frameWindowStartNs: Long = 0L
    private var lastFrameTimeNs: Long = 0L
    private var frameCountInWindow: Int = 0
    private var jankyFramesInWindow: Int = 0
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!frameMonitorActive) return
            if (frameWindowStartNs == 0L) {
                frameWindowStartNs = frameTimeNanos
                lastFrameTimeNs = frameTimeNanos
                frameCountInWindow = 0
                jankyFramesInWindow = 0
            } else {
                val deltaNs = frameTimeNanos - lastFrameTimeNs
                lastFrameTimeNs = frameTimeNanos
                frameCountInWindow++
                // Compute frame budget dynamically from current display refresh rate
                val displayHz = runCatching { display?.refreshRate }.getOrNull()
                    ?.takeIf { it >= 30f && it <= 240f } ?: 60f
                val budgetNs = (1_000_000_000.0 / displayHz).toLong()
                if (deltaNs > (budgetNs * 1.65).toLong()) {
                    jankyFramesInWindow++
                }
                val windowElapsedNs = frameTimeNanos - frameWindowStartNs
                if (windowElapsedNs >= 1_500_000_000L && frameCountInWindow > 0) {
                    val measuredFps = ((frameCountInWindow * 1_000_000_000.0) / windowElapsedNs)
                        .roundToInt()
                        .coerceIn(15, displayHz.roundToInt().coerceAtLeast(60))
                    val droppedPct = ((jankyFramesInWindow * 100) / frameCountInWindow).coerceIn(0, 100)
                    runCatching { viewModel.updateLiveFrameMetrics(measuredFps, droppedPct) }
                    frameWindowStartNs = frameTimeNanos
                    frameCountInWindow = 0
                    jankyFramesInWindow = 0
                }
            }
            if (frameMonitorActive) {
                runCatching { Choreographer.getInstance().postFrameCallback(this) }
            }
        }
    }

    private fun startLiveFrameMonitor() {
        if (frameMonitorActive) return
        frameMonitorActive = true
        frameWindowStartNs = 0L
        lastFrameTimeNs = 0L
        frameCountInWindow = 0
        jankyFramesInWindow = 0
        runCatching { Choreographer.getInstance().postFrameCallback(frameCallback) }
    }

    private fun stopLiveFrameMonitor() {
        if (!frameMonitorActive) return
        frameMonitorActive = false
        runCatching { Choreographer.getInstance().removeFrameCallback(frameCallback) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
            )
        }
        runCatching {
            splashScreen.setOnExitAnimationListener { splashView ->
                val interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
                val fade = ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f)
                val scaleX = ObjectAnimator.ofFloat(splashView, View.SCALE_X, 1f, 1.04f)
                val scaleY = ObjectAnimator.ofFloat(splashView, View.SCALE_Y, 1f, 1.04f)
                AnimatorSet().apply {
                    duration = 240L
                    this.interpolator = interpolator
                    playTogether(fade, scaleX, scaleY)
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) {
                            runCatching { splashView.remove() }
                        }
                    })
                    start()
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.antiScreenCopyEnabled.collect { secureEnabled ->
                        runCatching {
                            if (secureEnabled) {
                                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            } else {
                                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            }
                        }
                    }
                }
                launch {
                    viewModel.devicePerformance.collect { profile ->
                        applyAutoDisplayRefreshRate(profile)
                    }
                }
            }
        }

        handleSharedAlertIntent(intent)

        setContent {
            MengiApp(viewModel = viewModel)
        }

        // Run background system backup scheduling & device owner check off the main thread
        // so onCreate() never stalls or throws during cold launch.
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                AndroidSystemBackupScheduler.ensurePeriodicBackupScheduled(applicationContext)
            }
            runCatching {
                if (UninstallProtectionManager.isDeviceOwner(applicationContext)) {
                    UninstallProtectionManager.enforceDeviceOwnerUninstallBlock(
                        applicationContext,
                        blocked = true
                    )
                }
            }
        }
    }

    private fun applyAutoDisplayRefreshRate(profile: DevicePerformanceProfile) {
        runCatching {
            val desiredHz = when {
                profile.resolvedTier == DevicePerformanceTier.ECO -> 60f
                profile.targetRefreshRateHz > 60 -> profile.targetRefreshRateHz.toFloat()
                else -> 0f // 0f delegates natively to the Android system default refresh rate
            }
            val attrs = window.attributes
            if (abs(attrs.preferredRefreshRate - desiredHz) >= 1f) {
                attrs.preferredRefreshRate = desiredHz
                window.attributes = attrs
            }
            val activeHz = runCatching { display?.refreshRate?.roundToInt() }.getOrNull()
                ?: profile.targetRefreshRateHz
            viewModel.onWindowRefreshRateApplied(activeHz.coerceIn(30, 240))
        }
    }

    private fun registerAndroidPerformanceListeners() {
        if (systemPerfListenersRegistered) return
        systemPerfListenersRegistered = true

        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm != null) {
                val listener = PowerManager.OnThermalStatusChangedListener {
                    viewModel.onAndroidSystemPerformanceSignal()
                }
                pm.addThermalStatusListener(mainExecutor, listener)
                thermalListener = listener
            }
        }

        runCatching {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                        viewModel.onAndroidSystemPerformanceSignal()
                    }
                }
            }
            val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            powerSaveReceiver = receiver
        }

        runCatching {
            val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            if (dm != null) {
                val listener = object : DisplayManager.DisplayListener {
                    override fun onDisplayAdded(displayId: Int) = Unit
                    override fun onDisplayRemoved(displayId: Int) = Unit
                    override fun onDisplayChanged(displayId: Int) {
                        viewModel.onAndroidSystemPerformanceSignal()
                    }
                }
                dm.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
                displayListener = listener
            }
        }
    }

    private fun unregisterAndroidPerformanceListeners() {
        if (!systemPerfListenersRegistered) return
        systemPerfListenersRegistered = false

        thermalListener?.let { listener ->
            runCatching {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                pm?.removeThermalStatusListener(listener)
            }
        }
        thermalListener = null

        powerSaveReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        powerSaveReceiver = null

        displayListener?.let { listener ->
            runCatching {
                val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                dm?.unregisterDisplayListener(listener)
            }
        }
        displayListener = null
    }

    override fun onStart() {
        super.onStart()
        registerAndroidPerformanceListeners()
        runCatching { viewModel.onAppForegrounded() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSharedAlertIntent(intent)
    }

    private fun handleSharedAlertIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                runCatching { viewModel.onIncomingSharedAlertText(shared) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        startLiveFrameMonitor()
        runCatching { viewModel.onResumeCheckInstallPermission() }
        runCatching { viewModel.refreshDevicePerformance(includeDbProbe = false) }
        runCatching { viewModel.refreshCopyrightIntegrity() }
        runCatching { viewModel.refreshAppBiometricStatus() }
        runCatching { viewModel.refreshSystemHealth() }
        runCatching { viewModel.refreshNotificationListenerStatus() }
    }

    override fun onPause() {
        stopLiveFrameMonitor()
        super.onPause()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            runCatching { viewModel.onSystemMemoryPressure(level) }
        }
    }

    override fun onStop() {
        unregisterAndroidPerformanceListeners()
        super.onStop()
        runCatching { viewModel.onAppBackgrounded(isChangingConfigurations) }
        runCatching { viewModel.autoBackupOnBackground() }
        runCatching {
            AndroidSystemBackupScheduler.scheduleImmediateBackup(applicationContext, delayMs = 800L)
        }
    }
}
