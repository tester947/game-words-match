package com.wordhunt.englishmaster.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Sky and hills, drawn rather than loaded so there is no full-screen bitmap in memory. */
@Composable
fun SkyBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = LocalGameColors.current
    Box(
        modifier.fillMaxSize().drawBehind {
            drawRect(Brush.verticalGradient(listOf(colors.skyTop, colors.skyBottom), endY = size.height * 0.8f))
            cloud(Offset(size.width * 0.18f, size.height * 0.13f), size.width * 0.09f)
            cloud(Offset(size.width * 0.84f, size.height * 0.23f), size.width * 0.07f)
            hill(0.80f, 0.74f, 0.86f, colors.hillFar)
            hill(0.90f, 0.95f, 0.84f, colors.hillNear)
        },
        content = content,
    )
}

private fun DrawScope.cloud(at: Offset, r: Float) {
    val white = Color.White.copy(alpha = 0.35f)
    val path = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(at + Offset(-r, 0f), r * 0.7f))
        val middle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(at + Offset(0f, -r * 0.3f), r)) }
        val right = Path().apply { addOval(androidx.compose.ui.geometry.Rect(at + Offset(r * 1.1f, r * 0.05f), r * 0.65f)) }
        op(this, middle, androidx.compose.ui.graphics.PathOperation.Union)
        op(this, right, androidx.compose.ui.graphics.PathOperation.Union)
    }
    drawPath(path, white)
}

private fun DrawScope.hill(left: Float, middle: Float, right: Float, color: Color) {
    val path = Path().apply {
        moveTo(0f, size.height * left)
        quadraticTo(size.width * 0.3f, size.height * (middle - 0.04f), size.width * 0.55f, size.height * middle)
        quadraticTo(size.width * 0.8f, size.height * (middle + 0.04f), size.width, size.height * right)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, color)
}

/** Professor Hoot, the original owl mascot. Purely decorative. */
@Composable
fun Owl(modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        scale(size.minDimension / 100f, pivot = Offset.Zero) { owl() }
    }
}

private fun DrawScope.owl() {
    val brown = Color(0xFF8A5A3C)
    val dark = Color(0xFF6B4229)
    val cream = Color(0xFFF6E3C5)
    val amber = Color(0xFFF5A623)
    val indigo = Color(0xFF3D3A9C)
    // Feet
    for (x in listOf(41f, 59f)) drawOval(amber, Offset(x - 6f, 90f), Size(12f, 6f))
    // Body, wings, belly
    drawOval(brown, Offset(22f, 28f), Size(56f, 66f))
    fun wing(sign: Int) = Path().apply {
        moveTo(50f + sign * 25f, 50f)
        quadraticTo(50f + sign * 38f, 66f, 50f + sign * 24f, 84f)
        quadraticTo(50f + sign * 18f, 66f, 50f + sign * 25f, 50f)
        close()
    }
    drawPath(wing(-1), dark)
    drawPath(wing(1), dark)
    drawOval(cream, Offset(34f, 56f), Size(32f, 34f))
    for ((x, y) in listOf(43f to 68f, 50f to 68f, 57f to 68f, 46.5f to 75f, 53.5f to 75f, 50f to 82f)) {
        drawArc(Color(0xFFD9B98C), 0f, 180f, false, Offset(x - 2.6f, y - 2f), Size(5.2f, 4f))
    }
    // Eyes and glasses
    for (x in listOf(38f, 62f)) {
        drawCircle(indigo, 13.5f, Offset(x, 45f))
        drawCircle(Color.White, 11.5f, Offset(x, 45f))
        val pupil = Offset(if (x < 50f) x + 2f else x - 2f, 46f)
        drawCircle(Ink, 6f, pupil)
        drawCircle(Color.White, 2f, pupil + Offset(-2f, -2.2f))
    }
    drawLine(indigo, Offset(49f, 43f), Offset(51f, 43f), 2.4f, StrokeCap.Round)
    drawPath(Path().apply { moveTo(45.5f, 52f); lineTo(54.5f, 52f); lineTo(50f, 60f); close() }, amber)
    // Graduation cap
    drawPath(
        Path().apply { moveTo(34f, 24f); lineTo(66f, 24f); lineTo(66f, 32f); quadraticTo(50f, 26f, 34f, 32f); close() },
        Color(0xFF2B2976),
    )
    drawPath(Path().apply { moveTo(50f, 8f); lineTo(84f, 18f); lineTo(50f, 28f); lineTo(16f, 18f); close() }, indigo)
    drawLine(Color(0xFFFFC93C), Offset(50f, 18f), Offset(79f, 21f), 1.6f, StrokeCap.Round)
    drawLine(Color(0xFFFFC93C), Offset(79f, 21f), Offset(79f, 33f), 1.6f, StrokeCap.Round)
    drawCircle(Color(0xFFFFC93C), 2.6f, Offset(79f, 34f))
}

@Composable
fun GameLogo(modifier: Modifier = Modifier, size: TextUnit = 54.sp) {
    Column(
        modifier.clearAndSetSemantics { contentDescription = "Word Hunt, English Master" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LogoLine("WORD", Color(0xFFFFC93C), size)
        LogoLine("HUNT", Color.White, size, Modifier.offset(y = (-size.value * 0.28f).dp))
        Text(
            "English Master",
            Modifier.offset(y = (-size.value * 0.22f).dp)
                .background(Color(0xFFC62F4B), RoundedCornerShape(10.dp)).padding(horizontal = 18.dp, vertical = 5.dp),
            color = Color.White, fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.36f).sp,
        )
    }
}

@Composable
private fun LogoLine(text: String, color: Color, size: TextUnit, modifier: Modifier = Modifier) {
    val style = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = size, letterSpacing = 2.sp)
    Box(modifier) {
        Text(
            text, color = Color(0xFF25235F),
            style = style.copy(drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(width = size.value * 0.55f, join = androidx.compose.ui.graphics.StrokeJoin.Round)),
        )
        Text(text, color = color, style = style)
    }
}
