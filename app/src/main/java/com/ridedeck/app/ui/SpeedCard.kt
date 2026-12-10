package com.ridedeck.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import com.ridedeck.app.data.HelmetBatteryState
import com.ridedeck.app.util.HelmetTapAction
import kotlin.math.abs
import kotlin.math.roundToInt

import com.ridedeck.app.util.Units
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import android.os.SystemClock
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import com.ridedeck.app.data.GaugeScale
import com.ridedeck.app.data.SpeedSmoother
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import java.util.Locale
import com.ridedeck.app.data.SpeedLimitMath
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ridedeck.app.GpsUi
import com.ridedeck.app.R

@Composable
fun SpeedCard(
    gps: GpsUi,
    limit: Int?,
    modifier: Modifier = Modifier,
    /** Without location permission the card says so instead of waiting for a fix that cannot come. */
    locationGranted: Boolean = true,
    onGrantLocation: () -> Unit = {},
    onSos: (() -> Unit)? = null,
    /** Full-scale of the gauge, km/h; depends on the vehicle. */
    maxKmh: Float = 240f,
    /** The smoothed speed to draw this frame, km/h; the raw fix is only used for the limit colour. */
    speedProvider: () -> Double? = { gps.speedKmh.toDouble() },
    /** Hot or low battery: the dial updates at about 15 frames a second instead of every frame. */
    lowPower: Boolean = false,
    helmetBattery: HelmetBatteryState? = null,
    helmetTapAction: HelmetTapAction = HelmetTapAction.ONLY_WHEN_DISCONNECTED,
    onHelmetTap: () -> Unit = {},
    bikeName: String = "CB350",
    speedometerNeedle: Boolean = true,
    speedLimitHaloEnabled: Boolean = true,
    leanAngleDeg: Float? = null,
    maintenanceDueKm: Int? = null,
    onClick: () -> Unit = {},
) {
    // One short display transition follows each measured target; recovery starts at the new speed.
    val smoother = remember { SpeedSmoother() }
    var fraction by remember { mutableFloatStateOf(0f) }
    var digit by remember { mutableIntStateOf(0) }
    // No usable speed (no fix, or the fixes stopped): show "--" and a message, never a made-up 0.
    var unknown by remember { mutableStateOf(true) }
    var hadSpeed by remember { mutableStateOf(false) }
    val currentGps by rememberUpdatedState(gps)
    val currentProvider by rememberUpdatedState(speedProvider)
    LaunchedEffect(maxKmh, lowPower) {
        val minFrameNs = if (lowPower) 66_000_000L else 0L
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L && now - last < minFrameNs) return@withFrameNanos
                val dt = if (last == 0L) 0.0 else (now - last) / 1_000_000_000.0
                last = now
                val shown = if (currentGps.hasFix) currentProvider() else null
                val displayed = smoother.update(shown, dt)
                fraction = if (displayed == null) 0f else (displayed / maxKmh).toFloat().coerceIn(0f, 1f)
                digit = smoother.digit()
                if (shown != null) hadSpeed = true
                unknown = displayed == null
            }
        }
    }
    val palette = LocalDeckPalette.current
    val trackColor = palette.track
    val miles = Units.miles
    val labels = remember(maxKmh, miles) { GaugeScale.labels(maxKmh, miles) }
    val minorTicks = remember(maxKmh, miles) { GaugeScale.minorTicks(maxKmh, miles) }
    val textMeasurer = rememberTextMeasurer()
    val labelSize = cappedSp(12f)
    val tickColor = palette.muted
    val labelLayouts = remember(labels, labelSize, tickColor) {
        labels.map { textMeasurer.measure(it.text, TextStyle(fontSize = labelSize, color = tickColor, fontWeight = FontWeight.Medium)) }
    }
    var showDebug by remember { mutableStateOf(false) }
    // The upright phone leaves a short, wide card: slimmer ring and margin give the labels and the number more room.
    val narrow = isNarrowScreen()
    val ringPad = if (narrow) 12.dp else 20.dp
    val ringStroke = if (narrow) 22.dp else 26.dp
    // Over-limit is spoken as a state and shown as a small label beside the unit, never colour alone.
    val over = !unknown && SpeedLimitMath.isOver(gps.speedKmh, limit)
    val overLabel = stringResource(R.string.speed_over_label)
    val overState = stringResource(R.string.speed_over_state)
    val tripsHint = stringResource(R.string.speed_trips_hint)
    val tripsAction = stringResource(R.string.speed_trips_action)
    val haloActive = speedLimitHaloEnabled && over
    val haloAlpha = if (haloActive) {
        val transition = rememberInfiniteTransition(label = "speedHalo")
        val a by transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "speedHaloAlpha",
        )
        a
    } else {
        0f
    }
    val haloModifier = if (haloActive) {
        Modifier.drawWithCache {
            val radius = 28.dp.toPx()
            val outerStroke = 5.dp.toPx()
            val innerStroke = 2.dp.toPx()
            onDrawWithContent {
                drawContent()
                drawRoundRect(
                    color = Color(0xFFFF9F0A).copy(alpha = haloAlpha * 0.45f),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(outerStroke),
                )
                drawRoundRect(
                    color = Color(0xFFFF453A).copy(alpha = haloAlpha),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(innerStroke),
                )
            }
        }
    } else {
        Modifier
    }

    val amberBorder = Modifier.border(
        1.5.dp,
        Brush.verticalGradient(
            listOf(Color(0xFFFBBF24), Color(0xD9D97706)),
        ),
        RoundedCornerShape(28.dp)
    )

    BoxWithConstraints(
        modifier = modifier.card()
            .then(amberBorder)
            .then(haloModifier)
            .semantics { if (over) stateDescription = overState }
            .clickable(onClickLabel = tripsAction, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val effScale = density.fontScale.coerceAtMost(1.15f)
        val labelHeightDp = with(density) { (labelLayouts.firstOrNull()?.size?.height ?: 0).toDp().value }
        val speedText = if (unknown) "--" else Units.speed(digit).toString()
        val needsPill = !gps.hasFix && !locationGranted
        val fit = GaugeFit.fit(
            cardHeight = maxHeight.value, cardWidth = maxWidth.value,
            padding = ringPad.value, stroke = ringStroke.value, labelHeight = labelHeightDp,
            fontScale = effScale, digits = speedText.length,
            belowNominal = if (needsPill) 100f else if (unknown) 58f else 68f, baseSp = 92f,
        )
        Canvas(
            modifier = Modifier.fillMaxHeight().aspectRatio(1f).padding(ringPad)
        ) {
            val stroke = ringStroke.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            // The day card is light: the amber/red arc uses the readable day variants, while night keeps
            // the bright accents. Blue already clears the 3:1 graphical-object threshold on both.
            val arcWarm = if (palette.isDay) warningColor(palette) else DeckColors.Orange
            val arcHot = if (palette.isDay) dangerColor(palette) else DeckColors.Red
            val progressColor = when {
                fraction < 0.4f -> lerp(DeckColors.Cyan, DeckColors.Blue, fraction / 0.4f)
                fraction < 0.65f -> lerp(DeckColors.Blue, arcWarm, (fraction - 0.4f) / 0.25f)
                else -> lerp(arcWarm, arcHot, ((fraction - 0.65f) / 0.25f).coerceAtMost(1f))
            }
            // Ticks and numbers sit just inside the track; they never change, so they cost nothing per frame beyond the draw.
            val centre = Offset(size.width / 2, size.height / 2)
            val trackInner = size.width / 2 - stroke
            fun at(f: Float, radius: Float): Offset {
                val a = Math.toRadians((150.0 + 240.0 * f))
                return Offset(centre.x + radius * Math.cos(a).toFloat(), centre.y + radius * Math.sin(a).toFloat())
            }
            minorTicks.forEach { f -> drawLine(tickColor.copy(alpha = 0.6f), at(f, trackInner - 3.dp.toPx()), at(f, trackInner - 8.dp.toPx()), 1.5.dp.toPx()) }
            labels.forEachIndexed { i, l ->
                drawLine(tickColor, at(l.fraction, trackInner - 3.dp.toPx()), at(l.fraction, trackInner - 12.dp.toPx()), 2.dp.toPx())
                val layout = labelLayouts[i]
                val p = at(l.fraction, trackInner - 12.dp.toPx() - layout.size.height / 2f - 4.dp.toPx())
                drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
            }
            rotate(150f) {
                drawArc(trackColor, 0f, 240f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                if (fraction > 0.004f) {
                    drawArc(progressColor, 0f, 240f * fraction, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
        }
        // Centred like before when it fits; otherwise it starts right below the scale labels and shrinks to fit.
        val columnModifier = if (fit.topFromCentre == null) Modifier else
            Modifier.align(Alignment.TopCenter).padding(top = (maxHeight.value / 2 + fit.topFromCentre).coerceAtLeast(0f).dp)
        Column(columnModifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                speedText,
                fontSize = cappedSp(fit.sp),
                lineHeight = (fit.sp * GaugeFit.LINE).let { if (fit.sp < 92f) cappedSp(it) else androidx.compose.ui.unit.TextUnit.Unspecified },
                fontWeight = FontWeight.Bold,
                color = if (unknown) palette.muted else if (SpeedLimitMath.isOver(gps.speedKmh, limit)) dangerColor(palette) else palette.text,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (Units.miles) R.string.speed_unit_mph else R.string.speed_unit), fontSize = cappedSp(22f), color = palette.muted, fontWeight = FontWeight.Medium)
                if (over) {
                    Text(
                        overLabel,
                        fontSize = cappedSp(14f),
                        fontWeight = FontWeight.Bold,
                        color = dangerColor(palette),
                        maxLines = 1,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            if (!gps.hasFix && !locationGranted) {
                Text(stringResource(R.string.speed_location_needed), fontSize = cappedSp(16f), color = warningColor(palette), modifier = Modifier.padding(top = 8.dp))
                PillButton(
                    stringResource(R.string.action_allow), DeckColors.Blue, onGrantLocation,
                    Modifier.padding(top = 8.dp), minHeight = 56.dp, fontSize = 17.sp, horizontalPadding = 20.dp, singleLine = true,
                )
            } else if (unknown) {
                Text(stringResource(if (hadSpeed) R.string.gps_lost else R.string.gps_waiting), fontSize = cappedSp(16f), color = warningColor(palette), modifier = Modifier.padding(top = 8.dp))
            } else {
                GpsInfo(gps, showDebug, { showDebug = !showDebug }, Modifier.padding(top = 10.dp))
            }
        }
        if (helmetBattery != null) {
            HelmetBatteryPill(
                state = helmetBattery,
                tapAction = helmetTapAction,
                isDayMode = palette.isDay,
                onTap = onHelmetTap,
                modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
            )
        }
        if (onSos != null) SosButton(onSos, Modifier.align(Alignment.BottomStart).padding(16.dp))
        Column(Modifier.align(Alignment.TopEnd).padding(16.dp), horizontalAlignment = Alignment.End) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    tripsHint,
                    fontSize = cappedSp(13f),
                    fontWeight = FontWeight.Medium,
                    color = palette.muted,
                    maxLines = 1,
                    softWrap = false,
                )
                if (maintenanceDueKm != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFFB800))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Build,
                            contentDescription = "Maintenance",
                            tint = Color.Black,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = if (maintenanceDueKm <= 0) "Due" else "$maintenanceDueKm km",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            if (limit != null) SpeedLimitSign(limit, Modifier.padding(top = 8.dp), size = 76.dp)
        }
        if (leanAngleDeg != null) {
            val absLean = abs(leanAngleDeg).roundToInt()
            val side = if (leanAngleDeg < -1f) "L" else if (leanAngleDeg > 1f) "R" else ""
            val leanText = if (side.isEmpty()) "0°" else "${absLean}° $side"
            Text(
                text = leanText,
                fontSize = cappedSp(13f),
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 22.dp, bottom = 52.dp),
            )
        }
        val cleanBikeName = bikeName.trim()
        val startTime = remember { SystemClock.elapsedRealtime() }
        var elapsedSec by remember { mutableLongStateOf(0L) }
        var topSpeed by remember { mutableIntStateOf(0) }
        var speedSum by remember { mutableLongStateOf(0L) }
        var speedCount by remember { mutableIntStateOf(0) }

        LaunchedEffect(Unit) {
            while (true) {
                kotlinx.coroutines.delay(1000L)
                elapsedSec = (SystemClock.elapsedRealtime() - startTime) / 1000L
            }
        }

        LaunchedEffect(gps.speedKmh) {
            if (gps.speedKmh > topSpeed) {
                topSpeed = gps.speedKmh
            }
            if (gps.speedKmh > 0) {
                speedSum += gps.speedKmh
                speedCount++
            }
        }

        val avgSpeed = if (speedCount > 0) (speedSum / speedCount).toInt() else 0
        val mm = (elapsedSec / 60) % 60
        val ss = elapsedSec % 60
        val hh = elapsedSec / 3600
        val timeStr = if (hh > 0) String.format(Locale.US, "%d:%02d:%02d", hh, mm, ss) else String.format(Locale.US, "%02d:%02d", mm, ss)
        val tiltStr = if (leanAngleDeg != null) "%.1f°".format(Locale.US, leanAngleDeg) else "0.0°"

        Text(
            text = "Top: $topSpeed  Avg: $avgSpeed  Time: $timeStr  Tilt: $tiltStr",
            fontSize = cappedSp(12f),
            fontWeight = FontWeight.Medium,
            color = palette.muted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (cleanBikeName.isNotEmpty()) 54.dp else 16.dp),
        )
        if (cleanBikeName.isNotEmpty()) {
            BikeNameplate(
                name = cleanBikeName,
                isDay = palette.isDay,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp, start = 24.dp, end = 24.dp),
            )
        }
    }
}

