package com.foundfootage.app

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

internal val Coal = Color(0xFF151615)
internal val Plate = Color(0xFF20211F)
internal val Frame = Color(0xFF0B0C0B)
internal val Ivory = Color(0xFFF2EEE5)
internal val Silver = Color(0xFFB6B6AB)
internal val Muted = Color(0xFF85877D)
internal val Rule = Color(0xFF3A3B37)
internal val Amber = Color(0xFFF4BB6A)
internal val Red = Color(0xFFFF6656)
internal val Corner = RoundedCornerShape(8.dp)

internal val scheme = darkColorScheme(
    primary = Amber, onPrimary = Frame, secondary = Ivory, onSecondary = Coal,
    onSurface = Ivory, surface = Plate, surfaceContainer = Plate, surfaceContainerHigh = Plate,
    outline = Muted, outlineVariant = Rule, background = Coal, onBackground = Ivory, error = Red,
    onSurfaceVariant = Silver, surfaceVariant = Rule, secondaryContainer = Rule, onSecondaryContainer = Ivory,
    primaryContainer = Amber, onPrimaryContainer = Frame, inverseSurface = Ivory, inverseOnSurface = Coal,
)

/** A tiled low-contrast material texture. Never part of the viewfinder or a derivative. */
internal fun Modifier.instrumentBody() = background(Coal).drawWithCache {
    val random = Random(3511)
    val tile = Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888)
    val pixels = IntArray(128*128) { if (random.nextBoolean()) 0x03ffffff else 0x13000000 }
    tile.setPixels(pixels,0,128,0,0,128,128)
    val paint = android.graphics.Paint().apply {
        shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    onDrawBehind { drawIntoCanvas { it.nativeCanvas.drawPaint(paint) } }
}

@Composable internal fun Label(text: String, modifier: Modifier = Modifier, color: Color = Silver) {
    Text(text, modifier, color, fontSize = 12.sp, lineHeight = 17.sp, fontFamily = FontFamily.Monospace,
        letterSpacing = .35.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable internal fun Heading(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, Ivory, fontWeight = FontWeight.Medium,
        fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = (-.55).sp)
}

@Composable internal fun Note(text: String, modifier: Modifier = Modifier, color: Color = Silver) {
    Text(text, modifier, color, fontSize = 14.sp, lineHeight = 20.sp)
}

@Composable internal fun Action(
    text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Amber,
    onClick: () -> Unit,
) {
    TextButton(onClick, modifier.heightIn(min = 48.dp), enabled, shape = Corner,
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)) {
        Text(text, color = if (enabled) color else Muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable internal fun Primary(
    text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit,
) {
    Button(onClick, modifier.heightIn(min = 48.dp), enabled, shape = Corner,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 7.dp)) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable internal fun Choices(
    labels: List<String>, selected: Int, modifier: Modifier = Modifier, onChoose: (Int) -> Unit,
) {
    Row(modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { i, text ->
            val active = selected == i
            Column(Modifier.semantics { this.selected = active }
                .clickable(role = Role.Tab) { onChoose(i) }.heightIn(min = 48.dp)
                .padding(horizontal = 11.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Text(text, color = if (active) Amber else Silver, fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                Spacer(Modifier.padding(top = 4.dp).width(20.dp).height(2.dp).background(if (active) Amber else Color.Transparent))
            }
        }
    }
}

@Composable internal fun Toggle(text: String, checked: Boolean, help: String? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text, color = Ivory, fontSize = 16.sp)
            if (help != null) Note(help)
        }
        Switch(checked, onCheckedChange = null)
    }
}

@Composable internal fun Dial(
    text: String, value: Double, range: ClosedFloatingPointRange<Double> = 0.0..1.0,
    readout: String = "${(value*100).toInt()}%", reset: (() -> Unit)? = null,
    finish: () -> Unit = {}, onChange: (Double) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), color = Ivory, fontSize = 15.sp)
            if (reset != null) Action("Reset", onClick = reset)
            Label(readout, color = Amber)
        }
        Slider(value.toFloat(), { onChange(it.toDouble().coerceIn(range.start, range.endInclusive)) },
            Modifier.fillMaxWidth().semantics { contentDescription = text },
            valueRange = range.start.toFloat()..range.endInclusive.toFloat(), onValueChangeFinished = finish)
    }
}

