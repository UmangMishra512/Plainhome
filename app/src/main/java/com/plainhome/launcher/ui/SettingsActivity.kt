package com.plainhome.launcher.ui

import android.content.ActivityNotFoundException
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.plainhome.launcher.BuildConfig
import com.plainhome.launcher.R
import com.plainhome.launcher.databinding.ActivitySettingsBinding
import com.plainhome.launcher.settings.LauncherPreferences
import com.plainhome.launcher.settings.ThemeMode
import com.plainhome.launcher.update.GitHubAppUpdater
import com.plainhome.launcher.update.ReleaseInfo
import java.io.File

/**
 * Minimal settings screen for theme selection, Instagram pause toggle, default launcher, and GitHub updates.
 */
class SettingsActivity : AppCompatActivity() {

    private sealed interface UpdateUiState {
        data object Idle : UpdateUiState
        data object Checking : UpdateUiState
        data class Available(val release: ReleaseInfo) : UpdateUiState
        data object Downloading : UpdateUiState
        data class ReadyToInstall(val apkFile: File) : UpdateUiState
    }

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var preferences: LauncherPreferences
    private lateinit var appUpdater: GitHubAppUpdater

    private var updateState: UpdateUiState = UpdateUiState.Idle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarUtils.applyReadableSystemBars(this, binding.settingsScrollView)

        preferences = LauncherPreferences(this)
        appUpdater = GitHubAppUpdater(this)

        binding.settingsBackButton.setOnClickListener { finish() }

        setupThemeControls()
        setupPauseToggle()
        setupDefaultHomeChooser()
        setupUpdateControls()
    }

    override fun onDestroy() {
        appUpdater.shutdown()
        super.onDestroy()
    }

    private fun setupThemeControls() {
        val currentTheme = preferences.getThemeMode()
        val checkedId = when (currentTheme) {
            ThemeMode.LIGHT -> R.id.themeLightRadio
            ThemeMode.DARK -> R.id.themeDarkRadio
            ThemeMode.SYSTEM -> R.id.themeSystemRadio
        }
        binding.themeRadioGroup.check(checkedId)

        binding.themeRadioGroup.setOnCheckedChangeListener { _, id ->
            val selected = when (id) {
                R.id.themeLightRadio -> ThemeMode.LIGHT
                R.id.themeDarkRadio -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
            if (selected != preferences.getThemeMode()) {
                preferences.setThemeMode(selected)
                AppCompatDelegate.setDefaultNightMode(selected.nightModeFlag)
            }
        }
    }

    private fun setupPauseToggle() {
        binding.instagramPauseSwitch.isChecked = preferences.isInstagramPauseEnabled()
        binding.instagramPauseSwitch.setOnCheckedChangeListener { _, isChecked ->
            preferences.setInstagramPauseEnabled(isChecked)
        }
    }

    private fun setupDefaultHomeChooser() {
        binding.chooseDefaultHomeButton.setOnClickListener {
            if (!DefaultHomeHelper.openDefaultHomeSettings(this)) {
                Toast.makeText(this, R.string.unable_open_home_settings, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setupUpdateControls() {
        binding.currentVersionText.text = getString(R.string.updates_current_version, BuildConfig.VERSION_NAME)
        binding.updateActionButton.setOnClickListener {
            when (val current = updateState) {
                is UpdateUiState.Idle -> startUpdateCheck()
                is UpdateUiState.Available -> startUpdateDownload(current.release)
                is UpdateUiState.ReadyToInstall -> installDownloadedApk(current.apkFile)
                is UpdateUiState.Checking, is UpdateUiState.Downloading -> Unit
            }
        }
    }

    private fun startUpdateCheck() {
        updateState = UpdateUiState.Checking
        binding.updateActionButton.isEnabled = false
        showUpdateStatus(getString(R.string.updates_checking))

        appUpdater.checkForUpdate(BuildConfig.VERSION_NAME) { result ->
            binding.updateActionButton.isEnabled = true
            when (result) {
                is GitHubAppUpdater.CheckResult.UpdateAvailable -> {
                    updateState = UpdateUiState.Available(result.release)
                    binding.updateActionButton.text =
                        getString(R.string.updates_download_button, result.release.tagName)
                    showUpdateStatus(getString(R.string.updates_available, result.release.tagName))
                }

                is GitHubAppUpdater.CheckResult.UpToDate -> {
                    updateState = UpdateUiState.Idle
                    binding.updateActionButton.setText(R.string.updates_check_button)
                    showUpdateStatus(getString(R.string.updates_up_to_date))
                }

                is GitHubAppUpdater.CheckResult.Error -> {
                    updateState = UpdateUiState.Idle
                    binding.updateActionButton.setText(R.string.updates_check_button)
                    showUpdateStatus(getString(result.messageResId))
                }
            }
        }
    }

    private fun startUpdateDownload(release: ReleaseInfo) {
        updateState = UpdateUiState.Downloading
        binding.updateActionButton.isEnabled = false
        showUpdateStatus(getString(R.string.updates_downloading, release.tagName))

        appUpdater.downloadApk(release) { result ->
            binding.updateActionButton.isEnabled = true
            when (result) {
                is GitHubAppUpdater.DownloadResult.Ready -> {
                    updateState = UpdateUiState.ReadyToInstall(result.apkFile)
                    binding.updateActionButton.setText(R.string.updates_install_button)
                    installDownloadedApk(result.apkFile)
                }

                is GitHubAppUpdater.DownloadResult.Error -> {
                    updateState = UpdateUiState.Available(release)
                    binding.updateActionButton.text =
                        getString(R.string.updates_download_button, release.tagName)
                    showUpdateStatus(getString(result.messageResId))
                }
            }
        }
    }

    private fun installDownloadedApk(apkFile: File) {
        if (!packageManager.canRequestPackageInstalls()) {
            showUpdateStatus(getString(R.string.updates_allow_install))
            try {
                startActivity(GitHubAppUpdater.createUnknownSourcesIntent(this))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, R.string.updates_allow_install, Toast.LENGTH_LONG).show()
            }
            return
        }

        try {
            startActivity(GitHubAppUpdater.createInstallIntent(this, apkFile))
        } catch (_: ActivityNotFoundException) {
            showUpdateStatus(getString(R.string.updates_error_install))
        } catch (_: SecurityException) {
            showUpdateStatus(getString(R.string.updates_error_install))
        }
    }

    private fun showUpdateStatus(message: String) {
        binding.updateStatusText.text = message
        binding.updateStatusText.visibility = View.VISIBLE
    }
}