/** How good the GPS fix is: the accuracy radius turned into a word and a colour. */
@Composable
private fun GpsInfo(gps: GpsUi, showDebug: Boolean, onToggleDebug: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalDeckPalette.current
    val muted = palette.muted
    val (label, color) = when {
        gps.accuracyM == null -> R.string.gps_fair to warningColor(palette)
        gps.accuracyM <= GPS_GOOD_M -> R.string.gps_good to successColor(palette)
        gps.accuracyM <= GPS_FAIR_M -> R.string.gps_fair to warningColor(palette)
        else -> R.string.gps_poor to dangerColor(palette)
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        // A long press on the dot shows the hidden GPS timing line (fix age, interval, the chip's speed error).
        Row(
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onToggleDebug() }) },
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(stringResource(label), fontSize = cappedSp(17f), fontWeight = FontWeight.Medium, color = muted, maxLines = 1)
        }
    }
    if (showDebug) {
        Text(
            stringResource(
                R.string.gps_debug_fmt,
                gps.fixAgeMs?.toString() ?: "?",
                gps.fixIntervalMs?.let { String.format(Locale.US, "%.2f", it / 1000.0) } ?: "?",
                gps.speedAccuracyMps?.let { String.format(Locale.US, "%.1f", it) } ?: "?",
            ),
            fontSize = cappedSp(13f), color = muted, maxLines = 1, modifier = Modifier.padding(top = 4.dp),
        )
    }
    }
}

