package com.example.little_adventure.ui

import android.app.Dialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.little_adventure.R
import com.example.little_adventure.databinding.SheetAchievementsBinding
import com.example.little_adventure.model.AchievementProgress
import com.example.little_adventure.model.City
import com.example.little_adventure.model.Place
import com.example.little_adventure.model.PlaceCategory
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * Полноэкранный список ачивок города: прогресс, фильтры и карточки.
 */
fun showAchievementsSheet(
    context: Context,
    city: City,
    progress: List<AchievementProgress>,
    onPlaceClick: (Place) -> Unit
): Dialog {
    val binding = SheetAchievementsBinding.inflate(LayoutInflater.from(context))
    val dialog = BottomSheetDialog(context)
    dialog.setContentView(binding.root)

    val adapter = AchievementAdapter(context, progress, onPlaceClick)
    binding.achievementsRecycler.layoutManager = LinearLayoutManager(context)
    binding.achievementsRecycler.adapter = adapter

    binding.achievementsTitle.text = context.getString(R.string.achievements_title)
    binding.achievementsCity.text =
        context.getString(R.string.achievements_city_format, city.name, city.subtitle)

    val unlocked = progress.count { it.isUnlocked }
    val total = city.places.size
    val percent = if (total == 0) 0 else unlocked * 100 / total
    binding.progressCount.text = context.getString(R.string.progress_count, unlocked, total)
    binding.progressPercent.text = context.getString(R.string.progress_percent, percent)
    binding.progressRing.setProgressCompat(percent, true)

    val nearby = city.places.count { it.inside }
    if (nearby > 0) {
        binding.progressNearby.visibility = View.VISIBLE
        binding.progressNearby.text = context.getString(R.string.progress_nearby, nearby)
    } else {
        binding.progressNearby.visibility = View.GONE
    }

    fun applyFilter() {
        val byStatus = when (binding.filterGroup.checkedChipId) {
            R.id.chipUnlocked -> city.places.filter { progress.getOrNull(it.id)?.isUnlocked == true }
            R.id.chipSecret -> city.places.filter { it.isSecret }
            else -> city.places
        }
        val category = when (binding.typeGroup.checkedChipId) {
            R.id.chipTypeArt -> PlaceCategory.ART
            R.id.chipTypeMonument -> PlaceCategory.MONUMENT
            R.id.chipTypeFun -> PlaceCategory.FUN
            R.id.chipTypeCulture -> PlaceCategory.CULTURE
            R.id.chipTypeCity -> PlaceCategory.CITY
            else -> null
        }
        val filtered = if (category == null) byStatus else byStatus.filter { it.category == category }

        val rows = mutableListOf<AchievementRow>()
        val categories = if (category != null) listOf(category) else PlaceCategory.values().toList()
        categories.forEach { current ->
            val items = filtered.filter { it.category == current }
            if (items.isNotEmpty()) {
                rows.add(AchievementRow.Header(current, items.size))
                items.forEach { rows.add(AchievementRow.Item(it)) }
            }
        }

        adapter.submit(rows)
        val empty = rows.isEmpty()
        binding.emptyText.visibility = if (empty) View.VISIBLE else View.GONE
        binding.achievementsRecycler.visibility = if (empty) View.GONE else View.VISIBLE
    }

    binding.filterGroup.setOnCheckedChangeListener { _, _ -> applyFilter() }
    binding.typeGroup.setOnCheckedChangeListener { _, _ -> applyFilter() }
    applyFilter()
    binding.achievementsCloseButton.setOnClickListener { dialog.dismiss() }

    dialog.setOnShowListener {
        val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?: return@setOnShowListener
        sheet.layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT
        val behavior: BottomSheetBehavior<View> = BottomSheetBehavior.from(sheet)
        behavior.skipCollapsed = true
        behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }

    dialog.show()
    return dialog
}
