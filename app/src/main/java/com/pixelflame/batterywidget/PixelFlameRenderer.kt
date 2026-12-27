package com.pixelflame.batterywidget

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.BatteryManager
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class FlameBatteryState(
    val percent: Int,
    val isCharging: Boolean,
    val watts: Double
) {
    val statusWord: String
        get() = when {
            isCharging && watts >= 1.0 -> "⚡${watts.roundToInt()}W"
            isCharging -> "CHARGING"
            percent >= 85 -> "FULL"
            percent >= 50 -> "STEADY"
            percent >= 20 -> "LOW"
            else -> "CRITICAL"
        }

    val headerLabel: String
        get() = "%02d%% · %s".format(percent.coerceIn(0, 100), statusWord)
}

object PixelFlameRenderer {
    private val BG_COLOR = Color.parseColor("#121214")
    private val SCREW_COLOR = Color.parseColor("#34343A")
    private val SCREW_SLOT = Color.parseColor("#161619")
    private val LABEL_COLOR = Color.parseColor("#D4D4D8")

    private val FIRE_PALETTE = intArrayOf(
        Color.parseColor("#3A0608"),
        Color.parseColor("#6E0C10"),
        Color.parseColor("#A81219"),
        Color.parseColor("#D71921"),
        Color.parseColor("#F43632"),
        Color.parseColor("#FF6659"),
        Color.parseColor("#FF9E8A")
    )

    fun readBatteryState(context: Context): FlameBatteryState {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 75) ?: 75
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (scale > 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else 75
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val currentUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        val watts = if (isCharging && currentUa != Int.MIN_VALUE && voltageMv > 0) {
            (abs(currentUa.toDouble()) * voltageMv.toDouble()) / 1_000_000_000.0
        } else 0.0
        return FlameBatteryState(percent, isCharging, watts)
    }

