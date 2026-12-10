package com.ridedeck.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ridedeck.app.data.HelmetBatteryMath
import com.ridedeck.app.data.HelmetBatteryState
import com.ridedeck.app.data.HelmetBatteryTier
import com.ridedeck.app.util.HelmetTapAction

@Composable
fun HelmetBatteryPill(
    state: HelmetBatteryState,
    tapAction: HelmetTapAction,
    isDayMode: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tier = HelmetBatteryMath.tierFor(state.isConnected, state.percentage)
    val clickable = HelmetBatteryMath.isPillClickable(
        alwaysEnabled = tapAction == HelmetTapAction.ALWAYS_ENABLED,
        isConnected = state.isConnected,
    )

    val pulseAlpha = if (state.isConnecting) {
        val transition = rememberInfiniteTransition(label = "helmetConnecting")
        val a by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "helmetPulse",
        )
        a
    } else if (tier == HelmetBatteryTier.DISCONNECTED) {
        0.55f
    } else {
        1.0f
    }

    val shape = RoundedCornerShape(50)
    val bgBrush = if (isDayMode) {
        Brush.verticalGradient(listOf(Color(0xE6FFFFFF), Color(0xCCEEF2F8)))
    } else {
        Brush.verticalGradient(listOf(Color(0xCC242832), Color(0xB3151820)))
    }
    val borderColor = if (isDayMode) Color(0x26000000) else Color(0x38FFFFFF)

    val fillColor = when (tier) {
        HelmetBatteryTier.GREEN -> Color(0xFF22C55E)
        HelmetBatteryTier.AMBER -> Color(0xFFF59E0B)
        HelmetBatteryTier.RED -> Color(0xFFEF4444)
        HelmetBatteryTier.DISCONNECTED -> if (isDayMode) Color(0xFF6B7280) else Color(0xFF64748B)
    }
    val helmetTint = when (tier) {
        HelmetBatteryTier.DISCONNECTED -> if (isDayMode) Color(0xFF4B5563) else Color(0xFF9CA3AF)
        HelmetBatteryTier.RED -> Color(0xFFEF4444)
        HelmetBatteryTier.AMBER -> Color(0xFFF59E0B)
        HelmetBatteryTier.GREEN -> Color(0xFF22C55E)
    }

    val desc = if (state.isConnected && state.percentage != null) {
        "Helmet battery ${state.percentage}%"
    } else {
        "Helmet disconnected"
    }

    Row(
        modifier = modifier
            .alpha(pulseAlpha)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .then(
                if (clickable) {
                    Modifier.clickable(role = Role.Button, onClick = onTap)
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = desc }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.SportsMotorsports,
            contentDescription = null,
            tint = helmetTint,
            modifier = Modifier.size(21.dp),
        )
        IPhoneStyleBatteryIcon(
            percentage = if (state.isConnected) state.percentage else null,
            fillColor = fillColor,
            isDayMode = isDayMode,
        )
    }
}

@Composable
private fun IPhoneStyleBatteryIcon(
    percentage: Int?,
    fillColor: Color,
    isDayMode: Boolean,
) {
    val pct = percentage?.coerceIn(0, 100)
    val fraction = (pct ?: 0) / 100f
    val outlineColor = if (isDayMode) Color(0x99111827) else Color(0xB3FFFFFF)
    val textColor = when {
        pct == null -> if (isDayMode) Color(0xFF111827) else Color.White
        fraction >= 0.45f -> Color.White
        else -> if (isDayMode) Color(0xFF111827) else Color.White
    }

    Box(
        modifier = Modifier.size(width = 45.dp, height = 21.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 1.4.dp.toPx()
            val nubWidth = 2.5.dp.toPx()
            val nubGap = 1.5.dp.toPx()
            val bodyW = size.width - nubWidth - nubGap
            val bodyH = size.height
            val radius = CornerRadius(5.5.dp.toPx())

            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = Size(bodyW - strokePx, bodyH - strokePx),
                cornerRadius = radius,
                style = Stroke(strokePx),
            )

            // Terminal nub on right
            val nubH = bodyH * 0.42f
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(bodyW + nubGap, (bodyH - nubH) / 2f),
                size = Size(nubWidth, nubH),
                cornerRadius = CornerRadius(1.5.dp.toPx()),
            )

            if (pct != null && fraction > 0f) {
                val inset = strokePx + 1.5.dp.toPx()
                val innerMaxW = (bodyW - inset * 2f).coerceAtLeast(0f)
                val fillW = (innerMaxW * fraction).coerceAtLeast(3.dp.toPx())
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(inset, inset),
                    size = Size(fillW, bodyH - inset * 2f),
                    cornerRadius = CornerRadius(3.5.dp.toPx()),
                )
            }
        }
        Text(
            text = pct?.toString() ?: "--",
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(end = 3.dp),
        )
    }
}
