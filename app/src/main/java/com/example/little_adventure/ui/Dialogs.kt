package com.example.little_adventure.ui

import android.content.Context
import android.text.InputType
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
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

/** Сброс прогресса: спрашивает код, чтобы не сработало случайное долгое нажатие. */
fun showResetDialog(
    context: Context,
    title: String,
    message: String,
    successMessage: String,
    code: String,
    onReset: () -> Unit
) {
    val input = EditText(context).apply {
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        hint = "Код"
    }

    AlertDialog.Builder(context)
        .setTitle(title)
        .setMessage(message)
        .setView(input)
        .setPositiveButton("Сбросить") { _, _ ->
            if (input.text.toString() == code) {
                onReset()
                Toast.makeText(context, successMessage, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Неверный код", Toast.LENGTH_SHORT).show()
            }
        }
        .setNegativeButton("Отмена", null)
        .show()
}
