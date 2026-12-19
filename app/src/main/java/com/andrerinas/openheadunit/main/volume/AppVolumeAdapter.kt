package com.andrerinas.openheadunit.main.volume

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.andrerinas.openheadunit.R
import com.andrerinas.openheadunit.utils.Settings
import com.andrerinas.openheadunit.volume.VolumeBoostEngine

/**
 * One row per installed launchable app: a gain slider (0 .. +20 dB) that writes a per-package
 * profile. Apps without a profile follow the global gain and say so.
 */
class AppVolumeAdapter(
    private val context: Context,
    private val settings: Settings,
    private val onGainChanged: () -> Unit
) : RecyclerView.Adapter<AppVolumeAdapter.AppViewHolder>() {

    class AppEntry(
        val packageName: String,
        var label: String,
        val icon: Drawable?
    )

    private val allItems = mutableListOf<AppEntry>()
    private val visibleItems = mutableListOf<AppEntry>()
    private var query: String = ""

    private val packageManager: PackageManager = context.packageManager

    fun submit(apps: List<AppEntry>) {
        allItems.clear()
        allItems.addAll(apps)
        applyFilter()
    }

    fun filter(text: String) {
        query = text.trim()
        applyFilter()
    }

    fun globalGainChanged() {
        notifyDataSetChanged()
    }

    /** Writes [gainMb] as an explicit profile for every installed app in the list. */
    fun applyGainToAll(gainMb: Int) {
        allItems.forEach { settings.setAudioBoostAppGain(it.packageName, gainMb) }
        notifyDataSetChanged()
    }

    fun clearAllProfiles() {
        settings.audioBoostAppGainsEncoded = ""
        notifyDataSetChanged()
    }

    private fun applyFilter() {
        visibleItems.clear()
        if (query.isEmpty()) {
            visibleItems.addAll(allItems)
        } else {
            val lower = query.lowercase()
            visibleItems.addAll(allItems.filter {
                it.label.lowercase().contains(lower) || it.packageName.lowercase().contains(lower)
            })
        }
        notifyDataSetChanged()
    }

    fun visibleCount(): Int = visibleItems.size

    override fun getItemCount(): Int = visibleItems.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app_volume, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        holder.bind(visibleItems[position])
    }

    inner class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val icon: ImageView = itemView.findViewById(R.id.image_icon)
        private val name: TextView = itemView.findViewById(R.id.text_name)
        private val packageName: TextView = itemView.findViewById(R.id.text_package)
        private val seek: SeekBar = itemView.findViewById(R.id.seek_app)
        private val value: TextView = itemView.findViewById(R.id.text_app_value)

        fun bind(entry: AppEntry) {
            name.text = entry.label
            packageName.text = entry.packageName
            icon.setImageDrawable(entry.icon)

            val custom = settings.audioBoostAppGain(entry.packageName)
            val shown = custom ?: settings.audioBoostGlobalGainMb

            seek.setOnSeekBarChangeListener(null)
            seek.progress = (shown / GAIN_STEP_MB).coerceIn(0, SEEK_MAX)
            updateValueText(value, shown, custom == null)

            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val gainMb = progress * GAIN_STEP_MB
                    settings.setAudioBoostAppGain(entry.packageName, gainMb)
                    updateValueText(value, gainMb, false)
                    onGainChanged()
                }

                override fun onStartTrackingTouch(bar: SeekBar?) {}

                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })

            itemView.setOnLongClickListener {
                settings.clearAudioBoostAppGain(entry.packageName)
                if (bindingAdapterPosition >= 0) notifyItemChanged(bindingAdapterPosition)
                onGainChanged()
                true
            }
        }

        private fun updateValueText(target: TextView, gainMb: Int, followsGlobal: Boolean) {
            val suffix = if (followsGlobal) " (${context.getString(R.string.audio_boost_global_short)})" else ""
            target.text = String.format("+%.1f dB%s", gainMb / 100.0, suffix)
        }
    }

    companion object {
        /** SeekBar units: 10 mB per step, so 200 steps == +20 dB. */
        const val GAIN_STEP_MB = 10
        const val SEEK_MAX = VolumeBoostEngine.MAX_GAIN_MB / GAIN_STEP_MB
    }
}