private const val GPS_GOOD_M = 10
private const val GPS_FAIR_M = 30

@Composable
private fun BikeNameplate(
    name: String,
    isDay: Boolean,
    modifier: Modifier = Modifier,
) {
    val cyan = if (isDay) Color(0xFF0284C7) else DeckColors.Cyan
    val capsuleBg = if (isDay) {
        Brush.verticalGradient(listOf(Color(0xD9FFFFFF), Color(0xB3E2E8F0)))
    } else {
        Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x1AFFFFFF)))
    }
    val borderBrush = Brush.verticalGradient(
        listOf(cyan.copy(alpha = 0.55f), Color.White.copy(alpha = 0.14f)),
    )
    val textColor = if (isDay) Color(0xFF0F172A) else Color(0xFFE2E8F0)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .weight(1f, fill = false)
                .width(34.dp)
                .height(1.5.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, cyan.copy(alpha = 0.75f)))),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(capsuleBg)
                .border(1.dp, borderBrush, RoundedCornerShape(50))
                .padding(horizontal = 24.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.uppercase(Locale.US),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
                color = textColor,
                maxLines = 1,
                softWrap = false,
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f, fill = false)
                .width(34.dp)
                .height(1.5.dp)
                .background(Brush.horizontalGradient(listOf(cyan.copy(alpha = 0.75f), Color.Transparent))),
        )
    }
}
