package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.BackgroundTheme
import com.example.data.BodyAction
import com.example.data.CameraMove
import com.example.data.CartoonScene
import com.example.data.CharacterMood
import com.example.data.CharacterType
import com.example.data.SceneCharacter
import com.example.data.safeAction
import com.example.data.safeCamera
import com.example.data.safeCharType
import com.example.data.safeEnumValueOf
import com.example.data.safeMood
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Shared 2D Cartoon Canvas renderer used by both the live Jetpack Compose Stage Preview
 * and the real on-device MediaCodec MP4 video exporter so preview and export match 1:1.
 */
class CartoonRenderer(context: Context) {

    private val appContext = context.applicationContext
    private val bgBitmapCache = mutableMapOf<BackgroundTheme, Bitmap?>()

    private val bengaliTypeface: Typeface = runCatching {
        ResourcesCompat.getFont(appContext, R.font.noto_sans_bengali)
    }.getOrNull() ?: Typeface.DEFAULT_BOLD

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bengaliTypeface
    }
    private val path = Path()
    private val rectF = RectF()

    private fun getBgBitmap(theme: BackgroundTheme): Bitmap? {
        if (bgBitmapCache.containsKey(theme)) return bgBitmapCache[theme]
        val resId = when (theme) {
            BackgroundTheme.VILLAGE -> R.drawable.img_bg_village
            BackgroundTheme.RIVER -> R.drawable.img_bg_river
            BackgroundTheme.SCHOOL -> R.drawable.img_bg_school
            else -> 0
        }
        val bmp = if (resId != 0) {
            runCatching { BitmapFactory.decodeResource(appContext.resources, resId) }.getOrNull()
        } else null
        bgBitmapCache[theme] = bmp
        return bmp
    }

    fun renderFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        scene: CartoonScene,
        elapsedInSceneSec: Float,
        totalTimeSec: Float,
        isPlaying: Boolean,
        talkLevel: Float,
        showSubtitles: Boolean,
        overlayText: String,
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val bgTheme = safeEnumValueOf(scene.background)
        val camera = safeCamera(scene.cameraMove)
        val progress = (elapsedInSceneSec / scene.durationSec.coerceAtLeast(0.5f)).coerceIn(0f, 1f)

        // Clear
        canvas.drawColor(Color.parseColor("#0B1120"))

        canvas.save()
        // Camera transform
        when (camera) {
            CameraMove.ZOOM_IN -> {
                val scale = 1f + 0.11f * progress
                canvas.scale(scale, scale, w / 2f, h * 0.56f)
            }
            CameraMove.ZOOM_OUT -> {
                val scale = 1.11f - 0.11f * progress
                canvas.scale(scale, scale, w / 2f, h * 0.56f)
            }
            CameraMove.PAN_LEFT -> {
                val scale = 1.09f
                val tx = (w * 0.035f) * (1f - 2f * progress)
                canvas.scale(scale, scale, w / 2f, h / 2f)
                canvas.translate(tx, 0f)
            }
            CameraMove.PAN_RIGHT -> {
                val scale = 1.09f
                val tx = (-w * 0.035f) * (1f - 2f * progress)
                canvas.scale(scale, scale, w / 2f, h / 2f)
                canvas.translate(tx, 0f)
            }
            CameraMove.STATIC -> Unit
        }

        // Background
        drawBackground(canvas, w, h, bgTheme, totalTimeSec, scene.useIllustratedBg)

        // Determine responsive character scale & stage placement
        val isPortrait = h > w * 1.15f
        val isSquare = !isPortrait && h > w * 0.85f
        val charScale = when {
            isPortrait -> (w / 460f).coerceIn(0.62f, 2.5f)
            isSquare -> (h / 510f).coerceIn(0.62f, 2.4f)
            else -> (h / 455f).coerceIn(0.52f, 2.6f)
        }
        val groundY = when {
            isPortrait -> h * 0.66f
            isSquare -> h * 0.63f
            else -> h * 0.63f
        }

        val speaking1 = scene.speakerSide == 1
        val speaking2 = scene.isDuet && scene.speakerSide == 2

        if (scene.isDuet) {
            val leftX = if (isPortrait) w * 0.28f else w * 0.26f
            val rightX = if (isPortrait) w * 0.72f else w * 0.74f
            drawCharacter(
                canvas = canvas,
                char = scene.char1,
                cx = leftX,
                cy = groundY,
                scale = charScale,
                flipX = false,
                t = totalTimeSec,
                isTalking = isPlaying && speaking1,
                talkLevel = if (isPlaying && speaking1) talkLevel else 0f,
                highlightName = speaking1,
            )
            drawCharacter(
                canvas = canvas,
                char = scene.char2,
                cx = rightX,
                cy = groundY,
                scale = charScale,
                flipX = true,
                t = totalTimeSec,
                isTalking = isPlaying && speaking2,
                talkLevel = if (isPlaying && speaking2) talkLevel else 0f,
                highlightName = speaking2,
            )
        } else {
            val centerX = w * 0.50f
            drawCharacter(
                canvas = canvas,
                char = scene.char1,
                cx = centerX,
                cy = groundY,
                scale = charScale * 1.12f,
                flipX = false,
                t = totalTimeSec,
                isTalking = isPlaying,
                talkLevel = if (isPlaying) talkLevel else 0f,
                highlightName = true,
            )
        }
        canvas.restore()

        // Speech bubble above speaker (for clear comic storytelling)
        if (scene.dialogue.isNotBlank()) {
            drawSpeechBubble(
                canvas = canvas,
                w = w,
                h = h,
                text = scene.dialogue,
                speakerSide = scene.speakerSide,
                isDuet = scene.isDuet,
                isPortrait = isPortrait,
            )
        }

        // Ad CTA banner if present
        if (scene.ctaHeadline.isNotBlank() || scene.ctaButtonText.isNotBlank()) {
            drawCtaOverlay(canvas, w, h, scene.ctaHeadline, scene.ctaButtonText, totalTimeSec)
        }

        // Subtitle bar
        if (showSubtitles && scene.dialogue.isNotBlank()) {
            drawSubtitleBar(canvas, w, h, scene.dialogue, if (scene.speakerSide == 2 && scene.isDuet) scene.char2.name else scene.char1.name)
        }

        // Brand / watermark text overlay
        if (overlayText.isNotBlank()) {
            drawWatermarkBadge(canvas, w, h, overlayText)
        }
    }

    fun renderCharacterPortrait(
        canvas: Canvas,
        width: Int,
        height: Int,
        char: SceneCharacter,
        t: Float = 0f,
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        // Soft radial studio backdrop
        paint.shader = LinearGradient(
            0f, 0f, w, h,
            Color.parseColor("#1E293B"),
            Color.parseColor("#0B1120"),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Accent ring glow behind head
        paint.color = (char.shirtColorHex.toInt() and 0x00FFFFFF) or 0x26000000
        canvas.drawCircle(w / 2f, h * 0.44f, min(w, h) * 0.38f, paint)

        val scale = (min(w, h) / 210f)
        drawCharacter(
            canvas = canvas,
            char = char,
            cx = w / 2f,
            cy = h * 0.54f,
            scale = scale,
            flipX = false,
            t = t,
            isTalking = false,
            talkLevel = 0f,
            highlightName = false,
            drawBadge = false,
        )
    }

    private fun drawBackground(
        canvas: Canvas,
        w: Float,
        h: Float,
        theme: BackgroundTheme,
        t: Float,
        useIllustratedBg: Boolean,
    ) {
        val bmp = if (useIllustratedBg) getBgBitmap(theme) else null
        if (bmp != null) {
            // Center-crop bitmap to fill stage
            val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat()
            val viewRatio = w / h
            val dst = RectF(0f, 0f, w, h)
            val src = if (bmpRatio > viewRatio) {
                val cropW = (bmp.height * viewRatio).toInt()
                val left = (bmp.width - cropW) / 2
                android.graphics.Rect(left, 0, left + cropW, bmp.height)
            } else {
                val cropH = (bmp.width / viewRatio).toInt()
                val top = (bmp.height - cropH) / 2
                android.graphics.Rect(0, top, bmp.width, top + cropH)
            }
            paint.color = Color.WHITE
            canvas.drawBitmap(bmp, src, dst, paint)
            // Subtle ambient flying birds / sparkles on top so the scene feels alive
            drawAmbientLife(canvas, w, h, t, darkSky = theme == BackgroundTheme.CITY_NIGHT)
            return
        }

        // Procedural animated backgrounds (mirrors and elevates the HTML prototype!)
        when (theme) {
            BackgroundTheme.VILLAGE -> {
                paint.shader = LinearGradient(0f, 0f, 0f, h * 0.7f, Color.parseColor("#38BDF8"), Color.parseColor("#BAE6FD"), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h * 0.72f, paint)
                paint.shader = null
                // Glowing sun
                paint.color = Color.parseColor("#55FDE047")
                canvas.drawCircle(w * 0.84f, h * 0.16f, h * 0.13f, paint)
                paint.color = Color.parseColor("#FDE047")
                canvas.drawCircle(w * 0.84f, h * 0.16f, h * 0.082f, paint)
                drawClouds(canvas, w, h, t, 3)
                // Distant hills
                paint.color = Color.parseColor("#4ADE80")
                rectF.set(-w * 0.15f, h * 0.56f, w * 0.75f, h * 0.94f)
                canvas.drawOval(rectF, paint)
                paint.color = Color.parseColor("#16A34A")
                rectF.set(w * 0.35f, h * 0.59f, w * 1.15f, h * 0.96f)
                canvas.drawOval(rectF, paint)
                // Foreground grass
                paint.color = Color.parseColor("#22C55E")
                canvas.drawRect(0f, h * 0.69f, w, h, paint)
                // Cozy village hut
                val hx = w * 0.43f
                val hy = h * 0.54f
                val hw = min(w, h) * 0.24f
                val hh = hw * 0.68f
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawRect(hx, hy, hx + hw, hy + hh, paint)
                paint.color = Color.parseColor("#78350F")
                canvas.drawRect(hx + hw * 0.38f, hy + hh * 0.45f, hx + hw * 0.62f, hy + hh, paint)
                path.reset()
                path.moveTo(hx - hw * 0.14f, hy + 2f)
                path.lineTo(hx + hw * 0.5f, hy - hh * 0.66f)
                path.lineTo(hx + hw * 1.14f, hy + 2f)
                path.close()
                paint.color = Color.parseColor("#92400E")
                canvas.drawPath(path, paint)
                drawAmbientLife(canvas, w, h, t, false)
            }
            BackgroundTheme.RIVER -> {
                paint.shader = LinearGradient(0f, 0f, 0f, h * 0.56f, Color.parseColor("#7DD3FC"), Color.parseColor("#FED7AA"), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h * 0.57f, paint)
                paint.shader = null
                drawClouds(canvas, w, h, t, 2)
                paint.shader = LinearGradient(0f, h * 0.55f, 0f, h * 0.78f, Color.parseColor("#0EA5E9"), Color.parseColor("#0369A1"), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, h * 0.55f, w, h * 0.79f, paint)
                paint.shader = null
                // Shimmering waves
                strokePaint.color = Color.parseColor("#66E0F2FE")
                strokePaint.strokeWidth = h * 0.008f
                for (i in 0..5) {
                    val wy = h * (0.59f + i * 0.032f)
                    val wx = ((t * 28f + i * 90f) % (w + 100f)) - 50f
                    canvas.drawLine(wx, wy, wx + w * 0.1f, wy, strokePaint)
                }
                // Rocking wooden boat
                val bx = w * 0.42f + sin(t * 1.1f) * w * 0.03f
                val by = h * 0.62f + cos(t * 1.8f) * h * 0.009f
                val bw = w * 0.18f
                path.reset()
                path.moveTo(bx, by)
                path.lineTo(bx + bw, by)
                path.lineTo(bx + bw * 0.8f, by + h * 0.055f)
                path.lineTo(bx + bw * 0.2f, by + h * 0.055f)
                path.close()
                paint.color = Color.parseColor("#78350F")
                canvas.drawPath(path, paint)
                // Green river bank
                paint.color = Color.parseColor("#16A34A")
                canvas.drawRect(0f, h * 0.76f, w, h, paint)
                drawAmbientLife(canvas, w, h, t, false)
            }
            BackgroundTheme.SCHOOL -> {
                paint.shader = LinearGradient(0f, 0f, 0f, h * 0.72f, Color.parseColor("#60A5FA"), Color.parseColor("#DBEAFE"), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h * 0.72f, paint)
                paint.shader = null
                drawClouds(canvas, w, h, t, 3)
                val sx = w * 0.27f
                val sw = w * 0.46f
                val sy = h * 0.38f
                val sh = h * 0.33f
                paint.color = Color.parseColor("#FEF08A")
                canvas.drawRect(sx, sy, sx + sw, sy + sh, paint)
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRect(sx - sw * 0.04f, sy - h * 0.04f, sx + sw * 1.04f, sy + h * 0.01f, paint)
                // Waving flag
                val poleX = w * 0.5f
                strokePaint.color = Color.parseColor("#334155")
                strokePaint.strokeWidth = 6f
                canvas.drawLine(poleX, sy - h * 0.04f, poleX, sy - h * 0.2f, strokePaint)
                val wave = sin(t * 4f) * 5f
                paint.color = Color.parseColor("#15803D")
                canvas.drawRect(poleX + 2f, sy - h * 0.19f + wave * 0.3f, poleX + w * 0.075f, sy - h * 0.12f + wave * 0.3f, paint)
                paint.color = Color.parseColor("#EF4444")
                canvas.drawCircle(poleX + w * 0.036f, sy - h * 0.155f + wave * 0.3f, h * 0.02f, paint)
                // Lawn
                paint.color = Color.parseColor("#22C55E")
                canvas.drawRect(0f, h * 0.70f, w, h, paint)
                drawAmbientLife(canvas, w, h, t, false)
            }
            BackgroundTheme.SHOP -> {
                paint.shader = LinearGradient(0f, 0f, 0f, h * 0.72f, Color.parseColor("#FDE68A"), Color.parseColor("#FEF3C7"), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h * 0.72f, paint)
                paint.shader = null
                // Back shop shelves
                paint.color = Color.parseColor("#92400E")
                canvas.drawRect(w * 0.12f, h * 0.28f, w * 0.88f, h * 0.72f, paint)
                paint.color = Color.parseColor("#B45309")
                for (row in 0..2) {
                    val ry = h * (0.37f + row * 0.1f)
                    canvas.drawRect(w * 0.16f, ry, w * 0.84f, ry + h * 0.018f, paint)
                    // Colorful jars/boxes
                    for (col in 0..6) {
                        val c = when ((row + col) % 4) {
                            0 -> "#EF4444"
                            1 -> "#38BDF8"
                            2 -> "#22C55E"
                            else -> "#FACC15"
                        }
                        paint.color = Color.parseColor(c)
                        canvas.drawRoundRect(
                            w * (0.19f + col * 0.095f),
                            ry - h * 0.055f,
                            w * (0.24f + col * 0.095f),
                            ry,
                            6f, 6f, paint
                        )
                    }
                    paint.color = Color.parseColor("#B45309")
                }
                // Striped awning
                val stripes = 10
                val sw = w / stripes
                for (i in 0 until stripes) {
                    paint.color = if (i % 2 == 0) Color.parseColor("#EF4444") else Color.parseColor("#FFFBEB")
                    canvas.drawRect(i * sw, 0f, (i + 1) * sw + 1f, h * 0.16f, paint)
                    canvas.drawCircle(i * sw + sw / 2f, h * 0.16f, sw / 2f, paint)
                }
                // Counter & floor
                paint.color = Color.parseColor("#78350F")
                canvas.drawRect(0f, h * 0.72f, w, h, paint)
                paint.color = Color.parseColor("#D97706")
                canvas.drawRect(0f, h * 0.69f, w, h * 0.74f, paint)
            }
            BackgroundTheme.CITY_NIGHT -> {
                paint.shader = LinearGradient(0f, 0f, 0f, h * 0.75f, Color.parseColor("#020617"), Color.parseColor("#1E1B4B"), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h * 0.75f, paint)
                paint.shader = null
                // Twinkling stars
                for (i in 0..22) {
                    val sx = ((i * 73) % 97) / 100f * w
                    val sy = ((i * 41) % 38) / 100f * h
                    val twinkle = (0.45f + 0.55f * sin(t * 2.5f + i)).coerceIn(0f, 1f)
                    paint.color = Color.argb((twinkle * 255).toInt(), 254, 249, 195)
                    canvas.drawCircle(sx, sy, (if (i % 3 == 0) 3.5f else 2f) * (h / 480f), paint)
                }
                // Glowing moon
                paint.color = Color.parseColor("#33FEF9C3")
                canvas.drawCircle(w * 0.82f, h * 0.17f, h * 0.12f, paint)
                paint.color = Color.parseColor("#FEF9C3")
                canvas.drawCircle(w * 0.82f, h * 0.17f, h * 0.068f, paint)
                // Skyline buildings with lit windows
                val buildings = listOf(0.05f to 0.44f, 0.2f to 0.30f, 0.38f to 0.38f, 0.55f to 0.26f, 0.72f to 0.40f, 0.86f to 0.34f)
                buildings.forEachIndexed { idx, (xf, topf) ->
                    val bw = w * 0.14f
                    val bx = w * xf
                    val by = h * topf
                    paint.color = if (idx % 2 == 0) Color.parseColor("#1E293B") else Color.parseColor("#0F172A")
                    canvas.drawRect(bx, by, bx + bw, h * 0.75f, paint)
                    // Windows
                    val cols = 3
                    val rows = ((h * 0.72f - by) / (h * 0.06f)).toInt().coerceAtLeast(1)
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val lit = ((r * 7 + c * 3 + idx) % 3) != 0
                            if (lit) {
                                paint.color = if ((r + c + idx) % 2 == 0) Color.parseColor("#FDE047") else Color.parseColor("#38BDF8")
                                canvas.drawRect(
                                    bx + bw * (0.16f + c * 0.27f),
                                    by + h * (0.025f + r * 0.058f),
                                    bx + bw * (0.31f + c * 0.27f),
                                    by + h * (0.055f + r * 0.058f),
                                    paint,
                                )
                            }
                        }
                    }
                }
                // Road
                paint.color = Color.parseColor("#334155")
                canvas.drawRect(0f, h * 0.74f, w, h, paint)
                paint.color = Color.parseColor("#FACC15")
                for (i in 0..7) {
                    canvas.drawRect(w * (i * 0.14f), h * 0.85f, w * (i * 0.14f + 0.07f), h * 0.865f, paint)
                }
            }
            BackgroundTheme.ROOM -> {
                paint.shader = LinearGradient(0f, 0f, 0f, h * 0.74f, Color.parseColor("#FEF3C7"), Color.parseColor("#FDE68A"), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h * 0.74f, paint)
                paint.shader = null
                // Window
                val wx = w * 0.39f
                val wy = h * 0.21f
                val ww = w * 0.22f
                val wh = h * 0.27f
                paint.color = Color.parseColor("#7DD3FC")
                canvas.drawRect(wx, wy, wx + ww, wy + wh, paint)
                strokePaint.color = Color.parseColor("#78350F")
                strokePaint.strokeWidth = h * 0.015f
                canvas.drawRect(wx, wy, wx + ww, wy + wh, strokePaint)
                canvas.drawLine(wx + ww / 2f, wy, wx + ww / 2f, wy + wh, strokePaint)
                canvas.drawLine(wx, wy + wh / 2f, wx + ww, wy + wh / 2f, strokePaint)
                // Picture frame
                paint.color = Color.parseColor("#92400E")
                canvas.drawRect(w * 0.12f, h * 0.25f, w * 0.25f, h * 0.42f, paint)
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawRect(w * 0.135f, h * 0.27f, w * 0.235f, h * 0.40f, paint)
                // Warm wood floor
                paint.color = Color.parseColor("#B45309")
                canvas.drawRect(0f, h * 0.73f, w, h, paint)
                paint.color = Color.parseColor("#92400E")
                canvas.drawRect(0f, h * 0.73f, w, h * 0.755f, paint)
            }
        }
    }

    private fun drawClouds(canvas: Canvas, w: Float, h: Float, t: Float, count: Int) {
        paint.color = Color.argb(220, 255, 255, 255)
        for (i in 0 until count) {
            val speed = 10f + i * 4f
            val cx = ((t * speed + i * w / count) % (w + 160f)) - 80f
            val cy = h * (0.14f + i * 0.08f)
            val r = h * (0.05f + (i % 2) * 0.012f)
            canvas.drawCircle(cx, cy, r, paint)
            canvas.drawCircle(cx - r * 0.9f, cy + r * 0.2f, r * 0.72f, paint)
            canvas.drawCircle(cx + r * 0.95f, cy + r * 0.22f, r * 0.7f, paint)
        }
    }

    private fun drawAmbientLife(canvas: Canvas, w: Float, h: Float, t: Float, darkSky: Boolean) {
        if (darkSky) return
        strokePaint.color = Color.parseColor("#881E293B")
        strokePaint.strokeWidth = (h / 200f).coerceAtLeast(2f)
        for (i in 0..2) {
            val bx = ((t * 42f + i * w * 0.31f) % (w + 100f)) - 50f
            val by = h * (0.13f + i * 0.055f) + sin(t * 4f + i) * h * 0.012f
            val span = h * 0.025f
            val flap = sin(t * 7f + i * 1.4f) * span * 0.4f
            path.reset()
            path.moveTo(bx - span, by - flap)
            path.quadTo(bx - span * 0.4f, by - span * 0.6f, bx, by)
            path.quadTo(bx + span * 0.4f, by - span * 0.6f, bx + span, by - flap)
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun drawCharacter(
        canvas: Canvas,
        char: SceneCharacter,
        cx: Float,
        cy: Float,
        scale: Float,
        flipX: Boolean,
        t: Float,
        isTalking: Boolean,
        talkLevel: Float,
        highlightName: Boolean,
        drawBadge: Boolean = true,
    ) {
        val type = safeCharType(char.type)
        val mood = safeMood(char.mood)
        val action = safeAction(char.action)

        val shirtColor = char.shirtColorHex.toInt()
        val skinColor = char.skinColorHex.toInt()
        val hairColor = char.hairColorHex.toInt()

        val walkSpeed = when (action) {
            BodyAction.RUN -> 10f
            BodyAction.WALK -> 5.5f
            else -> 0f
        }
        val sitOffset = if (action == BodyAction.SIT) 18f else 0f
        val talkBounce = if (isTalking) sin(t * 7.5f) * 5.5f else sin(t * 2.2f) * 1.8f
        val walkBounce = if (walkSpeed > 0f) kotlin.math.abs(sin(t * walkSpeed)) * -9f else 0f
        val yOffset = (talkBounce + walkBounce + sitOffset) * scale

        canvas.save()
        canvas.translate(cx, cy)
        // Soft ground shadow
        paint.color = Color.argb(65, 15, 23, 42)
        rectF.set(-48f * scale, 108f * scale, 48f * scale, 126f * scale)
        canvas.drawOval(rectF, paint)

        canvas.translate(0f, yOffset)
        if (flipX) canvas.scale(-scale, scale) else canvas.scale(scale, scale)

        // Legs
        val legSwing = if (walkSpeed > 0f) sin(t * walkSpeed) * 20f else 0f
        strokePaint.color = if (type == CharacterType.ROBOT) Color.parseColor("#475569") else Color.parseColor("#1E293B")
        strokePaint.strokeWidth = 15f
        if (action == BodyAction.SIT) {
            canvas.drawLine(-16f, 80f, -20f, 102f, strokePaint)
            canvas.drawLine(16f, 80f, 20f, 102f, strokePaint)
        } else {
            canvas.drawLine(-16f, 78f, -18f - legSwing, 114f, strokePaint)
            canvas.drawLine(16f, 78f, 18f + legSwing, 114f, strokePaint)
        }

        // Back arm
        strokePaint.color = skinColor
        strokePaint.strokeWidth = 13f
        val backArmAngle = if (walkSpeed > 0f) -sin(t * walkSpeed) * 0.4f else 0.1f
        canvas.save()
        canvas.translate(-34f, 16f)
        canvas.rotate(Math.toDegrees(backArmAngle.toDouble()).toFloat())
        canvas.drawLine(0f, 0f, -22f, 34f, strokePaint)
        canvas.restore()

        // Torso
        paint.color = shirtColor
        val torsoRadius = if (type == CharacterType.ROBOT) 10f else 22f
        canvas.drawRoundRect(-38f, -2f, 38f, 86f, torsoRadius, torsoRadius, paint)

        // Outfit details
        when (type) {
            CharacterType.BUSINESSMAN -> {
                // Collar & red tie
                paint.color = Color.WHITE
                path.reset()
                path.moveTo(-14f, -2f); path.lineTo(0f, 22f); path.lineTo(14f, -2f); path.close()
                canvas.drawPath(path, paint)
                paint.color = Color.parseColor("#EF4444")
                path.reset()
                path.moveTo(-5f, 12f); path.lineTo(5f, 12f); path.lineTo(8f, 52f); path.lineTo(0f, 62f); path.lineTo(-8f, 52f); path.close()
                canvas.drawPath(path, paint)
            }
            CharacterType.SHOPKEEPER -> {
                // Cream apron
                paint.color = Color.parseColor("#FEF3C7")
                canvas.drawRoundRect(-28f, 22f, 28f, 82f, 8f, 8f, paint)
            }
            CharacterType.ROBOT -> {
                // Glowing chest core
                paint.color = Color.parseColor("#0F172A")
                canvas.drawRoundRect(-20f, 18f, 20f, 54f, 6f, 6f, paint)
                paint.color = if (isTalking) Color.parseColor("#22C55E") else Color.parseColor("#38BDF8")
                canvas.drawCircle(0f, 36f, if (isTalking) 10f + sin(t * 14f) * 2f else 9f, paint)
            }
            CharacterType.STUDENT -> {
                // Backpack straps
                paint.color = Color.parseColor("#FACC15")
                canvas.drawRect(-26f, 0f, -18f, 68f, paint)
                canvas.drawRect(18f, 0f, 26f, 68f, paint)
            }
            else -> Unit
        }

        // Front gesture arm
        val armAngleDeg = when {
            isTalking -> (sin(t * 10f) * 26f) - 18f
            mood == CharacterMood.EXCITED -> -62f + sin(t * 11f) * 14f
            walkSpeed > 0f -> (sin(t * walkSpeed) * 24f)
            else -> 16f
        }
        canvas.save()
        canvas.translate(34f, 16f)
        canvas.rotate(armAngleDeg)
        strokePaint.color = skinColor
        strokePaint.strokeWidth = 13f
        canvas.drawLine(0f, 0f, 34f, -18f, strokePaint)
        canvas.restore()

        // Head
        paint.color = skinColor
        if (type == CharacterType.ROBOT) {
            canvas.drawRoundRect(-42f, -86f, 42f, -8f, 12f, 12f, paint)
            strokePaint.color = Color.parseColor("#38BDF8")
            strokePaint.strokeWidth = 4f
            canvas.drawLine(0f, -86f, 0f, -110f, strokePaint)
            paint.color = if (isTalking) Color.parseColor("#22C55E") else Color.parseColor("#EF4444")
            canvas.drawCircle(0f, -112f, 7f, paint)
            paint.color = Color.parseColor("#0F172A")
            canvas.drawRoundRect(-30f, -68f, 30f, -22f, 8f, 8f, paint)
        } else {
            canvas.drawCircle(0f, -44f, 44f, paint)
        }

        // Hair / hats / accessories
        when (type) {
            CharacterType.BOY, CharacterType.FATHER, CharacterType.BUSINESSMAN, CharacterType.STUDENT -> {
                paint.color = hairColor
                rectF.set(-45f, -90f, 45f, -10f)
                canvas.drawArc(rectF, 180f, 180f, true, paint)
            }
            CharacterType.GIRL, CharacterType.MOTHER -> {
                paint.color = hairColor
                rectF.set(-46f, -91f, 46f, -8f)
                canvas.drawArc(rectF, 180f, 180f, true, paint)
                canvas.drawCircle(-44f, -44f, 14f, paint)
                canvas.drawCircle(44f, -44f, 14f, paint)
            }
            CharacterType.ELDER, CharacterType.TEACHER -> {
                paint.color = if (type == CharacterType.ELDER) Color.parseColor("#F8FAFC") else hairColor
                rectF.set(-44f, -91f, 44f, -14f)
                canvas.drawArc(rectF, 180f, 180f, true, paint)
            }
            CharacterType.SHOPKEEPER -> {
                paint.color = Color.parseColor("#1E293B")
                rectF.set(-44f, -89f, 44f, -20f)
                canvas.drawArc(rectF, 180f, 180f, true, paint)
                // Mustache
                strokePaint.color = Color.parseColor("#1E293B")
                strokePaint.strokeWidth = 4.5f
                canvas.drawLine(-16f, -31f, -2f, -33f, strokePaint)
                canvas.drawLine(16f, -31f, 2f, -33f, strokePaint)
            }
            CharacterType.FUNNY -> {
                // Colorful party hat
                path.reset()
                path.moveTo(-26f, -78f); path.lineTo(0f, -124f); path.lineTo(26f, -78f); path.close()
                paint.color = Color.parseColor("#FACC15")
                canvas.drawPath(path, paint)
                paint.color = Color.parseColor("#EF4444")
                canvas.drawCircle(0f, -126f, 7f, paint)
            }
            CharacterType.CUSTOMER -> {
                paint.color = hairColor
                rectF.set(-45f, -91f, 45f, -14f)
                canvas.drawArc(rectF, 175f, 190f, true, paint)
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawRoundRect(-42f, -66f, 42f, -58f, 4f, 4f, paint)
            }
            CharacterType.ROBOT -> Unit
        }

        // Cute rosy cheeks
        if (type != CharacterType.ROBOT) {
            paint.color = Color.parseColor("#44FB7185")
            canvas.drawCircle(-23f, -32f, 7f, paint)
            canvas.drawCircle(23f, -32f, 7f, paint)
        }

        // Eyes (with natural blinking)
        val isBlinking = (t % 3.6f) > 3.47f
        paint.color = if (type == CharacterType.ROBOT) Color.parseColor("#38BDF8") else Color.parseColor("#0F172A")
        if (isBlinking) {
            strokePaint.color = paint.color
            strokePaint.strokeWidth = 3.5f
            canvas.drawLine(-20f, -46f, -8f, -46f, strokePaint)
            canvas.drawLine(8f, -46f, 20f, -46f, strokePaint)
        } else {
            val eyeR = when (mood) {
                CharacterMood.SURPRISED -> 7.5f
                CharacterMood.EXCITED -> 6.5f
                else -> 5.5f
            }
            canvas.drawCircle(-14f, -46f, eyeR, paint)
            canvas.drawCircle(14f, -46f, eyeR, paint)
            // Eye glint
            paint.color = Color.WHITE
            canvas.drawCircle(-12f, -48f, eyeR * 0.34f, paint)
            canvas.drawCircle(16f, -48f, eyeR * 0.34f, paint)
        }

        // Glasses for Elder / Teacher
        if (type == CharacterType.ELDER || type == CharacterType.TEACHER) {
            strokePaint.color = Color.parseColor("#0F172A")
            strokePaint.strokeWidth = 2.6f
            canvas.drawRoundRect(-27f, -56f, -5f, -37f, 4f, 4f, strokePaint)
            canvas.drawRoundRect(5f, -56f, 27f, -37f, 4f, 4f, strokePaint)
            canvas.drawLine(-5f, -47f, 5f, -47f, strokePaint)
        }

        // Eyebrows for mood
        if (mood == CharacterMood.ANGRY) {
            strokePaint.color = Color.parseColor("#7F1D1D")
            strokePaint.strokeWidth = 3.5f
            canvas.drawLine(-23f, -59f, -6f, -53f, strokePaint)
            canvas.drawLine(23f, -59f, 6f, -53f, strokePaint)
        } else if (mood == CharacterMood.SURPRISED || mood == CharacterMood.EXCITED) {
            strokePaint.color = Color.parseColor("#334155")
            strokePaint.strokeWidth = 2.6f
            canvas.drawLine(-21f, -62f, -7f, -60f, strokePaint)
            canvas.drawLine(21f, -62f, 7f, -60f, strokePaint)
        }

        // Lip-sync mouth!
        val mouthOpen = if (isTalking) {
            val baseOsc = ((sin(t * 18f) + 1f) * 0.5f)
            (baseOsc * 0.6f + talkLevel * 0.6f).coerceIn(0f, 1f)
        } else 0f

        when {
            mouthOpen > 0.32f -> {
                paint.color = Color.parseColor("#991B1B")
                val rx = 8f + mouthOpen * 4f
                val ry = 4f + mouthOpen * 8f
                rectF.set(-rx, -28f, rx, -28f + ry * 2f)
                canvas.drawOval(rectF, paint)
                // Little tongue hint
                paint.color = Color.parseColor("#FB7185")
                rectF.set(-rx * 0.6f, -20f, rx * 0.6f, -28f + ry * 1.9f)
                canvas.drawOval(rectF, paint)
            }
            mood == CharacterMood.SURPRISED -> {
                paint.color = Color.parseColor("#991B1B")
                canvas.drawCircle(0f, -22f, 6.5f, paint)
            }
            mood == CharacterMood.ANGRY || mood == CharacterMood.SAD -> {
                strokePaint.color = Color.parseColor("#991B1B")
                strokePaint.strokeWidth = 3.2f
                rectF.set(-13f, -22f, 13f, -6f)
                canvas.drawArc(rectF, 200f, 140f, false, strokePaint)
            }
            else -> {
                strokePaint.color = Color.parseColor("#991B1B")
                strokePaint.strokeWidth = 3.2f
                rectF.set(-14f, -34f, 14f, -15f)
                canvas.drawArc(rectF, 15f, 150f, false, strokePaint)
            }
        }

        canvas.restore()

        // Name badge (always unflipped & sharp)
        if (drawBadge) {
            val badgeY = cy + (120f + sitOffset * 0.4f) * scale
            val fontSize = (13.5f * scale).coerceIn(14f, 34f)
            textPaint.textSize = fontSize
            textPaint.typeface = bengaliTypeface
            val measured = textPaint.measureText(char.name)
            val bw = (measured + fontSize * 1.6f).coerceAtLeast(80f * scale)
            val bh = fontSize * 1.75f
            paint.color = if (highlightName) Color.parseColor("#16A34A") else Color.parseColor("#DD0F172A")
            rectF.set(cx - bw / 2f, badgeY - bh / 2f, cx + bw / 2f, badgeY + bh / 2f)
            canvas.drawRoundRect(rectF, bh / 2f, bh / 2f, paint)
            if (highlightName) {
                strokePaint.color = Color.parseColor("#86EFAC")
                strokePaint.strokeWidth = 2f
                canvas.drawRoundRect(rectF, bh / 2f, bh / 2f, strokePaint)
            }
            textPaint.color = Color.WHITE
            textPaint.textAlign = Paint.Align.CENTER
            val baseline = badgeY - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(char.name, cx, baseline, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }
    }

    private fun drawSpeechBubble(
        canvas: Canvas,
        w: Float,
        h: Float,
        text: String,
        speakerSide: Int,
        isDuet: Boolean,
        isPortrait: Boolean,
    ) {
        val bw = if (isPortrait) w * 0.80f else w * 0.46f
        val bx = when {
            isPortrait -> (w - bw) / 2f
            isDuet && speakerSide == 1 -> w * 0.08f
            isDuet && speakerSide == 2 -> w * 0.46f
            else -> (w - bw) / 2f
        }
        val by = if (isPortrait) h * 0.14f else h * 0.07f
        val pad = min(w, h) * 0.028f

        textPaint.color = Color.parseColor("#0F172A")
        textPaint.textSize = (min(w, h) * 0.036f).coerceIn(14f, 44f)
        val innerW = (bw - pad * 2f).toInt().coerceAtLeast(60)
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, innerW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(3)
            .setLineSpacing(2f, 1.08f)
            .build()

        val bh = (layout.height + pad * 1.55f).coerceAtLeast(h * 0.10f)
        // Shadow
        paint.color = Color.argb(60, 0, 0, 0)
        rectF.set(bx + 3f, by + 5f, bx + bw + 3f, by + bh + 5f)
        canvas.drawRoundRect(rectF, 22f, 22f, paint)
        // Bubble fill
        paint.color = Color.argb(242, 255, 255, 255)
        rectF.set(bx, by, bx + bw, by + bh)
        canvas.drawRoundRect(rectF, 22f, 22f, paint)
        // Cyan/slate crisp border
        strokePaint.color = Color.parseColor("#38BDF8")
        strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(rectF, 22f, 22f, strokePaint)

        // Tail pointing down toward speaker
        val tailX = when {
            isDuet && speakerSide == 1 -> bx + bw * (if (isPortrait) 0.30f else 0.36f)
            isDuet && speakerSide == 2 -> bx + bw * (if (isPortrait) 0.70f else 0.64f)
            else -> bx + bw * 0.5f
        }
        path.reset()
        path.moveTo(tailX - 14f, by + bh - 2f)
        path.lineTo(tailX, by + bh + 16f)
        path.lineTo(tailX + 14f, by + bh - 2f)
        path.close()
        paint.color = Color.argb(242, 255, 255, 255)
        canvas.drawPath(path, paint)

        canvas.save()
        canvas.translate(bx + pad, by + (bh - layout.height) / 2f)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawSubtitleBar(canvas: Canvas, w: Float, h: Float, dialogue: String, speaker: String) {
        val barH = (h * 0.12f).coerceIn(48f, 150f)
        val barTop = h - barH - (h * 0.025f)
        val sidePad = w * 0.05f
        paint.color = Color.argb(208, 11, 17, 32)
        rectF.set(sidePad, barTop, w - sidePad, barTop + barH)
        canvas.drawRoundRect(rectF, 16f, 16f, paint)
        strokePaint.color = Color.argb(120, 56, 189, 248)
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(rectF, 16f, 16f, strokePaint)

        val fullLine = "$speaker: $dialogue"
        textPaint.color = Color.parseColor("#F8FAFC")
        textPaint.textSize = (min(w, h) * 0.032f).coerceIn(13f, 38f)
        val innerW = (w - sidePad * 2f - 32f).toInt().coerceAtLeast(60)
        val layout = StaticLayout.Builder
            .obtain(fullLine, 0, fullLine.length, textPaint, innerW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(sidePad + 16f, barTop + (barH - layout.height) / 2f)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawCtaOverlay(canvas: Canvas, w: Float, h: Float, headline: String, ctaBtn: String, t: Float) {
        val badgeW = w * 0.56f
        val bx = (w - badgeW) / 2f
        val by = h * 0.25f
        val bh = (if (ctaBtn.isNotBlank()) h * 0.14f else h * 0.08f)
        paint.color = Color.argb(232, 15, 23, 42)
        rectF.set(bx, by, bx + badgeW, by + bh)
        canvas.drawRoundRect(rectF, 18f, 18f, paint)
        strokePaint.color = Color.parseColor("#FACC15")
        strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(rectF, 18f, 18f, strokePaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = Color.parseColor("#FACC15")
        textPaint.textSize = (min(w, h) * 0.038f).coerceIn(14f, 44f)
        if (headline.isNotBlank()) {
            val hy = if (ctaBtn.isNotBlank()) by + bh * 0.36f else by + bh * 0.58f
            canvas.drawText(headline, w / 2f, hy, textPaint)
        }
        if (ctaBtn.isNotBlank()) {
            val pulse = 1f + sin(t * 6f) * 0.03f
            val pw = badgeW * 0.58f * pulse
            val ph = bh * 0.40f * pulse
            val pLeft = (w - pw) / 2f
            val pTop = by + bh * 0.50f
            paint.color = Color.parseColor("#22C55E")
            rectF.set(pLeft, pTop, pLeft + pw, pTop + ph)
            canvas.drawRoundRect(rectF, ph / 2f, ph / 2f, paint)
            textPaint.color = Color.parseColor("#052E16")
            textPaint.textSize = (min(w, h) * 0.030f).coerceIn(12f, 36f)
            val ty = pTop + ph / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(ctaBtn, w / 2f, ty, textPaint)
        }
        textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawWatermarkBadge(canvas: Canvas, w: Float, h: Float, overlayText: String) {
        textPaint.textSize = (min(w, h) * 0.025f).coerceIn(11f, 28f)
        val tw = textPaint.measureText(overlayText)
        val padX = 16f
        val padY = 8f
        val left = w * 0.03f
        val top = h * 0.03f
        paint.color = Color.argb(175, 11, 17, 32)
        rectF.set(left, top, left + tw + padX * 2f, top + textPaint.textSize + padY * 2f)
        canvas.drawRoundRect(rectF, 999f, 999f, paint)
        strokePaint.color = Color.argb(180, 56, 189, 248)
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(rectF, 999f, 999f, strokePaint)
        textPaint.color = Color.parseColor("#38BDF8")
        canvas.drawText(overlayText, left + padX, top + padY + textPaint.textSize * 0.84f, textPaint)
    }
}
