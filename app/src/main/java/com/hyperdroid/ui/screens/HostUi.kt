package com.hyperdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.catalog.OsEntry
import com.hyperdroid.compat.CompatVerdict
import com.hyperdroid.ui.theme.Hd

/** Section label in small caps above card groups. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        color = Hd.TextMid,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp,
        modifier = modifier,
    )
}

@Composable
fun ValueRow(label: String, value: String, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
        androidx.compose.material3.Text(
            label,
            color = Hd.TextLow,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        androidx.compose.material3.Text(
            value,
            color = Hd.TextHi,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** Gradient monogram tile standing in for an OS logo. */
@Composable
fun OsLogoTile(entry: OsEntry, size: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size.dp)
            .clip(RoundedCornerShape(size / 4))
            .background(Brush.linearGradient(listOf(entry.accent, entry.accent2))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            entry.monogram,
            color = Color.White,
            fontSize = (size / 2.6).sp,
            fontWeight = FontWeight.Black,
        )
    }
}

@Composable
fun CompatBadge(verdict: CompatVerdict, modifier: Modifier = Modifier) {
    val (bg, text) = when (verdict) {
        CompatVerdict.COMPATIBLE -> Hd.Ok.copy(alpha = 0.18f) to Hd.Ok
        CompatVerdict.PARTIAL -> Hd.Warn.copy(alpha = 0.18f) to Hd.Warn
        CompatVerdict.SIMULATION_ONLY -> Hd.Cyan.copy(alpha = 0.15f) to Hd.Cyan
        CompatVerdict.INCOMPATIBLE -> Hd.Bad.copy(alpha = 0.18f) to Hd.Bad
    }
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(verdict.label, color = text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ModeBadge(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Hd.PanelHi)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(label, color = Hd.TextMid, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}
