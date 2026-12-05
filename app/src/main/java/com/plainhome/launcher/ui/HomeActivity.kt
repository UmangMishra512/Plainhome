package com.plainhome.launcher.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.plainhome.launcher.R
import com.plainhome.launcher.data.AppEntry
import com.plainhome.launcher.data.AppListFilter
import com.plainhome.launcher.data.AppRepository
import com.plainhome.launcher.databinding.ActivityHomeBinding
import com.plainhome.launcher.pause.InstagramPausePolicy
import com.plainhome.launcher.settings.LauncherPreferences

/**
 * Calm, plain-text home screen showing all launchable apps alphabetically with search.
 */
class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var preferences: LauncherPreferences
    private lateinit var appRepository: AppRepository
    private lateinit var adapter: AppListAdapter

    private var allApps: List<AppEntry> = emptyList()
    private var hasLoadedOnce = false
    private var launchInFlight = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarUtils.applyReadableSystemBars(this, binding.rootContainer)

        preferences = LauncherPreferences(this)
        adapter = AppListAdapter(::onAppClicked)

        binding.appListRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.appListRecyclerView.adapter = adapter
        binding.appListRecyclerView.itemAnimator = null

        setupHeaderAndSearch()
        setupBackNavigation()

        appRepository = AppRepository(this) { apps ->
            hasLoadedOnce = true
            allApps = apps
            applyFilter()
        }
        appRepository.start()

        binding.root.post { promptDefaultHomeIfNeeded() }
    }

    private fun promptDefaultHomeIfNeeded() {
        if (isFinishing || isDestroyed) return
        if (!DefaultHomeHelper.isDefaultHomeApp(this) && !preferences.hasPromptedDefaultHome()) {
            preferences.setHasPromptedDefaultHome(true)
            if (!DefaultHomeHelper.openDefaultHomeSettings(this)) {
                Toast.makeText(this, R.string.unable_open_home_settings, Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        resetHomeState()
    }

    override fun onResume() {
        super.onResume()
        launchInFlight = false
    }

    override fun onDestroy() {
        appRepository.stop()
        super.onDestroy()
    }

    private fun setupHeaderAndSearch() {
        binding.settingsButton.setOnClickListener {
            if (launchInFlight) return@setOnClickListener
            launchInFlight = true
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.clearSearchButton.setOnClickListener {
            binding.searchInput.setText("")
            binding.searchInput.clearFocus()
            SystemBarUtils.hideKeyboard(this, binding.searchInput)
        }

        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

            override fun afterTextChanged(s: Editable?) {
                val hasQuery = !s.isNullOrEmpty()
                binding.clearSearchButton.visibility = if (hasQuery) View.VISIBLE else View.GONE
                applyFilter()
            }
        })

        // Search must never automatically open an app.
        binding.searchInput.setOnEditorActionListener { view, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_SEARCH) {
                view.clearFocus()
                SystemBarUtils.hideKeyboard(this, view)
                true
            } else {
                false
            }
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!binding.searchInput.text.isNullOrEmpty()) {
                    binding.searchInput.setText("")
                    binding.searchInput.clearFocus()
                    SystemBarUtils.hideKeyboard(this@HomeActivity, binding.searchInput)
                }
            }
        })
    }

    private fun resetHomeState() {
        launchInFlight = false
        if (!binding.searchInput.text.isNullOrEmpty()) {
            binding.searchInput.setText("")
        }
        binding.searchInput.clearFocus()
        SystemBarUtils.hideKeyboard(this, binding.searchInput)
        binding.appListRecyclerView.scrollToPosition(0)
    }

    private fun applyFilter() {
        val query = binding.searchInput.text?.toString().orEmpty()
        val filtered = AppListFilter.filterByQuery(allApps, query) { it.label }
        adapter.submitList(filtered)

        if (!hasLoadedOnce) {
            binding.emptyStateText.setText(R.string.loading_apps)
            binding.emptyStateText.visibility = View.VISIBLE
        } else if (filtered.isEmpty()) {
            binding.emptyStateText.setText(R.string.empty_apps)
            binding.emptyStateText.visibility = View.VISIBLE
        } else {
            binding.emptyStateText.visibility = View.GONE
        }
    }

    private fun onAppClicked(entry: AppEntry) {
        if (launchInFlight) return

        binding.searchInput.clearFocus()
        SystemBarUtils.hideKeyboard(this, binding.searchInput)

        if (InstagramPausePolicy.shouldPauseBeforeLaunch(entry.packageName, preferences.isInstagramPauseEnabled())) {
            launchInFlight = true
            startActivity(InstagramConfirmActivity.createIntent(this, entry.componentName, entry.userHandle))
            return
        }

        val launched = appRepository.launchApp(this, entry.componentName, entry.userHandle)
        if (!launched) {
            Toast.makeText(this, R.string.app_unavailable, Toast.LENGTH_SHORT).show()
            appRepository.refresh()
        }
    }
}