    fun renderFrame(
        state: FlameBatteryState,
        frameIndex: Int,
        totalFrames: Int = 6,
        sizePx: Int = 192,
        config: Bitmap.Config = Bitmap.Config.RGB_565
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, config)
        val canvas = Canvas(bmp)
        drawFrame(canvas, sizePx.toFloat(), state, frameIndex, totalFrames)
        return bmp
    }

    fun drawFrame(
        canvas: Canvas,
        s: Float,
        state: FlameBatteryState,
        frameIndex: Int,
        totalFrames: Int = 6
    ) {
        canvas.drawColor(BG_COLOR)

        val inset = s * 0.068f
        val screwR = s * 0.022f
        val screwPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SCREW_COLOR }
        val slotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SCREW_SLOT
            strokeWidth = (s * 0.008f).coerceAtLeast(1.5f)
        }
        listOf(
            inset to inset,
            (s - inset) to inset,
            inset to (s - inset),
            (s - inset) to (s - inset)
        ).forEachIndexed { idx, (cx, cy) ->
            canvas.drawCircle(cx, cy, screwR, screwPaint)
            val ang = if (idx % 2 == 0) 0.78f else -0.78f
            canvas.drawLine(
                cx - cos(ang) * screwR * 0.65f, cy - sin(ang) * screwR * 0.65f,
                cx + cos(ang) * screwR * 0.65f, cy + sin(ang) * screwR * 0.65f,
                slotPaint
            )
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (state.percent <= 15 && !state.isCharging) Color.parseColor("#D71921") else LABEL_COLOR
            textSize = s * 0.072f
            letterSpacing = 0.08f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
        }
        canvas.drawText(state.headerLabel, s * 0.135f, s * 0.155f, labelPaint)

        val gridCols = 22
        val gridRows = 22
        val areaLeft = s * 0.12f
        val areaTop = s * 0.20f
        val areaSize = s * 0.76f
        val cell = areaSize / gridCols.toFloat()
        val gap = (cell * 0.14f).coerceAtLeast(1f)

        val rawPct = state.percent.coerceIn(1, 100) / 100f
        val level = if (state.isCharging) (rawPct * 0.75f + 0.25f).coerceIn(0.35f, 1f) else rawPct

        val maxFlameHeight = (3.0f + level * 14.5f)
        val baseHalfWidth = (1.6f + level * 4.8f)
        val phase = (frameIndex.toFloat() / totalFrames.toFloat()) * (Math.PI * 2.0)

        val pixelPaint = Paint().apply { isAntiAlias = false }
        val centerX = (gridCols - 1) / 2f
        val baseRow = gridRows - 2

        for (row in 0 until gridRows) {
            val hFromBase = (baseRow - row).toFloat()
            if (hFromBase < -1f || hFromBase > maxFlameHeight + 3.5f) continue

            for (col in 0 until gridCols) {
                val nx = (col - centerX)
                val hNorm = (hFromBase / max(1f, maxFlameHeight)).coerceIn(0f, 1.4f)
                val sway = (sin(phase + hFromBase * 0.55 + col * 0.15) * 0.85 * hNorm).toFloat()
                val tipJitter = (cos(phase * 2.0 + col * 0.9) * 0.9 * level).toFloat()

                val effectiveHeight = max(2.2f, maxFlameHeight + tipJitter)
                val relH = hFromBase / effectiveHeight
                if (relH < -0.15f) continue

                val widthAtRow = if (relH < 0f) {
                    baseHalfWidth * 0.65f
                } else {
                    val bulge = if (relH < 0.28f) 1.0f + relH * 0.45f else (1.12f - (relH - 0.28f) * 1.45f)
                    max(0f, baseHalfWidth * bulge)
                }

                val dist = abs(nx - sway)
                val noise = (sin(col * 1.7 + row * 1.3 + phase) * 0.22 +
                    cos(col * 2.9 - row * 0.8 - phase) * 0.18).toFloat()

                var heat = 0f
                if (widthAtRow > 0.15f && relH <= 1.0f) {
                    val radial = 1f - (dist / (widthAtRow + 0.35f))
                    val vertical = 1f - (relH * 0.78f)
                    heat = (radial * 0.85f + vertical * 0.35f + noise) * (0.55f + level * 0.45f)
                    val coreDist = sqrt(
                        nx * nx * 0.75f +
                            (hFromBase - maxFlameHeight * 0.22f) * (hFromBase - maxFlameHeight * 0.22f) * 0.45f
                    )
                    val coreBoost = max(0f, 1f - coreDist / (1.2f + level * 2.6f)) * 0.55f
                    heat += coreBoost
                }

                var isEmber = false
                if (heat < 0.22f && hFromBase > maxFlameHeight * 0.55f && hFromBase < maxFlameHeight + 4.0f) {
                    val emberDensity = (level * 5).roundToInt().coerceAtLeast(1)
                    for (e in 0 until emberDensity) {
                        val eCol = (centerX + sin(e * 2.3 + 0.7) * (baseHalfWidth * 0.95f)).roundToInt()
                        val eRowFloat = baseRow - (maxFlameHeight * 0.65f) - ((frameIndex + e * 2) % totalFrames) * 0.85f
                        if (col == eCol && row == eRowFloat.roundToInt()) {
                            isEmber = true
                            heat = 0.58f - (e % 2) * 0.22f
                            break
                        }
                    }
                }

                if (heat > 0.20f || isEmber) {
                    val palIdx = ((heat - 0.18f) / 0.95f * FIRE_PALETTE.lastIndex).roundToInt()
                        .coerceIn(0, FIRE_PALETTE.lastIndex)
                    pixelPaint.color = FIRE_PALETTE[palIdx]
                    val px = areaLeft + col * cell
                    val py = areaTop + row * cell
                    canvas.drawRect(
                        px + gap * 0.5f,
                        py + gap * 0.5f,
                        px + cell - gap * 0.5f,
                        py + cell - gap * 0.5f,
                        pixelPaint
                    )
                }
            }
        }
    }
}
