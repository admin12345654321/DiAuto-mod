package com.andrerinas.openheadunit.main

import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import com.andrerinas.openheadunit.App
import com.andrerinas.openheadunit.R
import com.andrerinas.openheadunit.main.volume.AppVolumeAdapter
import com.andrerinas.openheadunit.utils.Settings
import com.andrerinas.openheadunit.volume.AudioBoostService
import com.andrerinas.openheadunit.volume.VolumeBoostEngine
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.concurrent.Executors

/**
 * Settings screen for the system-wide loudness boost: a global gain, an optional per-app gain
 * chosen from whichever app is in the foreground, and the list of installed apps.
 */
class AppVolumeFragment : Fragment() {

    private lateinit var settings: Settings
    private lateinit var adapter: AppVolumeAdapter
    private lateinit var switchBoost: MaterialSwitch
    private lateinit var switchPerApp: MaterialSwitch
    private lateinit var seekGlobal: SeekBar
    private lateinit var textGlobalValue: TextView
    private lateinit var textStatus: TextView
    private lateinit var progressApps: ProgressBar
    private lateinit var textEmpty: TextView

    private val statusHandler = Handler(Looper.getMainLooper())
    private val loader = Executors.newSingleThreadExecutor()

    private val statusTick = object : Runnable {
        override fun run() {
            updateStatus()
            statusHandler.postDelayed(this, 1000)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_app_volume, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        settings = App.provide(requireContext()).settings

        val toolbar = view.findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        switchBoost = view.findViewById(R.id.switch_boost)
        switchPerApp = view.findViewById(R.id.switch_per_app)
        seekGlobal = view.findViewById(R.id.seek_global)
        textGlobalValue = view.findViewById(R.id.text_global_value)
        textStatus = view.findViewById(R.id.text_status)
        progressApps = view.findViewById(R.id.progress_apps)
        textEmpty = view.findViewById(R.id.text_empty)

        adapter = AppVolumeAdapter(requireContext(), settings) {
            VolumeBoostEngine.refresh()
        }

        val recycler = view.findViewById<RecyclerView>(R.id.recycler_apps)
        recycler.adapter = adapter

        // --- Enable switch ---
        switchBoost.isChecked = settings.audioBoostEnabled
        switchBoost.setOnCheckedChangeListener { _, checked ->
            settings.audioBoostEnabled = checked
            if (checked) {
                VolumeBoostEngine.start(requireContext())
                AudioBoostService.start(requireContext())
            } else {
                VolumeBoostEngine.stop()
                AudioBoostService.stop(requireContext())
            }
            updateStatus()
        }

        // --- Global gain ---
        seekGlobal.max = AppVolumeAdapter.SEEK_MAX
        seekGlobal.progress = (settings.audioBoostGlobalGainMb / AppVolumeAdapter.GAIN_STEP_MB)
            .coerceIn(0, AppVolumeAdapter.SEEK_MAX)
        textGlobalValue.text = formatGain(settings.audioBoostGlobalGainMb)
        seekGlobal.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val gainMb = progress * AppVolumeAdapter.GAIN_STEP_MB
                settings.audioBoostGlobalGainMb = gainMb
                textGlobalValue.text = formatGain(gainMb)
                VolumeBoostEngine.refresh()
                adapter.globalGainChanged()
            }

            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })

        // --- Per-app switching ---
        switchPerApp.isChecked = settings.audioBoostPerAppEnabled
        switchPerApp.setOnCheckedChangeListener { _, checked ->
            settings.audioBoostPerAppEnabled = checked
            VolumeBoostEngine.refresh()
            updateStatus()
        }

        // --- Usage access ---
        view.findViewById<View>(R.id.button_usage_access).setOnClickListener {
            try {
                startActivity(Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (e: Exception) {
                // Some head units do not expose that screen; nothing else to offer here.
            }
        }

        // --- Bulk actions ---
        view.findViewById<View>(R.id.button_apply_all).setOnClickListener {
            val gain = settings.audioBoostGlobalGainMb
            adapter.applyGainToAll(gain)
            VolumeBoostEngine.refresh()
        }

        view.findViewById<View>(R.id.button_clear_all).setOnClickListener {
            adapter.clearAllProfiles()
            VolumeBoostEngine.refresh()
        }

        // --- Search ---
        view.findViewById<EditText>(R.id.edit_search).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                adapter.filter(s?.toString() ?: "")
                updateEmptyState()
            }
        })

        loadInstalledApps()
    }

    override fun onResume() {
        super.onResume()
        statusHandler.post(statusTick)
        // Coming back to this screen is a good moment to make sure the service is actually up;
        // the process may have been reaped since the switch was flipped.
        if (settings.audioBoostEnabled && !VolumeBoostEngine.isRunning()) {
            VolumeBoostEngine.start(requireContext())
            AudioBoostService.start(requireContext())
        }
    }

    override fun onPause() {
        statusHandler.removeCallbacks(statusTick)
        super.onPause()
    }

    override fun onDestroyView() {
        statusHandler.removeCallbacksAndMessages(null)
        super.onDestroyView()
    }

    override fun onDestroy() {
        loader.shutdownNow()
        super.onDestroy()
    }

    private fun loadInstalledApps() {
        progressApps.visibility = View.VISIBLE
        val pm = requireContext().packageManager
        loader.execute {
            val entries = mutableListOf<AppVolumeAdapter.AppEntry>()
            try {
                pm.getInstalledApplications(0).forEach { info ->
                    if (pm.getLaunchIntentForPackage(info.packageName) == null) return@forEach
                    val label = try {
                        info.loadLabel(pm).toString()
                    } catch (e: Exception) {
                        info.packageName
                    }
                    val icon: Drawable? = try {
                        info.loadIcon(pm)
                    } catch (e: Exception) {
                        null
                    }
                    entries.add(AppVolumeAdapter.AppEntry(info.packageName, label, icon))
                }
            } catch (e: Exception) {
                // Leave the list empty; the empty-state text explains it.
            }
            entries.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })

            val result = entries
            activity?.runOnUiThread {
                if (!isAdded) return@runOnUiThread
                progressApps.visibility = View.GONE
                adapter.submit(result)
                updateEmptyState()
            }
        }
    }

    private fun updateEmptyState() {
        textEmpty.visibility = if (adapter.visibleCount() == 0) View.VISIBLE else View.GONE
    }

    private fun updateStatus() {
        if (!isAdded) return
        val effectAvailable = VolumeBoostEngine.isEffectAvailable()
        val text = when {
            !settings.audioBoostEnabled -> getString(R.string.audio_boost_status_off)
            !effectAvailable -> {
                val reason = VolumeBoostEngine.lastError()
                if (reason.isNullOrEmpty()) getString(R.string.audio_boost_status_unavailable)
                else getString(R.string.audio_boost_status_unavailable_reason, reason)
            }
            else -> {
                val foreground = VolumeBoostEngine.currentForegroundPackage() ?: "-"
                val gain = VolumeBoostEngine.gainForPackage(settings, VolumeBoostEngine.currentForegroundPackage())
                getString(R.string.audio_boost_status_on, foreground, formatGain(gain))
            }
        }
        textStatus.text = text
    }

    private fun formatGain(gainMb: Int): String = String.format("+%.1f dB", gainMb / 100.0)
}
