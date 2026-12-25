package com.example.little_adventure.ui

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.widget.RadioButton
import androidx.core.content.ContextCompat
import com.example.little_adventure.BuildConfig
import com.example.little_adventure.R
import com.example.little_adventure.data.CityCatalog
import com.example.little_adventure.databinding.SheetSettingsBinding
import com.example.little_adventure.model.City
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Настройки: выбор города (когда их станет несколько), сброс прогресса и
 * информация о приложении.
 */
fun showSettingsSheet(
    context: Context,
    city: City,
    onCitySelected: (String) -> Unit,
    onResetAchievements: () -> Unit,
    onResetJourney: () -> Unit
): Dialog {
    val binding = SheetSettingsBinding.inflate(LayoutInflater.from(context))
    val dialog = BottomSheetDialog(context)
    dialog.setContentView(binding.root)

    val cities = CityCatalog.cities
    val textColor = ContextCompat.getColor(context, R.color.app_on_surface)
    binding.cityGroup.removeAllViews()
    cities.forEach { item ->
        val radio = RadioButton(context).apply {
            id = View.generateViewId()
            text = item.name
            tag = item.id
            isChecked = item.id == city.id
            textSize = 15f
            setTextColor(textColor)
            buttonTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.brand_teal)
            )
            setOnClickListener {
                if (item.id != city.id) {
                    onCitySelected(item.id)
                    dialog.dismiss()
                }
            }
        }
        binding.cityGroup.addView(radio)
    }
    binding.cityHint.visibility = if (cities.size <= 1) View.VISIBLE else View.GONE

    binding.aboutVersion.text =
        context.getString(R.string.settings_about_version, BuildConfig.VERSION_NAME)

    binding.settingsCloseButton.setOnClickListener { dialog.dismiss() }

    binding.resetAchievementsRow.setOnClickListener {
        dialog.dismiss()
        confirmReset(context, R.string.reset_confirm_achievements, onResetAchievements)
    }
    binding.resetJourneyRow.setOnClickListener {
        dialog.dismiss()
        confirmReset(context, R.string.reset_confirm_journey, onResetJourney)
    }

    dialog.show()
    return dialog
}

private fun confirmReset(context: Context, messageRes: Int, onConfirm: () -> Unit) {
    MaterialAlertDialogBuilder(context)
        .setTitle(R.string.reset_confirm_title)
        .setMessage(messageRes)
        .setNegativeButton(R.string.action_cancel, null)
        .setPositiveButton(R.string.reset_confirm_positive) { _, _ -> onConfirm() }
        .show()
}
