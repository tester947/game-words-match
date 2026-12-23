package com.wordhunt.englishmaster.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** Standard page: title bar with back button, then content limited to a readable width on tablets. */
@Composable
fun Page(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
                Text(
                    title, Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                actions()
            }
            Column(Modifier.widthIn(max = 640.dp).weight(1f).fillMaxWidth(), content = content)
        }
    }
}

@Composable
fun BackButton(onBack: () -> Unit) {
    IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
}

/** The chunky main button. Its edge sinks when pressed. */
@Composable
fun GameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val face = if (enabled) color else MaterialTheme.colorScheme.surfaceVariant
    val label = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.clip(shape).background(lerp(face, Color.Black, 0.28f))
            .clickable(interaction, null, enabled, role = Role.Button, onClick = onClick),
    ) {
        Row(
            Modifier.padding(bottom = 5.dp).offset { IntOffset(0, if (pressed) 4.dp.roundToPx() else 0) }.clip(shape).background(face)
                .fillMaxWidth().defaultMinSize(minHeight = 50.dp).padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = label)
                Spacer(Modifier.width(10.dp))
            }
            Text(text, color = label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SoftButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) =
    GameButton(
        text, onClick, modifier, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, icon, enabled,
    )

@Composable
fun GameCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.surface,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    if (onClick == null) {
        Surface(modifier, shape, color, shadowElevation = 1.dp) { Column(Modifier.padding(padding), content = content) }
    } else {
        Surface(onClick, modifier, enabled, shape, color, shadowElevation = 1.dp) { Column(Modifier.padding(padding), content = content) }
    }
}

@Composable
fun Stars(count: Int, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    val colors = LocalGameColors.current
    Row(modifier.clearAndSetSemantics { contentDescription = "$count of 3 stars" }) {
        repeat(3) { Icon(Icons.Rounded.Star, null, Modifier.size(size), tint = if (it < count) colors.star else colors.starEmpty) }
    }
}

@Composable
fun Coins(amount: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 6.dp).clearAndSetSemantics { contentDescription = "$amount coins" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.MonetizationOn, null, Modifier.size(20.dp), tint = LocalGameColors.current.star)
        Text(" $amount", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun ProgressLine(value: Int, goal: Int, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    LinearProgressIndicator(
        progress = { if (goal == 0) 0f else (value.toFloat() / goal).coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth().height(height).clearAndSetSemantics { contentDescription = "$value of $goal" },
        color = MaterialTheme.colorScheme.secondary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Composable
fun Loading() = Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), Alignment.Center) {
    Owl(Modifier.size(96.dp))
}
