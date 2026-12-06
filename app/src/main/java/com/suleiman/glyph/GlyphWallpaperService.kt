package com.suleiman.glyph

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

class GlyphWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = GlyphEngine()

    inner class GlyphEngine : Engine() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var image: Bitmap? = null
        private var lastUri = ""
        private val prefs by lazy { getSharedPreferences("glyph_preferences", MODE_PRIVATE) }

        private val ticker = object : Runnable {
            override fun run() {
                if (!visible) return
                drawFrame()
                handler.postDelayed(this, if (prefs.getBoolean("show_seconds", false)) 1_000L else 60_000L)
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(ticker)
            if (visible) { drawFrame(); handler.postDelayed(ticker, 1_000L) }
        }
        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            drawFrame()
        }
        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(ticker)
            super.onSurfaceDestroyed(holder)
        }
        override fun onDestroy() {
            visible = false
            handler.removeCallbacks(ticker)
            image?.recycle()
            image = null
            super.onDestroy()
        }

        private fun loadWallpaper() {
            val uri = prefs.getString("wallpaper_uri", "") ?: ""
            if (uri == lastUri) return
            lastUri = uri
            image?.recycle()
            image = try {
                if (uri.isNotBlank()) {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    val sample = max(1, max(bounds.outWidth / 1440, bounds.outHeight / 2560))
                    contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply {
                            inSampleSize = sample
                            inPreferredConfig = Bitmap.Config.RGB_565
                        })
                    }
                } else null
            } catch (_: Exception) { null }
        }

        private fun drawFrame() {
            if (!visible) return
            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockCanvas() ?: return
                loadWallpaper()
                val w = canvas.width.toFloat()
                val h = canvas.height.toFloat()
                canvas.drawColor(Color.rgb(9, 6, 19))
                image?.let { bmp ->
                    val scale = max(w / bmp.width, h / bmp.height)
                    val sw = bmp.width * scale
                    val sh = bmp.height * scale
                    val dst = RectF((w - sw) / 2f, (h - sh) / 2f, (w + sw) / 2f, (h + sh) / 2f)
                    paint.alpha = 255
                    canvas.drawBitmap(bmp, null, dst, paint)
                    paint.color = Color.argb(78, 8, 3, 24)
                    canvas.drawRect(0f, 0f, w, h, paint)
                }
                val color = prefs.getInt("clock_color", Color.rgb(202, 168, 255))
                val size = prefs.getInt("clock_size", 104).toFloat() * w / 440f
                val style = prefs.getString("font_style", "DISPLAY") ?: "DISPLAY"
                val is24 = prefs.getBoolean("24_hour", false)
                val time = SimpleDateFormat(if (is24) "HH:mm" else "h:mm", Locale.getDefault()).format(Date())
                val date = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
                val anchor = prefs.getString("placement", "CENTER") ?: "CENTER"
                val cx = w * .5f
                val cy = when (anchor) { "TOP" -> h * .23f; "BOTTOM" -> h * .69f; else -> h * .39f }

                paint.color = color
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = typeface(style)
                paint.textSize = size
                if (prefs.getBoolean("glow_enabled", true)) paint.setShadowLayer(22f, 0f, 0f, color)
                val maxWidth = w * .88f
                val measured = paint.measureText(time)
                val fittedSize = if (measured > maxWidth) size * (maxWidth / measured) else size
                drawAdaptiveText(canvas, time, cx, cy, fittedSize, color, style)
                paint.clearShadowLayer()

                paint.textSize = max(18f, size * .19f)
                paint.color = Color.argb(230, 244, 231, 255)
                if (prefs.getBoolean("show_date", true)) canvas.drawText(date, cx, cy - size * .88f, paint)
                if (prefs.getBoolean("show_seconds", false)) {
                    paint.textSize = max(15f, size * .2f)
                    paint.color = color
                    canvas.drawText(SimpleDateFormat("ss", Locale.getDefault()).format(Date()), cx, cy + size * .45f, paint)
                }
                if (prefs.getBoolean("show_signature", false)) {
                    paint.textSize = 12f
                    paint.color = Color.argb(160, 255, 255, 255)
                    canvas.drawText("GLYPH  •  TIME, SHAPED BY YOU", cx, h * .94f, paint)
                }
            } catch (_: Exception) {
            } finally {
                if (canvas != null) try { surfaceHolder.unlockCanvasAndPost(canvas) } catch (_: Exception) { }
            }
        }

        private fun drawAdaptiveText(canvas: Canvas, text: String, centerX: Float, baseline: Float, size: Float, color: Int, style: String) {
            val chars = text.toCharArray()
            paint.textSize = size
            paint.color = color
            paint.typeface = typeface(style)
            val widths = chars.map { paint.measureText(it.toString()) }
            val spacing = size * .012f
            val total = widths.sum() + spacing * (chars.size - 1).coerceAtLeast(0)
            var x = centerX - total / 2f
            val bitmap = image
            chars.forEachIndexed { index, ch ->
                val cw = widths[index]
                val px = if (bitmap != null) ((x + cw / 2f) / canvas.width * bitmap.width).toInt().coerceIn(0, bitmap.width - 1) else 0
                val py = if (bitmap != null) (baseline / canvas.height * bitmap.height).toInt().coerceIn(0, bitmap.height - 1) else 0
                val pixel = if (bitmap != null) bitmap.getPixel(px, py) else Color.BLACK
                val luminance = if (bitmap != null) (Color.red(pixel) * .299 + Color.green(pixel) * .587 + Color.blue(pixel) * .114) / 255.0 else .3
                val stretchX = (1.04f - luminance.toFloat() * .11f).coerceIn(.91f, 1.08f)
                val stretchY = (1f + ((index % 3) - 1) * .018f) * if (luminance > .72) .985f else 1.015f
                canvas.save()
                canvas.translate(x + cw / 2f, baseline)
                canvas.scale(stretchX, stretchY)
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText(ch.toString(), 0f, 0f, paint)
                canvas.restore()
                x += cw + spacing
            }
        }

        private fun typeface(style: String): Typeface = when (style) {
            "SERIF" -> Typeface.create("serif", Typeface.NORMAL)
            "MONO" -> Typeface.create("monospace", Typeface.BOLD)
            "LIGHT" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            "THIN" -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
            "ROUNDED" -> Typeface.create("sans-serif-rounded", Typeface.BOLD)
            "CONDENSED" -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
            "BLACK" -> Typeface.create("sans-serif-black", Typeface.NORMAL)
            "ITALIC" -> Typeface.create("sans-serif", Typeface.ITALIC)
            else -> Typeface.create("sans-serif", Typeface.BOLD)
        }
    }
}
