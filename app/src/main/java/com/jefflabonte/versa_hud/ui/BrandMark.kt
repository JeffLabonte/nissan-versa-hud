package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jefflabonte.versa_hud.ui.theme.HudAccent
import com.jefflabonte.versa_hud.ui.theme.HudOnBackground

@Composable
fun VersaBrandMark(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val description = stringResource(com.jefflabonte.versa_hud.R.string.brand_description)
    Column(
        modifier = modifier
            .semantics {
                contentDescription = description
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NissanLogo(
            modifier = Modifier
                .width(if (compact) 64.dp else 92.dp)
                .height(if (compact) 28.dp else 40.dp),
            compact = compact
        )
        Text(
            text = stringResource(com.jefflabonte.versa_hud.R.string.brand_versa),
            color = HudAccent,
            fontSize = if (compact) 9.sp else 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp
        )
    }
}

@Composable
private fun NissanLogo(
    modifier: Modifier,
    compact: Boolean
) {
    val label = stringResource(com.jefflabonte.versa_hud.R.string.brand_nissan)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = if (compact) 2.dp.toPx() else 2.5.dp.toPx()
            drawOval(
                color = HudOnBackground,
                style = Stroke(width = stroke)
            )
            drawLine(
                color = HudOnBackground,
                start = center.copy(x = 0f),
                end = center.copy(x = size.width),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        Text(
            text = label,
            color = MaterialTheme.colorScheme.background,
            fontSize = if (compact) 7.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (compact) 1.sp else 1.5.sp
        )
    }
}
