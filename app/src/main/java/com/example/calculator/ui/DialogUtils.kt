package com.example.calculator.ui

import android.content.Context
import android.text.InputType
import android.widget.EditText
import androidx.appcompat.app.AlertDialog

object DialogUtils {
    fun showTextInput(
        context: Context,
        title: String,
        message: String,
        prefill: String = "",
        onConfirm: (String) -> Unit,
        neutralText: String? = null,
        onNeutral: (() -> Unit)? = null
    ) {
        val input = EditText(context).apply {
            setText(prefill)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        val builder = AlertDialog.Builder(context)
            .setTitle(title)
            .setMessage(message)
            .setView(input)
            .setPositiveButton("OK") { _, _ -> onConfirm(input.text.toString()) }
            .setNegativeButton("Cancel", null)
        if (neutralText != null && onNeutral != null) {
            builder.setNeutralButton(neutralText) { _, _ -> onNeutral() }
        }
        builder.show()
    }

    fun showMessage(context: Context, title: String, message: String) {
        AlertDialog.Builder(context)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
}
