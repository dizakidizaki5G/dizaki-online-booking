@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.dizaki.express.ui

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dizaki.express.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

val LocalBar = compositionLocalOf { false }

@Composable fun muted(): Color = MaterialTheme.colorScheme.onSurfaceVariant

/** Springy press feedback for anything tappable. */
@Composable
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pr by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pr) 0.95f else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium), label = "press")
    return this.scale(s).clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

/** Fade + rise entrance, delayed by list position. */
@Composable
fun Modifier.staggerIn(i: Int): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(i.coerceAtMost(10) * 70L); a.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
    return this.graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 70f }
}

enum class BK { Primary, Gold, Ghost, Red }

@Composable
fun DButton(text: String, modifier: Modifier = Modifier, kind: BK = BK.Primary, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val brush = when (kind) {
        BK.Primary -> Brush.horizontalGradient(listOf(Blue, Color(0xFF1A3FA8)))
        BK.Gold -> Brush.horizontalGradient(listOf(Color(0xFFE2C16F), Gold))
        BK.Red -> Brush.horizontalGradient(listOf(Color(0xFFE85555), Err))
        BK.Ghost -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    val fg = when (kind) { BK.Gold -> Navy; BK.Ghost -> MaterialTheme.colorScheme.primary; else -> Color.White }
    Box(
        modifier.fillMaxWidth().padding(top = 8.dp).alpha(if (enabled) 1f else 0.4f).pressable(enabled, onClick)
            .clip(shape).background(brush)
            .then(if (kind == BK.Ghost) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
}

@Composable
fun DCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, border: Color? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val base = modifier.fillMaxWidth().padding(bottom = 12.dp)
    val m = if (onClick != null) base.pressable(true, onClick) else base
    Column(
        m.shadow(5.dp, shape, ambientColor = Navy.copy(0.25f), spotColor = Navy.copy(0.25f)).clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .then(if (border != null) Modifier.border(2.dp, border, shape) else Modifier)
            .padding(14.dp),
        content = content
    )
}

@Composable
fun IconBtn(icon: ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).pressable(true, onClick).clip(CircleShape).background(Color.White.copy(0.16f)), Alignment.Center) {
        Icon(icon, null, tint = Color.White)
    }
}

@Composable
fun DHeader(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth()
            .background(Brush.linearGradient(listOf(Navy, Color(0xFF17399A))), RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .statusBarsPadding().padding(18.dp, 14.dp, 18.dp, 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) { IconBtn(Icons.AutoMirrored.Rounded.ArrowBack, onBack); Spacer(Modifier.width(12.dp)) }
        Text(title, Modifier.weight(1f), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        actions()
    }
}

@Composable
fun Page(title: String, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DHeader(title, onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).imePadding().padding(16.dp)) {
            content()
            Spacer(Modifier.height(16.dp))
            if (!LocalBar.current) Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
fun Tag(text: String, bg: Color = Blue.copy(0.12f), fg: Color = Blue) {
    Text(text, Modifier.clip(RoundedCornerShape(8.dp)).background(bg).padding(8.dp, 3.dp), color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
}

@Composable fun OkTag(t: String) = Tag(t, Ok.copy(0.14f), Ok)
@Composable fun ErrTag(t: String) = Tag(t, Err.copy(0.14f), Err)
@Composable fun GoldTag(t: String) = Tag(t, Gold.copy(0.22f), Color(0xFF9A7618))

@Composable
fun Chip(text: String, sel: Boolean = false, onClick: () -> Unit) {
    val bg by animateColorAsState(if (sel) Blue else MaterialTheme.colorScheme.surface, label = "chip")
    val shape = RoundedCornerShape(20.dp)
    Text(
        text,
        Modifier.padding(end = 8.dp, bottom = 6.dp).pressable(true, onClick).clip(shape).background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape).padding(12.dp, 8.dp),
        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 12.sp
    )
}

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, kb: KeyboardType = KeyboardType.Text, password: Boolean = false) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth().padding(bottom = 10.dp),
        label = { Text(label) }, singleLine = true, shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else kb),
        visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = { if (password) Text(if (show) "Hide" else "Show", Modifier.clickable { show = !show }.padding(10.dp), fontSize = 12.sp, color = Blue) }
    )
}

