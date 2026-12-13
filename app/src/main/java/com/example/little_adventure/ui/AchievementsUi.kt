package com.example.little_adventure.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.little_adventure.R
import com.example.little_adventure.model.Achievement
import com.example.little_adventure.model.AchievementProgress

private const val SECRET_DESCRIPTION = "Секретное \uD83D\uDC40"

/** Диалог со списком всех ачивок. Возвращает Dialog, чтобы Activity могла его закрыть. */
fun showAchievementsDialog(
    context: Context,
    achievements: List<Achievement>,
    progress: List<AchievementProgress>,
    onAchievementClick: (Achievement) -> Unit
): Dialog {
    val dialog = Dialog(context).apply {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setCancelable(true)
        setContentView(R.layout.dialog_achievements)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        window?.setWindowAnimations(0)
    }

    val container = dialog.findViewById<LinearLayout>(R.id.achievementsContainer)
    achievements.forEach { achievement ->
        container.addView(createAchievementView(context, achievement, progress, onAchievementClick))
    }

    dialog.findViewById<Button>(R.id.closeButton).setOnClickListener { dialog.dismiss() }
    dialog.setCanceledOnTouchOutside(true)
    dialog.show()
    return dialog
}

private fun createAchievementView(
    context: Context,
    achievement: Achievement,
    progress: List<AchievementProgress>,
    onAchievementClick: (Achievement) -> Unit
): View {
    val state = progress.getOrNull(achievement.id)
    val isUnlocked = state?.isUnlocked == true

    return LayoutInflater.from(context).inflate(R.layout.item_achievement, null).apply {
        findViewById<ImageView>(R.id.achievementImage).setImageResource(R.drawable.achievements)
        findViewById<TextView>(R.id.achievementTitle).text = achievement.title
        findViewById<TextView>(R.id.achievementDescription).text =
            if (achievement.isSecret && !isUnlocked) SECRET_DESCRIPTION else achievement.description
        findViewById<LinearLayout>(R.id.achievementContainer).apply {
            alpha = if (isUnlocked) 1f else 0.6f
            background = ContextCompat.getDrawable(context, R.drawable.ic_launcher_background)
        }
        findViewById<TextView>(R.id.unlockDate).apply {
            visibility = if (isUnlocked) View.VISIBLE else View.GONE
            if (isUnlocked) text = "Получено: ${state?.unlockDate}"
        }
        setOnClickListener { onAchievementClick(achievement) }
    }
}

/** Карточка одной ачивки. Возвращает Dialog, чтобы Activity могла его закрыть. */
fun showAchievementDetails(
    context: Context,
    achievement: Achievement,
    progress: List<AchievementProgress>
): Dialog {
    val state = progress.getOrNull(achievement.id)
    val isUnlocked = state?.isUnlocked == true

    val dialog = Dialog(context).apply {
        setContentView(R.layout.dialog_achievement_detail)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    dialog.findViewById<ImageView>(R.id.detailImage).setImageResource(R.drawable.achievements)
    dialog.findViewById<TextView>(R.id.detailTitle).text = achievement.title
    dialog.findViewById<TextView>(R.id.detailDescription).text =
        if (achievement.isSecret && !isUnlocked) SECRET_DESCRIPTION else achievement.description
    dialog.findViewById<TextView>(R.id.detailUnlockDate).text =
        if (isUnlocked) "Получено: ${state?.unlockDate}" else "Еще не получено"
    dialog.findViewById<View>(R.id.closeButton).setOnClickListener { dialog.dismiss() }

    dialog.show()
    return dialog
}
