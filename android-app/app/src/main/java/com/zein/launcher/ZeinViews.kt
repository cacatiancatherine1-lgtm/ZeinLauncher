package com.zein.launcher

import android.content.Context
import android.graphics.*
import android.view.View

// Original procedural voxel twilight landscape (zero stolen images)
class ZeinBackdropView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mountainPath = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        // Twilight Sky Gradient
        p.shader = LinearGradient(
            0f, 0f, 0f, h * 0.72f,
            intArrayOf(
                Color.parseColor("#0B1628"),
                Color.parseColor("#16324F"),
                Color.parseColor("#2A5C6A"),
                Color.parseColor("#5C8D89")
            ),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, p)
        p.shader = null

        // Warm Sunset Glow
        p.shader = RadialGradient(
            w * 0.52f, h * 0.38f, w * 0.38f,
            intArrayOf(Color.parseColor("#88FDE68A"), Color.parseColor("#00FDE68A")),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.52f, h * 0.38f, w * 0.38f, p)
        p.shader = null

        // Distant Voxel Mountains
        p.color = Color.parseColor("#1B3347")
        mountainPath.reset()
        mountainPath.moveTo(0f, h * 0.62f)
        mountainPath.lineTo(w * 0.14f, h * 0.42f)
        mountainPath.lineTo(w * 0.28f, h * 0.55f)
        mountainPath.lineTo(w * 0.44f, h * 0.36f)
        mountainPath.lineTo(w * 0.60f, h * 0.52f)
        mountainPath.lineTo(w * 0.78f, h * 0.34f)
        mountainPath.lineTo(w, h * 0.48f)
        mountainPath.lineTo(w, h)
        mountainPath.lineTo(0f, h)
        mountainPath.close()
        canvas.drawPath(mountainPath, p)

        // Valley & River
        p.color = Color.parseColor("#132A2E")
        canvas.drawRect(0f, h * 0.58f, w, h, p)

        p.shader = LinearGradient(
            w * 0.4f, h * 0.58f, w * 0.6f, h,
            Color.parseColor("#2DD4BF"), Color.parseColor("#0F2938"),
            Shader.TileMode.CLAMP
        )
        val river = Path().apply {
            moveTo(w * 0.47f, h * 0.58f)
            lineTo(w * 0.53f, h * 0.58f)
            lineTo(w * 0.64f, h)
            lineTo(w * 0.38f, h)
            close()
        }
        canvas.drawPath(river, p)
        p.shader = null

        // Voxel Trees (Left & Right Foreground)
        val treeSpots = listOf(0.05f to 0.56f, 0.12f to 0.62f, 0.80f to 0.60f, 0.90f to 0.54f)
        treeSpots.forEach { (rx, ry) ->
            val tx = w * rx
            val ty = h * ry
            p.color = Color.parseColor("#3B2820")
            canvas.drawRect(tx - 8f, ty, tx + 8f, ty + 48f, p)
            p.color = Color.parseColor("#115E59")
            canvas.drawRect(tx - 28f, ty - 34f, tx + 28f, ty + 8f, p)
            p.color = Color.parseColor("#14B8A6")
            canvas.drawRect(tx - 20f, ty - 50f, tx + 20f, ty - 22f, p)
        }

        // Bottom Vignette for Crisp White Text Readability
        p.shader = LinearGradient(
            0f, h * 0.45f, 0f, h,
            Color.parseColor("#0005080F"), Color.parseColor("#D905080F"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h * 0.45f, w, h, p)
        p.shader = null
    }
}

