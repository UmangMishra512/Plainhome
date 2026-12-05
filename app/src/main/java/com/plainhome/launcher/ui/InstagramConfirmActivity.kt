package com.plainhome.launcher.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.os.UserHandle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import com.plainhome.launcher.R
import com.plainhome.launcher.data.AppLauncher
import com.plainhome.launcher.databinding.ActivityInstagramConfirmBinding
import com.plainhome.launcher.pause.InstagramPausePolicy

/**
 * Neutral confirmation screen shown before opening Instagram.
 * Uses monotonic elapsed time so rotation neither restarts nor bypasses the wait.
 */
class InstagramConfirmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInstagramConfirmBinding
    private val mainHandler = Handler(Looper.getMainLooper())

    private var deadlineElapsedMs: Long = 0L
    private var targetComponent: ComponentName? = null
    private var targetUser: UserHandle? = null
    private var hasLaunched = false

    private val enableOpenRunnable = Runnable {
        binding.openInstagramButton.isEnabled = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInstagramConfirmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarUtils.applyReadableSystemBars(this, binding.confirmScrollView)

        targetComponent = IntentCompat.getParcelableExtra(intent, EXTRA_COMPONENT_NAME, ComponentName::class.java)
        targetUser = IntentCompat.getParcelableExtra(intent, EXTRA_USER_HANDLE, UserHandle::class.java)

        if (targetComponent == null) {
            finish()
            return
        }

        deadlineElapsedMs = savedInstanceState?.getLong(KEY_DEADLINE_ELAPSED_MS)
            ?: InstagramPausePolicy.computeDeadlineElapsedMs(SystemClock.elapsedRealtime())

        binding.goBackButton.setOnClickListener {
            cancelAndClose()
        }

        binding.openInstagramButton.setOnClickListener {
            if (!binding.openInstagramButton.isEnabled || hasLaunched) return@setOnClickListener
            launchTargetApp()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                cancelAndClose()
            }
        })
    }

    override fun onStart() {
        super.onStart()
        syncOpenButtonTimer()
    }

    override fun onStop() {
        cancelPendingTimer()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_DEADLINE_ELAPSED_MS, deadlineElapsedMs)
    }

    private fun syncOpenButtonTimer() {
        cancelPendingTimer()
        val remaining = InstagramPausePolicy.remainingMillis(
            deadlineElapsedMs = deadlineElapsedMs,
            nowElapsedMs = SystemClock.elapsedRealtime()
        )
        if (remaining == 0L) {
            binding.openInstagramButton.isEnabled = true
        } else {
            binding.openInstagramButton.isEnabled = false
            mainHandler.postDelayed(enableOpenRunnable, remaining)
        }
    }

    private fun cancelPendingTimer() {
        mainHandler.removeCallbacks(enableOpenRunnable)
    }

    private fun cancelAndClose() {
        cancelPendingTimer()
        finish()
    }

    private fun launchTargetApp() {
        val component = targetComponent ?: run {
            finish()
            return
        }
        val user = targetUser ?: Process.myUserHandle()
        hasLaunched = true
        cancelPendingTimer()

        val launched = AppLauncher.launch(this, component, user)
        if (!launched) {
            Toast.makeText(this, R.string.app_unavailable, Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    companion object {
        private const val EXTRA_COMPONENT_NAME = "extra_component_name"
        private const val EXTRA_USER_HANDLE = "extra_user_handle"
        private const val KEY_DEADLINE_ELAPSED_MS = "key_deadline_elapsed_ms"

        fun createIntent(
            context: Context,
            componentName: ComponentName,
            userHandle: UserHandle
        ): Intent = Intent(context, InstagramConfirmActivity::class.java).apply {
            putExtra(EXTRA_COMPONENT_NAME, componentName)
            putExtra(EXTRA_USER_HANDLE, userHandle)
        }
    }
}
