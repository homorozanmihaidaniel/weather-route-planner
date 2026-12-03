package com.example.myapplication.ui.components

import android.graphics.*

/**
 * Generează iconițe bitmap de autobuz privit de sus (orientat cu fața în sus / Nord = 0°),
 * colorate după culoarea liniei, pentru randare performantă și rotire în Mapbox SymbolLayer.
 */
object BusIconGenerator {

    private const val WIDTH = 84
    private const val HEIGHT = 144

    fun createTopDownBusBitmap(colorHex: String): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bodyColor = try {
            Color.parseColor(colorHex)
        } catch (_: Exception) {
            Color.parseColor("#1976D2")
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Umbră discretă sub autobuz
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(70, 0, 0, 0)
        canvas.drawRoundRect(RectF(18f, 13f, 70f, 136f), 14f, 14f, paint)

        // 2. Oglinzi laterale (aproape de față)
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(RectF(6f, 24f, 16f, 34f), 3f, 3f, paint)
        canvas.drawRoundRect(RectF(68f, 24f, 78f, 34f), 3f, 3f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = Color.WHITE
        canvas.drawRoundRect(RectF(6f, 24f, 16f, 34f), 3f, 3f, paint)
        canvas.drawRoundRect(RectF(68f, 24f, 78f, 34f), 3f, 3f, paint)

        // 3. Caroseria principală (culoarea liniei)
        val bodyRect = RectF(14f, 10f, 70f, 132f)
        paint.style = Paint.Style.FILL
        paint.color = bodyColor
        canvas.drawRoundRect(bodyRect, 15f, 15f, paint)

        // Contur alb exterior
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3.5f
        paint.color = Color.WHITE
        canvas.drawRoundRect(bodyRect, 15f, 15f, paint)

        // 4. Acoperiș ușor mai luminos + unități AC
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(45, 255, 255, 255)
        canvas.drawRoundRect(RectF(20f, 40f, 64f, 112f), 8f, 8f, paint)

        // Unități AC pe plafon (spate și față-mijloc)
        paint.color = Color.argb(190, 241, 245, 249)
        canvas.drawRoundRect(RectF(28f, 46f, 56f, 62f), 4f, 4f, paint)
        canvas.drawRoundRect(RectF(28f, 88f, 56f, 104f), 4f, 4f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        paint.color = Color.argb(140, 51, 65, 85)
        canvas.drawRoundRect(RectF(28f, 46f, 56f, 62f), 4f, 4f, paint)
        canvas.drawRoundRect(RectF(28f, 88f, 56f, 104f), 4f, 4f, paint)

        // 5. Parbriz frontal mare (sus = direcția de mers)
        val windshieldPath = Path().apply {
            moveTo(20f, 18f)
            quadTo(42f, 13f, 64f, 18f)
            lineTo(61f, 34f)
            quadTo(42f, 31f, 23f, 34f)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#0F172A")
        canvas.drawPath(windshieldPath, paint)

        // Reflexie discretă pe parbriz
        paint.color = Color.argb(75, 255, 255, 255)
        paint.strokeWidth = 2.2f
        paint.style = Paint.Style.STROKE
        canvas.drawLine(26f, 22f, 38f, 20f, paint)

        // 6. Lunetă spate (jos)
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(RectF(24f, 118f, 60f, 126f), 4f, 4f, paint)

        // 7. Faruri față (galben/alb strălucitor)
        paint.color = Color.parseColor("#FEF08A")
        canvas.drawRoundRect(RectF(18f, 10f, 27f, 14f), 2f, 2f, paint)
        canvas.drawRoundRect(RectF(57f, 10f, 66f, 14f), 2f, 2f, paint)

        // 8. Stopuri spate (roșu)
        paint.color = Color.parseColor("#EF4444")
        canvas.drawRoundRect(RectF(18f, 128f, 27f, 132f), 2f, 2f, paint)
        canvas.drawRoundRect(RectF(57f, 128f, 66f, 132f), 2f, 2f, paint)

        return bitmap
    }
}
