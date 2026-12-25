package com.example.little_adventure.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.Window
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import com.example.little_adventure.R
import com.example.little_adventure.databinding.DialogAchievementUnlockedBinding
import com.example.little_adventure.model.Place

/** Модальная карточка «ачивка получена» с лёгкой анимацией медали. */
fun showAchievementCelebration(
    context: Context,
    place: Place,
    unlockDate: String?
): Dialog {
    val binding = DialogAchievementUnlockedBinding.inflate(LayoutInflater.from(context))
    val dialog = Dialog(context).apply {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(binding.root)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    binding.unlockedTitle.text = place.title
    binding.unlockedDescription.text = place.description
    binding.unlockedDate.text =
        unlockDate?.let {
            context.getString(R.string.celebration_date, PlaceUi.formatUnlockDate(it))
        } ?: ""
    binding.unlockedOkButton.setOnClickListener { dialog.dismiss() }

    dialog.setOnShowListener {
        binding.unlockedBadge.apply {
            alpha = 0f
            scaleX = 0.6f
            scaleY = 0.6f
            animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(420L)
                .setInterpolator(OvershootInterpolator(1.6f))
                .start()
        }
    }

    dialog.show()
    return dialog
}
