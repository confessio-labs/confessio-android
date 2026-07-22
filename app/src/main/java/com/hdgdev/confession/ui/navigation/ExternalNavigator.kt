package com.hdgdev.confession.ui.navigation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

object ExternalNavigator {
    private const val TAG = "ExternalNavigator"

    fun openWebsite(context: Context, url: String): Boolean {
        val trimmedUrl = url.trim()
        if (!trimmedUrl.startsWith("http://", ignoreCase = true) &&
            !trimmedUrl.startsWith("https://", ignoreCase = true)
        ) {
            Log.w(TAG, "Unsafe scheme rejected for URL: $trimmedUrl")
            return false
        }

        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmedUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "No browser activity found for $trimmedUrl", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error opening web URL $trimmedUrl", e)
            false
        }
    }

    fun openDirections(context: Context, latitude: Double, longitude: Double, label: String): Boolean {
        val encodedLabel = Uri.encode(label.trim())
        val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")

        return try {
            val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "No navigation app found for $geoUri", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error opening directions $geoUri", e)
            false
        }
    }
}
