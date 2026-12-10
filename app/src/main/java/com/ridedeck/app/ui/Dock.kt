package com.ridedeck.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ridedeck.app.R
import com.ridedeck.app.data.BatteryState

/** Which dock tile belongs to the screen that is open; it gets a light ring. */
enum class DockTab { NONE, NAV, MUSIC, PHONE, SETTINGS }

@Composable
fun Dock(
    battery: BatteryState,
    onNavigation: () -> Unit,
    onMusic: () -> Unit,
    onPhone: () -> Unit,
    /** Short press on the Settings tile opens Settings directly. */
    onSettings: () -> Unit = {},
    active: DockTab = DockTab.NONE,
    rainTouchLockEnabled: Boolean = false,
    rainLocked: Boolean = false,
    onToggleRainLock: () -> Unit = {},
) {
    val palette = LocalDeckPalette.current
    val capsuleShape = RoundedCornerShape(26.dp)
    val capsuleBorder = Brush.verticalGradient(
        listOf(
            if (palette.isDay) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.34f),
            palette.border,
        ),
    )
    // The Liquid Glass column down the left side of the landscape dashboard.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxHeight()
            .width(80.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(capsuleShape)
            .background(Brush.verticalGradient(listOf(palette.glassTop, palette.glassBottom)))
            .border(1.dp, capsuleBorder, capsuleShape)
            .padding(vertical = 8.dp)
            .testTag("dock"),
    ) {
        val lockExtra = if (rainTouchLockEnabled) 46.dp else 0.dp
        val gap = 8.dp
        val tile = ((maxHeight - STATUS_HEIGHT - lockExtra - gap * 4) / 4).coerceIn(58.dp, 74.dp)
        Column(modifier = Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(gap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DockTile(Icons.Rounded.Navigation, Color(0xFF007AFF), tile, onNavigation, active == DockTab.NAV, label = stringResource(R.string.nav_title))
                DockTile(Icons.Rounded.MusicNote, Color(0xFFFF3B30), tile, onMusic, active == DockTab.MUSIC, label = stringResource(R.string.dock_music))
                DockTile(Icons.Rounded.Call, Color(0xFF34C759), tile, onPhone, active == DockTab.PHONE, label = stringResource(R.string.perm_phone))
                DockTile(Icons.Rounded.Settings, Color(0xFF8E8E93), tile, onSettings, active == DockTab.SETTINGS, label = stringResource(R.string.apps_settings))
                if (rainTouchLockEnabled) {
                    RainLockDockButton(
                        locked = rainLocked,
                        width = tile,
                        onClick = onToggleRainLock,
                    )
                }
            }
            DockStatus(battery)
        }
    }
}

/** Height of the clock, battery and temperature block under the tiles. */
private val STATUS_HEIGHT = 88.dp

@Composable
private fun DockTile(
    icon: ImageVector,
    color: Color,
    tile: Dp,
    onClick: () -> Unit,
    active: Boolean = false,
    label: String? = null,
) {
    val ring by animateColorAsState(if (active) Color.White else Color.Transparent, tween(150), label = "dockRing")
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .pressClickable(
                haptic = RideHaptic.Select,
                role = Role.Tab,
                selected = active,
                onClick = onClick,
            )
            .size(tile)
            .clip(shape)
            .border(if (active) 3.dp else 1.dp, if (active) ring else Color.White.copy(alpha = 0.25f), shape)
            .background(
                Brush.verticalGradient(
                    listOf(lerp(color, Color.White, 0.34f), color, lerp(color, Color.Black, 0.14f)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(tile * 0.54f),
        )
    }
}

@Composable
private fun RainLockDockButton(
    locked: Boolean,
    width: Dp,
    onClick: () -> Unit,
) {
    val palette = LocalDeckPalette.current
    val shape = RoundedCornerShape(14.dp)
    val bg = if (locked) {
        Brush.verticalGradient(listOf(DeckColors.Orange.copy(alpha = 0.85f), DeckColors.Orange.copy(alpha = 0.55f)))
    } else {
        Brush.verticalGradient(listOf(palette.glassTop, palette.glassBottom))
    }
    Row(
        modifier = Modifier
            .pressClickable(haptic = RideHaptic.Select, role = Role.Switch, selected = locked, onClick = onClick)
            .width(width)
            .height(36.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (locked) DeckColors.Orange else palette.border, shape)
            .testTag("rain-lock-button"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.WaterDrop,
            contentDescription = "Rain touch lock",
            tint = if (locked) Color.Black else palette.text,
            modifier = Modifier.size(16.dp),
        )
        Icon(
            imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            contentDescription = null,
            tint = if (locked) Color.Black else palette.textSecondary,
            modifier = Modifier.size(14.dp),
        )
    }
}
