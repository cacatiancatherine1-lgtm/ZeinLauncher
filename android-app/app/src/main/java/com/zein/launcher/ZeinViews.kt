package com.zein.launcher

import android.content.Context
import android.graphics.*
import android.view.View
import java.io.File
import kotlin.random.Random

object ZeinSkinHelper {
    fun loadAccountBitmap(ctx: Context, accountId: String, fallbackStyle: String): Bitmap {
        val file = File(ctx.filesDir, "skins/$accountId.png")
        if (file.exists()) {
            val raw = BitmapFactory.decodeFile(file.absolutePath)
            if (raw != null) return normalizeSkin(raw)
        }
        return createBuiltInMinecraftSkin(fallbackStyle)
    }

    fun normalizeSkin(raw: Bitmap): Bitmap {
        val targetH = if (raw.width == raw.height * 2) 32 else 64
        return if (raw.width == 64 && (raw.height == 64 || raw.height == 32)) raw
        else Bitmap.createScaledBitmap(raw, 64, targetH, false)
    }

    fun createBuiltInMinecraftSkin(style: String): Bitmap {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val rng = Random(style.hashCode())
        val (shirtBase, pantsBase, hairBase, eyeColor) = when (style) {
            "Cyan" -> listOf("#0891B2", "#1E293B", "#0F172A", "#22D3EE")
            "Emerald" -> listOf("#059669", "#1F2937", "#14532D", "#34D399")
            "Crimson" -> listOf("#E11D48", "#18181B", "#27272A", "#FB7185")
            "Gold" -> listOf("#D97706", "#292524", "#451A03", "#FBBF24")
            else -> listOf("#00AFAF", "#333C9C", "#3B2618", "#4A43A6")
        }

        fun shade(hex: String, delta: Int): Int {
            val c = Color.parseColor(hex)
            return Color.rgb(
                (Color.red(c) + delta).coerceIn(0, 255),
                (Color.green(c) + delta).coerceIn(0, 255),
                (Color.blue(c) + delta).coerceIn(0, 255)
            )
        }

        fun fillNoisy(x0: Int, y0: Int, w: Int, h: Int, hex: String, spread: Int = 12) {
            for (y in y0 until y0 + h) for (x in x0 until x0 + w) {
                bmp.setPixel(x, y, shade(hex, rng.nextInt(-spread, spread + 1)))
            }
        }

        fillNoisy(0, 8, 32, 8, "#C89572", 10)
        fillNoisy(8, 0, 8, 8, hairBase, 12)
        fillNoisy(8, 8, 8, 2, hairBase, 10)
        bmp.setPixel(8, 10, shade(hairBase, 0)); bmp.setPixel(15, 10, shade(hairBase, 0))
        fillNoisy(0, 8, 8, 4, hairBase, 10); fillNoisy(16, 8, 8, 4, hairBase, 10)
        bmp.setPixel(9, 12, Color.WHITE); bmp.setPixel(10, 12, Color.parseColor(eyeColor))
        bmp.setPixel(13, 12, Color.parseColor(eyeColor)); bmp.setPixel(14, 12, Color.WHITE)
        bmp.setPixel(11, 13, shade("#A67252", 0)); bmp.setPixel(12, 13, shade("#A67252", -8))
        fillNoisy(10, 14, 4, 2, "#7C4D34", 6)

        fillNoisy(16, 20, 24, 12, shirtBase, 12)
        bmp.setPixel(23, 20, shade("#C89572", 0)); bmp.setPixel(24, 20, shade("#C89572", 0))
        fillNoisy(40, 20, 16, 4, shirtBase, 10); fillNoisy(40, 24, 16, 8, "#C89572", 10)
        fillNoisy(32, 52, 16, 4, shirtBase, 10); fillNoisy(32, 56, 16, 8, "#C89572", 10)
        fillNoisy(0, 20, 16, 10, pantsBase, 10); fillNoisy(0, 30, 16, 2, "#4B4B4B", 8)
        fillNoisy(16, 52, 16, 10, pantsBase, 10); fillNoisy(16, 62, 16, 2, "#4B4B4B", 8)
        return bmp
    }
}

class ZeinBackdropView(ctx: Context) : View(ctx) {
    private val p = Paint()
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        p.shader = LinearGradient(
            0f, 0f, 0f, h * 0.72f,
            intArrayOf(Color.parseColor("#0A1628"), Color.parseColor("#163450"), Color.parseColor("#3B7A7A")),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, p); p.shader = null

        p.color = Color.parseColor("#44E2E8F0")
        val bs = (w / 48f).coerceAtLeast(12f)
        listOf(0.10f to 0.14f, 0.42f to 0.10f, 0.74f to 0.18f).forEach { (rx, ry) ->
            val cx = w * rx; val cy = h * ry
            canvas.drawRect(cx, cy, cx + bs * 4, cy + bs, p)
            canvas.drawRect(cx + bs, cy - bs * 0.7f, cx + bs * 3, cy, p)
        }

        val hills = listOf(0.56f, 0.50f, 0.44f, 0.48f, 0.54f, 0.42f, 0.38f, 0.45f, 0.52f, 0.40f, 0.48f)
        val stepW = w / hills.size
        p.color = Color.parseColor("#1A3548")
        hills.forEachIndexed { idx, topR -> canvas.drawRect(idx * stepW, h * topR, (idx + 1) * stepW + 1f, h, p) }

