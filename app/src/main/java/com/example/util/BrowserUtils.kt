package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri

const val VAELORIS_WEBSITE_URL = "https://ai.studio/apps/ff05c4c0-5246-4845-9b10-3f14ab65188e"

fun openExternalWebsite(
    context: Context,
    url: String = VAELORIS_WEBSITE_URL
): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}
