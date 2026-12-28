package com.example.sacheck;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** 상단 카드 배경: 청록 그라데이션 + 레이더 동심원 */
class HeroBackground extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final float density;
    private int accent = 0xFF72F2CB;

    HeroBackground(float density) { this.density = density; }

    void setAccent(int color) {
        if (color != accent) { accent = color; invalidateSelf(); }
    }

    @Override public void draw(Canvas c) {
        float w = getBounds().width(), h = getBounds().height(), r = 24 * density;
        float x = w * 0.855f, y = h * 0.46f, step = w * 0.043f;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF000000);
        paint.setShader(new LinearGradient(0, 0, w, h, 0xFF0F222C, 0xFF17464A, Shader.TileMode.CLAMP));
        c.drawRoundRect(0, 0, w, h, r, r, paint);
        paint.setShader(null);

        clip.rewind();
        clip.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        // 중심 원과 점
        circle(c, x, y, step, 55);
        circle(c, x, y, step * 0.38f, 255);
        // 바깥으로 갈수록 옅어지는 동심원
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        for (int i = 1; i <= 9; i++) circle(c, x, y, step * i, 90 - i * 8);
        // 궤도 위의 작은 점
        paint.setStyle(Paint.Style.FILL);
        circle(c, x - w * 0.104f, y - w * 0.078f, step * 0.16f, 255);
        circle(c, x + w * 0.060f, y + w * 0.206f, step * 0.16f, 255);
        c.restore();
    }

    private void circle(Canvas c, float x, float y, float radius, int alpha) {
        paint.setColor(accent);
        paint.setAlpha(alpha);
        c.drawCircle(x, y, radius, paint);
    }

    @Override public void setAlpha(int alpha) {}
    @Override public void setColorFilter(ColorFilter filter) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