        p.color = Color.parseColor("#15332A"); canvas.drawRect(0f, h * 0.62f, w, h, p)
        p.color = Color.parseColor("#1F4B3B"); canvas.drawRect(0f, h * 0.62f, w, h * 0.66f, p)
        p.color = Color.parseColor("#1D6F7A"); canvas.drawRect(w * 0.44f, h * 0.62f, w * 0.56f, h, p)
        p.color = Color.parseColor("#2DD4BF"); canvas.drawRect(w * 0.46f, h * 0.64f, w * 0.54f, h * 0.68f, p)

        listOf(0.06f to 0.58f, 0.14f to 0.64f, 0.80f to 0.61f, 0.90f to 0.56f).forEach { (rx, ry) ->
            val tx = w * rx; val ty = h * ry
            p.color = Color.parseColor("#4A3222"); canvas.drawRect(tx - bs * 0.35f, ty, tx + bs * 0.35f, ty + bs * 2.2f, p)
            p.color = Color.parseColor("#115E59"); canvas.drawRect(tx - bs * 1.2f, ty - bs * 1.4f, tx + bs * 1.2f, ty + bs * 0.2f, p)
            p.color = Color.parseColor("#0D9488"); canvas.drawRect(tx - bs * 0.8f, ty - bs * 2.1f, tx + bs * 0.8f, ty - bs * 1.2f, p)
        }

        p.shader = LinearGradient(0f, h * 0.48f, 0f, h, Color.parseColor("#0005080F"), Color.parseColor("#D905080F"), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, h * 0.48f, w, h, p); p.shader = null
    }
}

class ZeinSkinView(ctx: Context) : View(ctx) {
    private val pixelPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#55000000") }
    private val sideShade = Paint().apply { color = Color.parseColor("#38000000") }
    private var skinBmp: Bitmap = ZeinSkinHelper.createBuiltInMinecraftSkin("Classic")

    fun setSkin(bmp: Bitmap) { skinBmp = bmp; invalidate() }

    private fun drawPart(c: Canvas, sx: Int, sy: Int, sw: Int, sh: Int, l: Float, t: Float, r: Float, b: Float) {
        if (sx + sw <= skinBmp.width && sy + sh <= skinBmp.height) {
            c.drawBitmap(skinBmp, Rect(sx, sy, sx + sw, sy + sh), RectF(l, t, r, b), pixelPaint)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val px = (minOf(width / 18f, height / 34f)).coerceAtLeast(2f)
        val top = (height - px * 32f) / 2f
        canvas.drawOval(cx - px * 6f, top + px * 31f, cx + px * 6f, top + px * 32.8f, shadowPaint)

        drawPart(canvas, 8, 8, 8, 8, cx - px * 4f, top, cx + px * 4f, top + px * 8f)
        drawPart(canvas, 40, 8, 8, 8, cx - px * 4.3f, top - px * 0.3f, cx + px * 4.3f, top + px * 8.3f)
        drawPart(canvas, 16, 8, 4, 8, cx + px * 4f, top + px * 0.4f, cx + px * 5.2f, top + px * 8.2f)
        canvas.drawRect(cx + px * 4f, top + px * 0.4f, cx + px * 5.2f, top + px * 8.2f, sideShade)

        drawPart(canvas, 20, 20, 8, 12, cx - px * 4f, top + px * 8f, cx + px * 4f, top + px * 20f)
        drawPart(canvas, 20, 36, 8, 12, cx - px * 4.2f, top + px * 8f, cx + px * 4.2f, top + px * 20f)
        drawPart(canvas, 44, 20, 4, 12, cx - px * 8f, top + px * 8f, cx - px * 4f, top + px * 20f)
        drawPart(canvas, 44, 36, 4, 12, cx - px * 8.2f, top + px * 8f, cx - px * 4f, top + px * 20f)

        if (skinBmp.height >= 64) {
            drawPart(canvas, 36, 52, 4, 12, cx + px * 4f, top + px * 8f, cx + px * 8f, top + px * 20f)
            drawPart(canvas, 52, 52, 4, 12, cx + px * 4f, top + px * 8f, cx + px * 8.2f, top + px * 20f)
        } else {
            drawPart(canvas, 44, 20, 4, 12, cx + px * 4f, top + px * 8f, cx + px * 8f, top + px * 20f)
        }

        drawPart(canvas, 4, 20, 4, 12, cx - px * 4f, top + px * 20f, cx, top + px * 32f)
        drawPart(canvas, 4, 36, 4, 12, cx - px * 4.1f, top + px * 20f, cx, top + px * 32f)
        if (skinBmp.height >= 64) {
            drawPart(canvas, 20, 52, 4, 12, cx, top + px * 20f, cx + px * 4f, top + px * 32f)
            drawPart(canvas, 4, 52, 4, 12, cx, top + px * 20f, cx + px * 4.1f, top + px * 32f)
        } else {
            drawPart(canvas, 4, 20, 4, 12, cx, top + px * 20f, cx + px * 4f, top + px * 32f)
        }
    }
}

class ZeinAvatarView(ctx: Context) : View(ctx) {
    private val pixelPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private var skinBmp: Bitmap = ZeinSkinHelper.createBuiltInMinecraftSkin("Classic")
    fun setSkin(bmp: Bitmap) { skinBmp = bmp; invalidate() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = minOf(width, height).toFloat()
        if (s <= 0) return
        val dst = RectF(0f, 0f, s, s)
        canvas.drawBitmap(skinBmp, Rect(8, 8, 16, 16), dst, pixelPaint)
        if (skinBmp.width >= 48 && skinBmp.height >= 16) {
            canvas.drawBitmap(skinBmp, Rect(40, 8, 48, 16), dst, pixelPaint)
        }
    }
}