internal enum class Glyph { ARCHIVE, LOOKS, ADJUST, FLIP, OPTIONS, LENS, COMPARE, CAMERA, STAR, BACK }

@Composable internal fun Insignia(kind: Glyph, color: Color = Ivory, modifier: Modifier = Modifier.size(23.dp)) {
    Canvas(modifier) {
        val scale = size.minDimension/24f
        scale(scale, scale, Offset.Zero) {
            val pen = Stroke(width = 1.6f, cap = StrokeCap.Round)
            fun line(x: Float,y: Float,x1: Float,y1: Float) =
                drawLine(color, Offset(x,y), Offset(x1,y1), 1.6f, StrokeCap.Round)
            fun ring(x: Float,y: Float,r: Float) = drawCircle(color,r,Offset(x,y),style = pen)
            when (kind) {
                Glyph.ARCHIVE -> {
                    drawRect(color,Offset(3f,7f),Size(18f,13f),style = pen)
                    line(5f,3f,19f,3f); line(9f,11f,15f,11f)
                }
                Glyph.LOOKS -> {
                    ring(8f,9f,5.7f); ring(16f,9f,5.7f); ring(12f,15.9f,5.7f)
                }
                Glyph.ADJUST -> {
                    line(3f,7f,7f,7f); ring(10f,7f,2.8f); line(13f,7f,21f,7f)
                    line(3f,17f,12f,17f); ring(15f,17f,2.8f); line(18f,17f,21f,17f)
                }
                Glyph.FLIP -> {
                    drawArc(color,196f,142f,false,Offset(3f,3f),Size(18f,18f),style=pen)
                    drawArc(color,16f,142f,false,Offset(3f,3f),Size(18f,18f),style=pen)
                    line(21f,4f,21f,9f); line(16f,9f,21f,9f)
                    line(3f,15f,3f,20f); line(3f,15f,8f,15f)
                }
                Glyph.OPTIONS -> repeat(3) { drawCircle(color,1.65f,Offset(5f+7f*it,12f)) }
                Glyph.LENS -> {
                    ring(12f,12f,10f); ring(12f,12f,5.75f)
                    drawCircle(color,1.8f,Offset(10f,10f))
                }
                Glyph.COMPARE -> {
                    ring(12f,12f,9f)
                    drawArc(color,-90f,180f,true,Offset(3f,3f),Size(18f,18f))
                }
                Glyph.CAMERA -> {
                    drawRect(color,Offset(2f,6f),Size(20f,14f),style=pen)
                    line(8f,3f,16f,3f); ring(12f,13f,4f)
                }
                Glyph.STAR -> {
                    val path = Path()
                    for (i in 0..9) {
                        val angle = i*Math.PI/5-Math.PI/2
                        val r = if (i%2==0) 10.5 else 4.8
                        val x = (12+r*kotlin.math.cos(angle)).toFloat()
                        val y = (12+r*kotlin.math.sin(angle)).toFloat()
                        if (i==0) path.moveTo(x,y) else path.lineTo(x,y)
                    }
                    path.close()
                    drawPath(path,color,style = if (color == Amber) Fill else pen)
                }
                Glyph.BACK -> { line(15f,4f,7f,12f); line(7f,12f,15f,20f) }
            }
        }
    }
}

@Composable internal fun Tool(
    glyph: Glyph, name: String, modifier: Modifier = Modifier, enabled: Boolean = true,
    active: Boolean = false, showLabel: Boolean = true, onClick: () -> Unit,
) {
    val ink = if (!enabled) Muted else if (active) Amber else Ivory
    Column(modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .semantics { if (!showLabel) contentDescription = name; if (active) selected = true }
        .clickable(enabled, role = Role.Button, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Insignia(glyph, ink)
        if (showLabel) Text(name, Modifier.padding(top = 3.dp), color = ink, fontSize = 12.sp, maxLines = 1)
    }
}
