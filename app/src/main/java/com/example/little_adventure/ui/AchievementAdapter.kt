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
import com.example.little_adventure.model.AchievementProgress
import com.example.little_adventure.model.Place

/** Список ачивок: карточка с иконкой категории, описанием и статусом. */
class AchievementAdapter(
    private val context: Context,
    private val progress: List<AchievementProgress>,
    private val onClick: (Place) -> Unit
) : RecyclerView.Adapter<AchievementAdapter.Holder>() {

    private var items: List<Place> = emptyList()

    fun submit(newItems: List<Place>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemAchievementBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    override fun getItemCount(): Int = items.size

    inner class Holder(private val binding: ItemAchievementBinding) :
        RecyclerView.ViewHolder(binding.root) {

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
}
