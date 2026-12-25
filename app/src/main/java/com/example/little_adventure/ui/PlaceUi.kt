package com.example.little_adventure.ui

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.example.little_adventure.R
import com.example.little_adventure.model.PlaceCategory
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Визуальные атрибуты категорий и форматирование расстояний. */
object PlaceUi {

    @StringRes
    fun categoryLabelRes(category: PlaceCategory): Int = when (category) {
        PlaceCategory.ART -> R.string.category_art
        PlaceCategory.MONUMENT -> R.string.category_monument
        PlaceCategory.FUN -> R.string.category_fun
        PlaceCategory.CULTURE -> R.string.category_culture
        PlaceCategory.CITY -> R.string.category_city
    }

    @DrawableRes
    fun categoryIconRes(category: PlaceCategory): Int = when (category) {
        PlaceCategory.ART -> R.drawable.ic_cat_art
        PlaceCategory.MONUMENT -> R.drawable.ic_cat_monument
        PlaceCategory.FUN -> R.drawable.ic_cat_fun
        PlaceCategory.CULTURE -> R.drawable.ic_cat_culture
        PlaceCategory.CITY -> R.drawable.ic_cat_city
    }

    @ColorRes
    fun categoryColorRes(category: PlaceCategory): Int = when (category) {
        PlaceCategory.ART -> R.color.cat_art
        PlaceCategory.MONUMENT -> R.color.cat_monument
        PlaceCategory.FUN -> R.color.cat_fun
        PlaceCategory.CULTURE -> R.color.cat_culture
        PlaceCategory.CITY -> R.color.cat_city
    }

    fun categoryColor(context: Context, category: PlaceCategory): Int =
        ContextCompat.getColor(context, categoryColorRes(category))

    fun categoryLabel(context: Context, category: PlaceCategory): String =
        context.getString(categoryLabelRes(category))

    private val STORED_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val DISPLAY_DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm")

    /** Дата из хранилища (yyyy-MM-dd HH:mm:ss) в человеческий вид. */
    fun formatUnlockDate(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            LocalDateTime.parse(raw, STORED_DATE_FORMAT).format(DISPLAY_DATE_FORMAT)
        }.getOrDefault(raw)
    }

    fun formatDistance(context: Context, meters: Double): String =
        if (meters >= 1000) {
            context.getString(
                R.string.distance_km,
                String.format(Locale.getDefault(), "%.1f", meters / 1000)
            )
        } else {
            context.getString(R.string.distance_meters, meters.roundToInt())
        }
}
