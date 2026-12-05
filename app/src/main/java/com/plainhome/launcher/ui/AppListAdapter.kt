package com.plainhome.launcher.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.plainhome.launcher.data.AppEntry
import com.plainhome.launcher.databinding.ItemAppBinding

/**
 * Plain-text RecyclerView adapter that reuses simple TextView rows with no icons or animations.
 */
class AppListAdapter(
    private val onAppClick: (AppEntry) -> Unit
) : ListAdapter<AppEntry, AppListAdapter.AppViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val binding = ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AppViewHolder(binding, onAppClick)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class AppViewHolder(
        private val binding: ItemAppBinding,
        private val onAppClick: (AppEntry) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        private var currentEntry: AppEntry? = null

        init {
            binding.root.setOnClickListener {
                currentEntry?.let(onAppClick)
            }
        }

        fun bind(entry: AppEntry) {
            currentEntry = entry
            binding.appNameText.text = entry.label
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<AppEntry>() {
        override fun areItemsTheSame(oldItem: AppEntry, newItem: AppEntry): Boolean =
            oldItem.componentName == newItem.componentName && oldItem.userHandle == newItem.userHandle

        override fun areContentsTheSame(oldItem: AppEntry, newItem: AppEntry): Boolean =
            oldItem.label == newItem.label && oldItem.packageName == newItem.packageName
    }
}