class ZeinSkinView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    var skinColorName: String = "Frost"
        set(value) { field = value; invalidate() }

    private fun palette(): Triple<Int, Int, Int> = when (skinColorName) {
        "Cyan" -> Triple(Color.parseColor("#06B6D4"), Color.parseColor("#0E7490"), Color.parseColor("#10B981"))
        "Emerald" -> Triple(Color.parseColor("#10B981"), Color.parseColor("#065F46"), Color.parseColor("#34D399"))
        "Crimson" -> Triple(Color.parseColor("#F43F5E"), Color.parseColor("#9F1239"), Color.parseColor("#FB7185"))
        "Gold" -> Triple(Color.parseColor("#F59E0B"), Color.parseColor("#92400E"), Color.parseColor("#FCD34D"))
        else -> Triple(Color.parseColor("#E2E8F0"), Color.parseColor("#CBD5E1"), Color.parseColor("#7DD3FC"))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val (jacket, shade, hair) = palette()
        val cx = width / 2f
        val u = (minOf(width, height) / 16f).coerceAtLeast(3f)
        val sy = (height - u * 14.5f) / 2f

        p.color = Color.parseColor("#55000000")
        canvas.drawOval(cx - u * 3.4f, sy + u * 14f, cx + u * 3.4f, sy + u * 14.9f, p)

        // Legs
        p.color = shade
        canvas.drawRect(cx - u * 2f, sy + u * 9.3f, cx - u * 0.1f, sy + u * 14.3f, p)
        canvas.drawRect(cx + u * 0.1f, sy + u * 9.3f, cx + u * 2f, sy + u * 14.3f, p)

        // Jacket
        p.color = jacket
        canvas.drawRect(cx - u * 2.1f, sy + u * 4.2f, cx + u * 2.1f, sy + u * 9.3f, p)
        p.color = shade
        canvas.drawRect(cx - u * 0.25f, sy + u * 4.2f, cx + u * 0.25f, sy + u * 9.3f, p)

        // Arms
        p.color = jacket
        canvas.drawRect(cx - u * 3.5f, sy + u * 4.2f, cx - u * 2.2f, sy + u * 8.6f, p)
        canvas.drawRect(cx + u * 2.2f, sy + u * 4.2f, cx + u * 3.5f, sy + u * 8.6f, p)
        p.color = Color.parseColor("#F5D0B5")
        canvas.drawRect(cx - u * 3.5f, sy + u * 8.5f, cx - u * 2.2f, sy + u * 9.4f, p)
        canvas.drawRect(cx + u * 2.2f, sy + u * 8.5f, cx + u * 3.5f, sy + u * 9.4f, p)

        // Head
        p.color = Color.parseColor("#F5D0B5")
        canvas.drawRect(cx - u * 2.1f, sy, cx + u * 2.1f, sy + u * 4.1f, p)
        p.color = hair
        canvas.drawRect(cx - u * 2.2f, sy - u * 0.2f, cx + u * 2.2f, sy + u * 1.3f, p)
        canvas.drawRect(cx - u * 2.2f, sy + u * 1.0f, cx - u * 1.5f, sy + u * 2.2f, p)
        canvas.drawRect(cx + u * 1.5f, sy + u * 1.0f, cx + u * 2.2f, sy + u * 2.2f, p)

        // Eyes
        p.color = Color.parseColor("#0F172A")
        canvas.drawRect(cx - u * 1.4f, sy + u * 2.0f, cx - u * 0.6f, sy + u * 3.0f, p)
        canvas.drawRect(cx + u * 0.6f, sy + u * 2.0f, cx + u * 1.4f, sy + u * 3.0f, p)
        p.color = Color.WHITE
        canvas.drawRect(cx - u * 1.4f, sy + u * 2.0f, cx - u * 1.0f, sy + u * 2.4f, p)
        canvas.drawRect(cx + u * 0.6f, sy + u * 2.0f, cx + u * 1.0f, sy + u * 2.4f, p)
    }
}

class ZeinAvatarView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    var skinColorName: String = "Frost"
        set(value) { field = value; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = minOf(width, height).toFloat()
        if (s <= 0) return
        p.color = Color.parseColor("#F5D0B5")
        canvas.drawRoundRect(0f, 0f, s, s, s * 0.25f, s * 0.25f, p)
        p.color = when (skinColorName) {
            "Cyan" -> Color.parseColor("#06B6D4")
            "Emerald" -> Color.parseColor("#10B981")
            "Crimson" -> Color.parseColor("#F43F5E")
            "Gold" -> Color.parseColor("#F59E0B")
            else -> Color.parseColor("#7DD3FC")
        }
        canvas.drawRect(0f, 0f, s, s * 0.34f, p)
        p.color = Color.parseColor("#0F172A")
        canvas.drawRect(s * 0.2f, s * 0.45f, s * 0.38f, s * 0.72f, p)
        canvas.drawRect(s * 0.62f, s * 0.45f, s * 0.8f, s * 0.72f, p)
    }
}