@Composable
fun Confirm(msg: String, yes: String, onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo, shape = RoundedCornerShape(24.dp),
        confirmButton = { TextButton(onYes) { Text(yes, color = Err, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onNo) { Text("Keep") } },
        text = { Text(msg, fontWeight = FontWeight.SemiBold) }
    )
}

@Composable
fun BusImg(i: Int, modifier: Modifier = Modifier) {
    val res = listOf(R.drawable.bus_front, R.drawable.bus_side, R.drawable.bus_views)[i % 3]
    Image(painterResource(res), null, modifier, contentScale = ContentScale.Crop)
}

@Composable
fun Logo(sz: Dp = 64.dp) {
    Canvas(Modifier.size(sz)) {
        val s = this.size.width / 64f
        drawRoundRect(Gold, Offset(6 * s, 14 * s), Size(52 * s, 30 * s), CornerRadius(9 * s))
        listOf(12f, 27f, 42f).forEach { drawRoundRect(Navy, Offset(it * s, 19 * s), Size(12 * s, 10 * s), CornerRadius(2 * s)) }
        drawCircle(Color.White, 6 * s, Offset(20 * s, 48 * s))
        drawCircle(Color.White, 6 * s, Offset(44 * s, 48 * s))
    }
}

@Composable
fun Qr(text: String, sz: Dp = 112.dp) {
    val bmp = remember(text) {
        val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 256, 256)
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        for (x in 0 until 256) for (y in 0 until 256) b.setPixel(x, y, if (m[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        b.asImageBitmap()
    }
    Image(bmp, "QR code", Modifier.size(sz).clip(RoundedCornerShape(8.dp)).background(Color.White).padding(4.dp))
}

@Composable
fun KV(k: String, v: String, bold: Boolean = true) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(k, color = muted(), fontSize = 13.sp)
        Text(v, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp)
    }
}

@Composable
fun Empty(title: String, sub: String) {
    DCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Search, null, tint = muted(), modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, fontWeight = FontWeight.Bold)
            Text(sub, color = muted(), fontSize = 12.sp)
        }
    }
}

@Composable
fun ShimmerBox(h: Dp) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-300f, 900f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "x")
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).height(h).clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(c.outline, c.surface, c.outline), Offset(x, 0f), Offset(x + 300f, 0f)))
    )
}

@Composable
fun ShimmerText(text: String, size: TextUnit) {
    val t = rememberInfiniteTransition(label = "st")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "x")
    Text(
        text,
        style = TextStyle(
            brush = Brush.linearGradient(listOf(Color.White, Gold, Color.White), Offset(x * 700f - 350f, 0f), Offset(x * 700f, 0f)),
            fontSize = size, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp
        )
    )
}

private val utcFmt get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

@Composable
fun DatePickDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val s = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton({ s.selectedDateMillis?.let { onPick(utcFmt.format(Date(it))) }; onDismiss() }) { Text("OK") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    ) { DatePicker(s) }
}

@Composable
fun DateField(label: String, value: String, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, fontSize = 12.sp, color = muted())
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp).pressable(true) { open = true }
                .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp)
        ) { Text(if (value.isEmpty()) "Select" else value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
    }
    if (open) DatePickDialog({ open = false }, onPick)
}

@Composable
fun ToastHost(vm: AppViewModel) {
    val m = vm.toast
    var last by remember { mutableStateOf("") }
    if (m != null) last = m
    LaunchedEffect(m) { if (m != null) { delay(2200); if (vm.toast == m) vm.toast = null } }
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 12.dp), Alignment.TopCenter) {
        androidx.compose.animation.AnimatedVisibility(
            visible = m != null,
            enter = androidx.compose.animation.slideInVertically { -it * 2 } + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically { -it * 2 } + androidx.compose.animation.fadeOut()
        ) {
            Text(last, Modifier.padding(horizontal = 24.dp).shadow(8.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Navy).padding(16.dp, 11.dp),
                color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}
