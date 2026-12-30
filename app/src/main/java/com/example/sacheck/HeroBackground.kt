package com.example.sacheck

import android.graphics.*
import android.graphics.drawable.Drawable

/** 상단 카드 배경: 청록 그라데이션 + 레이더 동심원 */
class HeroBackground(private val density: Float) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()

    var accent = 0xFF72F2CB.toInt()
        set(value) {
            if (field != value) {
                field = value
                invalidateSelf()
            }
        }

    override fun draw(c: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        val r = 24 * density
        val x = w * 0.855f
        val y = h * 0.46f
        val step = w * 0.043f

        paint.style = Paint.Style.FILL
        paint.color = 0xFF000000.toInt()
        paint.shader = LinearGradient(0f, 0f, w, h, 0xFF0F222C.toInt(), 0xFF17464A.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(0f, 0f, w, h, r, r, paint)
        paint.shader = null

        clip.rewind()
        clip.addRoundRect(0f, 0f, w, h, r, r, Path.Direction.CW)
        c.save()
        c.clipPath(clip)
        circle(c, x, y, step, 55)
        circle(c, x, y, step * 0.38f, 255)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density
        for (i in 1..9) circle(c, x, y, step * i, 90 - i * 8)
        paint.style = Paint.Style.FILL
        circle(c, x - w * 0.104f, y - w * 0.078f, step * 0.16f, 255)
        circle(c, x + w * 0.060f, y + w * 0.206f, step * 0.16f, 255)
        c.restore()
    }

    private fun circle(c: Canvas, x: Float, y: Float, radius: Float, alpha: Int) {
        paint.color = accent
        paint.alpha = alpha
        c.drawCircle(x, y, radius, paint)
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(filter: ColorFilter?) {}
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
