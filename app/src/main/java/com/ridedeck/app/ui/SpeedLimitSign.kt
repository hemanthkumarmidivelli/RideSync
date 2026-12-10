package com.ridedeck.app.ui

import com.ridedeck.app.util.Units
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ridedeck.app.R

/** European-style round speed limit sign: white disc, red ring, black number. */
@Composable
fun SpeedLimitSign(limit: Int, modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val speed = Units.speed(limit)
    // A three-digit limit at a 200% font scale must stay inside the disc: cap the scale rather than
    // let the text outgrow the fixed sign, and expose the limit as one spoken label.
    val description = stringResource(R.string.speed_limit_a11y, speed)
    Box(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics { contentDescription = description }
            .clip(CircleShape)
            .background(Color.White)
            .border(size * 0.09f, Color(0xFFE30613), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            speed.toString(),
            fontSize = cappedSp(size.value * if (speed >= 100) 0.30f else 0.38f),
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            maxLines = 1,
            softWrap = false,
        )
    }
}
