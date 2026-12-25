package com.example.little_adventure.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.example.little_adventure.R
import com.example.little_adventure.databinding.ItemAchievementBinding
import com.example.little_adventure.databinding.ItemAchievementSectionBinding
import com.example.little_adventure.model.AchievementProgress
import com.example.little_adventure.model.Place
import com.example.little_adventure.model.PlaceCategory

/** Строка списка ачивок: заголовок категории или карточка точки. */
sealed class AchievementRow {
    data class Header(val category: PlaceCategory, val count: Int) : AchievementRow()
    data class Item(val place: Place) : AchievementRow()
}

/** Список ачивок, сгруппированный по категориям. */
class AchievementAdapter(
    private val context: Context,
    private val progress: List<AchievementProgress>,
    private val onClick: (Place) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var rows: List<AchievementRow> = emptyList()

    fun submit(newRows: List<AchievementRow>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int = when (rows[position]) {
        is AchievementRow.Header -> TYPE_HEADER
        is AchievementRow.Item -> TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(ItemAchievementSectionBinding.inflate(inflater, parent, false))
        } else {
            ItemHolder(ItemAchievementBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is AchievementRow.Header -> (holder as HeaderHolder).bind(row)
            is AchievementRow.Item -> (holder as ItemHolder).bind(row.place)
        }
    }

    override fun getItemCount(): Int = rows.size

    inner class HeaderHolder(
        private val binding: ItemAchievementSectionBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(header: AchievementRow.Header) {
            val color = PlaceUi.categoryColor(context, header.category)
            binding.sectionIcon.setImageResource(PlaceUi.categoryIconRes(header.category))
            binding.sectionIcon.imageTintList = ColorStateList.valueOf(color)
            binding.sectionTitle.text = PlaceUi.categoryLabel(context, header.category)
            binding.sectionCount.text = header.count.toString()
        }
    }

    inner class ItemHolder(
        private val binding: ItemAchievementBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(place: Place) {
            val state = progress.getOrNull(place.id)
            val unlocked = state?.isUnlocked == true
            val color = PlaceUi.categoryColor(context, place.category)

            binding.itemIcon.setImageResource(PlaceUi.categoryIconRes(place.category))
            binding.itemIcon.imageTintList = ColorStateList.valueOf(color)
            binding.itemIconContainer.backgroundTintList =
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 0x33))

            binding.itemTitle.text = place.title
            binding.itemDescription.text =
                if (place.isSecret && !unlocked) context.getString(R.string.secret_description) else place.description

            binding.itemMeta.text =
                if (unlocked) {
                    context.getString(
                        R.string.achievement_meta_unlocked,
                        PlaceUi.categoryLabel(context, place.category),
                        PlaceUi.formatUnlockDate(state?.unlockDate)
                    )
                } else {
                    context.getString(
                        R.string.achievement_meta_locked,
                        PlaceUi.categoryLabel(context, place.category)
                    )
                }

            if (unlocked) {
                binding.itemStatusIcon.setImageResource(R.drawable.ic_ui_check)
                binding.itemStatusIcon.imageTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.brand_teal))
            } else {
                binding.itemStatusIcon.setImageResource(R.drawable.ic_ui_lock)
                binding.itemStatusIcon.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.app_on_surface_variant)
                )
            }

            binding.root.setOnClickListener { onClick(place) }
        }
    }

    private companion object {
        const val TYPE_HEADER = 0
        const val TYPE_ITEM = 1
    }
}
