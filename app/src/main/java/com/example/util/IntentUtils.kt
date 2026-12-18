package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object IntentUtils {
    fun openExternalUrl(context: Context, rawUrl: String, onError: (String) -> Unit = {}) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            onError("Contact link has not been configured yet.")
            return
        }
        val normalized = if (
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("mailto:", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            val msg = "No app found to open link"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            onError(msg)
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Failed to open link")
        }
    }
}
