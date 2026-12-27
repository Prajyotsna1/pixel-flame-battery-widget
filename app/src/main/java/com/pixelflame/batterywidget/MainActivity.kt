package com.pixelflame.batterywidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NothingBlack = Color(0xFF000000)
private val NothingCard = Color(0xFF121214)
private val NothingBorder = Color(0xFF26262A)
private val NothingWhite = Color(0xFFF5F5F5)
private val NothingGray = Color(0xFF8E8E93)
private val NothingDim = Color(0xFF48484D)
private val NothingRed = Color(0xFFD71921)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PixelFlameApp() }
    }
}

@Composable
private fun PixelFlameApp() {
    val context = LocalContext.current
    val realBattery = remember { PixelFlameRenderer.readBatteryState(context) }
    var previewPercent by remember { mutableFloatStateOf(realBattery.percent.toFloat()) }

    LaunchedEffect(Unit) {
        PixelFlameBatteryWidgetReceiver.updateAllWidgets(context)
    }

    val infinite = rememberInfiniteTransition(label = "flame-loop")
    val flameTick by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(840, easing = LinearEasing)),
        label = "flame-frame"
    )

    val displayState = FlameBatteryState(
        percent = previewPercent.toInt().coerceIn(1, 100),
        isCharging = realBattery.isCharging && previewPercent.toInt() == realBattery.percent,
        watts = realBattery.watts
    )

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = NothingRed,
            background = NothingBlack,
            surface = NothingCard
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NothingBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NothingRed))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "PIXEL FLAME  /  BATTERY WIDGET",
                        color = NothingGray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Live pixel fire.",
                    color = NothingWhite,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Flame intensity and pixel count scale automatically as your battery drains.",
                    color = NothingGray,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.dp, NothingBorder, RoundedCornerShape(28.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawIntoCanvas { canvas ->
                            PixelFlameRenderer.drawFrame(
                                canvas = canvas.nativeCanvas,
                                s = size.minDimension,
                                state = displayState,
                                frameIndex = flameTick.toInt() % 6,
                                totalFrames = 6
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PREVIEW LEVEL: ${displayState.percent}%",
                        color = NothingGray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "LIVE: ${realBattery.percent}%",
                        color = NothingRed,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Slider(
                    value = previewPercent,
                    onValueChange = { previewPercent = it },
                    valueRange = 5f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = NothingRed,
                        activeTrackColor = NothingRed,
                        inactiveTrackColor = NothingBorder
                    )
                )
            }

            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NothingWhite)
                        .clickable {
                            val manager = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, PixelFlameBatteryWidgetReceiver::class.java)
                            if (manager.isRequestPinAppWidgetSupported) {
                                manager.requestPinAppWidget(provider, null, null)
                            } else {
                                Toast.makeText(
                                    context,
                                    "Long-press home screen → Widgets → Pixel Flame",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                        .padding(vertical = 15.dp, horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NothingRed))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "ADD PIXEL FLAME WIDGET",
                        color = NothingBlack,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "DESIGNED FOR NOTHING OS  ·  ZERO PERMISSIONS  ·  v1.0.0",
                    color = NothingDim,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.2.sp
                )
            }
        }
    }
}
