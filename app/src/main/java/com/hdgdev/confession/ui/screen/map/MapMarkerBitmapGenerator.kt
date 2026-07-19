package com.hdgdev.confession.ui.screen.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

object MapMarkerBitmapGenerator {

    /**
     * Génère l'image de fond pour l'affichage textuel des horaires du marqueur
     */
    fun generateTextBackground(): Bitmap {
        val width = 32
        val height = 16
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.parseColor("#D4E3FF")
            this.style = Paint.Style.FILL
        }
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rect, 4f, 4f, paint)
        return bitmap
    }
}
