package com.hyperdroid.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Aurora design components — the shared vocabulary of every redesigned
 * Hyperdroid screen (v1.2.0).
 */

/** Glass panel: gradient fill + hairline aurora border + inner sheen. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    contentPadding: androidx.compose.ui.unit.Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(Hd.CardShape)
            .background(Hd.PanelGradient)
            .border(BorderStroke(1.dp, Hd.PanelEdge.copy(alpha = 0.7f)), Hd.CardShape)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(contentPadding),
        content = content,
    )
}

/** Section header: aurora accent bar + spaced small-caps title. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 4.dp, height = 16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Hd.AccentGradient),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            title.uppercase(),
            color = Hd.TextMid,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/** Glowing orb used in the brand header and loading screen. */
@Composable
fun AuroraOrb(size: Int, modifier: Modifier = Modifier, label: String = "H") {
    Box(
        modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Hd.Glow, Hd.Accent, Hd.AccentDeep),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size((size * 0.62).dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent))),
        )
        Text(label, color = Color.White, fontSize = (size * 0.42).sp, fontWeight = FontWeight.Black)
    }
}

/** Primary call-to-action with the signature gradient. */
@Composable
fun GradientButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    gradient: Brush = Hd.AccentGradient,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) gradient else solidBrush(Hd.PanelHi))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        leading?.invoke()
        if (leading != null) Spacer(Modifier.width(8.dp))
        Text(
            label,
            color = if (enabled) Color.White else Hd.TextLow,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Compact pill for stats on the home dashboard. */
@Composable
fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(Hd.SmallShape)
            .background(Hd.PanelHi.copy(alpha = 0.85f))
            .border(BorderStroke(1.dp, Hd.PanelEdge.copy(alpha = 0.5f)), Hd.SmallShape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(value, color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(6.dp))
        Text(label, color = Hd.TextLow, fontSize = 10.sp)
    }
}

/** Soft warning / info banner with a colored edge. */
@Composable
fun NoticeBanner(text: String, tint: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tint.copy(alpha = 0.10f))
            .border(BorderStroke(1.dp, tint.copy(alpha = 0.35f)), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Box(
            Modifier
                .size(width = 3.dp, height = 34.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(tint),
        )
        Spacer(Modifier.width(10.dp))
        Text(text, color = Hd.TextHi, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.weight(1f))
    }
}

private fun solidBrush(color: Color): Brush = Brush.linearGradient(listOf(color, color))

/** Runs [action] exactly once per composition lifetime of the caller. */
@Composable
fun rememberOnce(action: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(Unit) { action() }
}

/** Empty state with icon, used by catalogue and manager screens. */
@Composable
fun EmptyState(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Hd.PanelHi)
                .border(BorderStroke(1.dp, Hd.PanelEdge.copy(alpha = 0.6f)), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(icon, null, tint = Hd.TextMid, modifier = Modifier.size(26.dp))
        }
        Text(title, color = Hd.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(text, color = Hd.TextLow, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(horizontal = 32.dp))
    }
}
