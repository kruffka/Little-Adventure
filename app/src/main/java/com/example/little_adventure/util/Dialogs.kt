package com.example.little_adventure

import android.content.Context
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog

/** Диалог подтверждения с необязательной кастомной разметкой. */
fun showCustomConfirmationDialog(
    context: Context,
    title: String,
    message: String,
    layoutResId: Int? = null,
    onConfirmed: () -> Unit,
    onCancelled: () -> Unit = {}
) {
    val builder = AlertDialog.Builder(context)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton("Да") { dialog, _ ->
            onConfirmed()
            dialog.dismiss()
        }
        .setNegativeButton("Нет") { dialog, _ ->
            onCancelled()
            dialog.dismiss()
        }
        .setOnCancelListener { onCancelled() }

    layoutResId?.let { resId ->
        builder.setView(LayoutInflater.from(context).inflate(resId, null))
    }

    builder.create().show()
}
