package com.example.little_adventure.ui

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import androidx.core.content.ContextCompat
import com.example.little_adventure.R
import com.example.little_adventure.databinding.SheetPointBinding
import com.example.little_adventure.model.AchievementProgress
import com.example.little_adventure.model.Place
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * Карточка точки: открывается по тапу на метку. Показывает описание,
 * расстояние и кнопку получения, если пользователь в радиусе.
 */
fun showPointSheet(
    context: Context,
    place: Place,
    progress: AchievementProgress?,
    distanceMeters: Double?,
    onUnlock: () -> Unit
): Dialog {
    val binding = SheetPointBinding.inflate(LayoutInflater.from(context))
    val dialog = BottomSheetDialog(context)
    dialog.setContentView(binding.root)

    val unlocked = progress?.isUnlocked == true
    binding.categoryChip.text = PlaceUi.categoryLabel(context, place.category)
    binding.categoryChip.chipIcon =
        ContextCompat.getDrawable(context, PlaceUi.categoryIconRes(place.category))
    binding.categoryChip.chipIconTint =
        ColorStateList.valueOf(PlaceUi.categoryColor(context, place.category))

    binding.pointTitle.text = place.title
    binding.pointDescription.text =
        if (place.isSecret && !unlocked) context.getString(R.string.secret_description) else place.description
    binding.pointCloseButton.setOnClickListener { dialog.dismiss() }

    when {
        unlocked -> {
            binding.pointStatus.text = progress?.unlockDate?.let {
                context.getString(R.string.point_unlocked, PlaceUi.formatUnlockDate(it))
            } ?: context.getString(R.string.point_unlocked_no_date)
            binding.pointActionButton.visibility = View.GONE
        }

        place.inside -> {
            binding.pointStatus.text = context.getString(R.string.point_inside_hint)
            binding.pointActionButton.visibility = View.VISIBLE
            binding.pointActionButton.setOnClickListener {
                dialog.dismiss()
                onUnlock()
            }
        }

        else -> {
            binding.pointStatus.text = distanceMeters?.let {
                context.getString(R.string.point_move_closer, PlaceUi.formatDistance(context, it))
            } ?: context.getString(R.string.point_distance, "—")
            binding.pointActionButton.visibility = View.GONE
        }
    }

    dialog.show()
    return dialog
}
