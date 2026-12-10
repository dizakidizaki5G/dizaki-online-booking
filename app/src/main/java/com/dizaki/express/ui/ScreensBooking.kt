@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.dizaki.express.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dizaki.express.data.*
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun ResultsScreen(vm: AppViewModel, back: () -> Unit, open: () -> Unit) {
    var sort by remember { mutableStateOf("price") }
    var flt by remember { mutableStateOf("") }
    val list = Data.BUSES.filter { (flt != "Luxury" || it.cls == "Luxury") && (flt != "Wifi" || it.wifi) }
        .sortedBy { b ->
            when (sort) {
                "price" -> Data.price(b, vm.from, vm.to).toDouble()
                "early" -> b.dep.toDouble()
                "late" -> -b.dep.toDouble()
                else -> Data.hrs(vm.from, vm.to)
            }
        }
    Page("${vm.from} → ${vm.to}", back) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${vm.date} · ${vm.pax} passenger${if (vm.pax > 1) "s" else ""}", color = muted(), fontSize = 13.sp)
            Text("Modify search", Modifier.clickable { back() }, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Chip("Lowest price", sort == "price") { sort = "price" }
            Chip("Earliest", sort == "early") { sort = "early" }
            Chip("Latest", sort == "late") { sort = "late" }
            Chip("Fastest", sort == "fast") { sort = "fast" }
            Chip("Luxury", flt == "Luxury") { flt = if (flt == "Luxury") "" else "Luxury" }
            Chip("Wi-Fi", flt == "Wifi") { flt = if (flt == "Wifi") "" else "Wifi" }
            if (flt.isNotEmpty()) Chip("Clear filters") { flt = "" }
        }
        Spacer(Modifier.height(6.dp))
        if (vm.loading) repeat(3) { ShimmerBox(200.dp) }
        else if (list.isEmpty()) {
            Empty("No buses available", "Try another filter or date.")
            DButton("Clear filters") { flt = "" }
        } else list.forEachIndexed { i, b ->
            val p = Data.price(b, vm.from, vm.to)
            val d = Data.hrs(vm.from, vm.to)
            val left = 40 - Data.occupied(b, vm.date).size
            DCard(Modifier.staggerIn(i), onClick = { vm.busId = b.id; open() }) {
                Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(14.dp))) {
                    BusImg(b.id, Modifier.fillMaxSize())
                    Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { GoldTag(b.cls) }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(b.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("★ ${b.rate}", color = Color(0xFF9A7618), fontWeight = FontWeight.Bold)
                }
                Text("${b.reg} · ${b.model}", color = muted(), fontSize = 12.sp)
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column { Text(Data.clock(b.dep.toDouble()), fontSize = 20.sp, fontWeight = FontWeight.Bold); Text(vm.from, color = muted(), fontSize = 11.sp) }
                    Text("${d}h ━▶", color = muted(), fontSize = 12.sp)
                    Column(horizontalAlignment = Alignment.End) { Text(Data.clock(b.dep + d), fontSize = 20.sp, fontWeight = FontWeight.Bold); Text(vm.to, color = muted(), fontSize = 11.sp) }
                }
                Text("AC · USB charging" + (if (b.wifi) " · Wi-Fi" else "") + " · 2 bags", color = muted(), fontSize = 12.sp)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    if (left < 8) ErrTag("$left seats left") else OkTag("$left seats left")
                    Text(Data.tzs(p), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun DetailsScreen(vm: AppViewModel, back: () -> Unit, next: () -> Unit) {
    val b = vm.bus
    val d = Data.hrs(vm.from, vm.to)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))) {
            BusImg(b.id - 1, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy.copy(0.4f), Color.Transparent, Navy.copy(0.92f)))))
            Box(Modifier.statusBarsPadding().padding(16.dp)) { IconBtn(Icons.AutoMirrored.Rounded.ArrowBack, back) }
            Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                Text(b.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text("${b.reg} · ${b.cls} · ${b.model}", color = Color.White.copy(0.85f), fontSize = 13.sp)
            }
        }
        Column(Modifier.padding(16.dp)) {
            DCard(Modifier.staggerIn(0)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${Data.clock(b.dep.toDouble())} → ${Data.clock(b.dep + d)}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("${d}h", color = muted())
                }
                Text("${vm.from} to ${vm.to} · ${vm.date}", color = muted(), fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                listOf(vm.from, "Rest stop (45 min)", vm.to).forEachIndexed { i, s ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                        Box(Modifier.size(11.dp).clip(CircleShape).background(if (i == 1) MaterialTheme.colorScheme.outline else Gold))
                        Spacer(Modifier.width(10.dp)); Text(s, fontSize = 13.sp)
                    }
                }
            }
            DCard(Modifier.staggerIn(1)) {
                Text("Amenities", fontWeight = FontWeight.Bold)
                Text("Air conditioning, USB charging${if (b.wifi) ", free Wi-Fi" else ""}, 2 bags of 20 kg and 1 hand bag.", color = muted(), fontSize = 13.sp)
            }
            DCard(Modifier.staggerIn(2)) {
                Text("Policies", fontWeight = FontWeight.Bold)
                Text("Cancel up to 2 hours before departure for an 80% refund. Reschedule once, free, up to 2 hours before. Be at the terminal 30 minutes early. No smoking on board.", color = muted(), fontSize = 13.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Per passenger", color = muted()); Text(Data.tzs(Data.price(b, vm.from, vm.to)), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            DButton("Select seats") { vm.seats.clear(); next() }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun SeatBtn(id: String, st: Int, modifier: Modifier, onClick: () -> Unit) {
    // st: 0 free, 1 premium, 2 selected, 3 occupied, 4 reserved
    val grey = Color(0xFF9AA3B8)
    val back by animateColorAsState(when (st) { 2 -> Navy; 3 -> grey; 4 -> Err.copy(0.4f); 1 -> Gold.copy(0.7f); else -> Blue.copy(0.28f) }, tween(250), label = "back")
    val cush by animateColorAsState(when (st) { 2 -> Blue; 3 -> Color(0xFFB9C0D0); 4 -> Err.copy(0.2f); 1 -> Gold.copy(0.35f); else -> Blue.copy(0.12f) }, tween(250), label = "cush")
    val edge = when (st) { 2 -> Gold; 3 -> grey; 4 -> Err; 1 -> Gold; else -> Blue }
    val sc by animateFloatAsState(if (st == 2) 1.12f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "z")
    Box(modifier.aspectRatio(0.92f).scale(sc).pressable(st != 3, onClick), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val arm = edge.copy(0.55f)
            drawRoundRect(arm, Offset(0f, h * 0.36f), Size(w * 0.14f, h * 0.5f), CornerRadius(w * 0.07f))
            drawRoundRect(arm, Offset(w * 0.86f, h * 0.36f), Size(w * 0.14f, h * 0.5f), CornerRadius(w * 0.07f))
            drawRoundRect(cush, Offset(w * 0.12f, h * 0.5f), Size(w * 0.76f, h * 0.5f), CornerRadius(w * 0.16f))
            drawRoundRect(edge, Offset(w * 0.12f, h * 0.5f), Size(w * 0.76f, h * 0.5f), CornerRadius(w * 0.16f), style = Stroke(w * 0.035f))
            drawRoundRect(back, Offset(w * 0.1f, 0f), Size(w * 0.8f, h * 0.56f), CornerRadius(w * 0.2f))
            drawRoundRect(edge, Offset(w * 0.1f, 0f), Size(w * 0.8f, h * 0.56f), CornerRadius(w * 0.2f), style = Stroke(w * 0.035f))
            drawRoundRect(Color.White.copy(if (st == 3) 0.25f else 0.45f), Offset(w * 0.3f, h * 0.05f), Size(w * 0.4f, h * 0.09f), CornerRadius(w * 0.05f))
        }
        Text(
            if (st == 3) "✕" else id, Modifier.offset(y = (-2).dp), fontSize = 10.sp, fontWeight = FontWeight.Bold,
            color = if (st == 2 || st == 3) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun Legend(label: String, fill: Color, edge: Color) {
    Row(Modifier.padding(end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(fill).border(1.5.dp, edge, RoundedCornerShape(4.dp)))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 11.sp, color = muted())
    }
}

@Composable
fun SeatsScreen(vm: AppViewModel, back: () -> Unit, next: () -> Unit) {
    val occ = Data.occupied(vm.bus, vm.date)
    val t = vm.totals
    val total by animateIntAsState(t.base, tween(400), label = "tot")
    val prog by animateFloatAsState(vm.seats.size / vm.pax.toFloat(), tween(400), label = "prog")
    val haptic = LocalHapticFeedback.current
    val frame = RoundedCornerShape(44.dp, 44.dp, 20.dp, 20.dp)
    Page("Choose seats", back) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(vm.bus.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("${vm.seats.size} of ${vm.pax} seat${if (vm.pax > 1) "s" else ""} selected", color = muted(), fontSize = 12.sp)
            }
            LinearProgressIndicator({ prog }, Modifier.width(90.dp).height(8.dp).clip(CircleShape), color = Gold, trackColor = MaterialTheme.colorScheme.outline)
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(frame).background(MaterialTheme.colorScheme.surface).border(3.dp, Blue.copy(0.35f), frame)) {
            Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Navy, Color(0xFF17399A)))).padding(22.dp, 14.dp)) {
                Text("▲ FRONT", Modifier.align(Alignment.CenterStart), color = Color.White.copy(0.85f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                    Text("Driver", color = Color.White.copy(0.75f), fontSize = 11.sp)
                    Spacer(Modifier.width(6.dp))
                    Canvas(Modifier.size(26.dp)) {
                        val c = center
                        val r = size.minDimension / 2 - 3f
                        drawCircle(Gold, r, c, style = Stroke(5f))
                        drawLine(Gold, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 5f)
                        drawLine(Gold, c, Offset(c.x, c.y + r), 5f)
                    }
                }
            }
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    listOf("A", "B", "", "C", "D").forEach { c ->
                        Text(c, Modifier.weight(if (c.isEmpty()) 0.7f else 1f), textAlign = TextAlign.Center, color = muted(), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                for (r in 1..10) Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("A", "B", "-", "C", "D").forEach { c ->
                        if (c == "-") Box(Modifier.weight(0.7f), Alignment.Center) { Text("$r", fontSize = 10.sp, color = muted()) }
                        else {
                            val id = "$r$c"
                            val st = when { id in occ -> 3; id == "9D" -> 4; id in vm.seats -> 2; r <= 2 -> 1; else -> 0 }
                            SeatBtn(id, st, Modifier.weight(1f).padding(3.dp)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.toggleSeat(id)
                            }
                        }
                    }
                }
                Text("REAR", Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center, color = muted(), fontSize = 10.sp, letterSpacing = 2.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Legend("Available", Blue.copy(0.28f), Blue); Legend("Selected", Navy, Gold); Legend("Occupied", Color(0xFF9AA3B8), Color(0xFF9AA3B8))
            Legend("Premium +TZS 5,000", Gold.copy(0.7f), Gold); Legend("Reserved", Err.copy(0.4f), Err)
        }
        Spacer(Modifier.height(8.dp))
        DCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (vm.seats.isEmpty()) Text("No seats yet", color = muted(), fontSize = 13.sp)
                    vm.seats.forEach { Tag(it, Navy, Gold) }
                }
                Text(Data.tzs(total), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            }
        }
        DButton("Confirm seats") { if (vm.seats.size != vm.pax) vm.say("Select exactly ${vm.pax} seat(s)") else next() }
    }
}

@Composable
fun PaxScreen(vm: AppViewModel, back: () -> Unit, next: () -> Unit) {
    val n = vm.seats.size
    val names = remember { mutableStateListOf(*Array(n) { vm.paxs.getOrNull(it)?.name ?: "" }) }
    val phones = remember { mutableStateListOf(*Array(n) { vm.paxs.getOrNull(it)?.phone ?: "" }) }
    val emails = remember { mutableStateListOf(*Array(n) { vm.paxs.getOrNull(it)?.email ?: "" }) }
    Page("Passenger details", back) {
        for (i in 0 until n) DCard(Modifier.staggerIn(i)) {
            Text("Passenger ${i + 1} · Seat ${vm.seats[i]}", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Field("Full name", names[i], { names[i] = it })
            Field("Phone", phones[i], { phones[i] = it }, kb = KeyboardType.Phone)
            Field("Email (optional)", emails[i], { emails[i] = it }, kb = KeyboardType.Email)
        }
        DButton("Continue") {
            val err = (0 until n).firstNotNullOfOrNull { i ->
                when {
                    names[i].trim().length < 3 -> "Enter name for passenger ${i + 1}"
                    !PHONE.matches(phones[i].replace(" ", "")) -> "Invalid phone for passenger ${i + 1}"
                    else -> null
                }
            }
            if (err != null) vm.say(err) else {
                vm.paxs.clear(); (0 until n).forEach { vm.paxs.add(Pax(names[it].trim(), phones[it], emails[it])) }
                next()
            }
        }
    }
}

@Composable
private fun PointCard(name: String, sub: String, sel: Boolean, onClick: () -> Unit) {
    val c by animateColorAsState(if (sel) Blue else Color.Transparent, label = "pt")
    DCard(onClick = onClick, border = if (sel) c else null) {
        Text(name, fontWeight = FontWeight.Bold)
        Text(sub, color = muted(), fontSize = 12.sp)
    }
}

@Composable
fun PointsScreen(vm: AppViewModel, back: () -> Unit, next: () -> Unit) {
    Page("Boarding and drop-off", back) {
        Text("Boarding point", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
        Data.BOARD.forEach { p -> PointCard(p, "${vm.from} · Report 30 min before ${Data.clock(vm.bus.dep.toDouble())}", vm.board == p) { vm.board = p } }
        Text("Drop-off point", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(vertical = 8.dp))
        (Data.DROP[vm.to] ?: emptyList()).forEach { p -> PointCard(p, "${vm.to} · Arrival about ${Data.clock(vm.bus.dep + Data.hrs(vm.from, vm.to))}", vm.drop == p) { vm.drop = p } }
        DButton("Review booking") { if (vm.board.isEmpty() || vm.drop.isEmpty()) vm.say("Choose both points") else next() }
    }
}

@Composable
fun SummaryScreen(vm: AppViewModel, back: () -> Unit, backTo: (String) -> Unit, pay: () -> Unit) {
    val t = vm.totals
    var code by remember { mutableStateOf(vm.promo ?: "") }
    var datePick by remember { mutableStateOf(false) }
    val total by animateIntAsState(t.total, tween(600), label = "total")
    Page("Booking summary", back) {
        DCard(Modifier.staggerIn(0)) {
            Text("${vm.from} → ${vm.to}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text("${vm.date} · ${Data.clock(vm.bus.dep.toDouble())} - ${Data.clock(vm.bus.dep + Data.hrs(vm.from, vm.to))} · ${vm.bus.name} (${vm.bus.cls})", color = muted(), fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            vm.paxs.forEachIndexed { i, p -> KV(p.name, "Seat ${vm.seats.getOrElse(i) { "-" }}") }
            Text("${vm.paxs.firstOrNull()?.phone ?: ""}\nBoarding: ${vm.board}\nDrop-off: ${vm.drop}", color = muted(), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp)) {
                Chip("Edit seats") { backTo("seats") }
                Chip("Edit passengers") { backTo("pax") }
                Chip("Edit points") { backTo("points") }
                Chip("Edit date") { datePick = true }
            }
        }
        DCard(Modifier.staggerIn(1)) {
            Text("Promo code", fontSize = 12.sp, color = muted())
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(code, { code = it }, Modifier.weight(1f), singleLine = true, placeholder = { Text("DIZAKI10") }, shape = RoundedCornerShape(12.dp), enabled = vm.promo == null)
                Spacer(Modifier.width(8.dp))
                Chip(if (vm.promo != null) "Remove" else "Apply") { vm.applyPromo(code); if (vm.promo == null) code = "" }
            }
        }
        DCard(Modifier.staggerIn(2)) {
            KV("Tickets (${vm.seats.size})", Data.tzs(t.base), false)
            KV("Booking fee", Data.tzs(t.fee), false)
            KV("Discount${vm.promo?.let { " $it" } ?: ""}", "-" + Data.tzs(t.disc), false)
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Total", fontWeight = FontWeight.Bold); Text(Data.tzs(total), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(vm.agree, { vm.agree = it })
            Text("I confirm that my booking details are correct.", fontSize = 13.sp)
        }
        DButton("Continue to payment", kind = BK.Gold, enabled = vm.agree && vm.seats.isNotEmpty()) { vm.payState = "idle"; pay() }
    }
    if (datePick) DatePickDialog({ datePick = false }) { d ->
        if (d < today()) vm.say("Pick a future date") else if (d != vm.date) { vm.date = d; vm.seats.clear(); vm.say("Date changed, choose seats again"); backTo("seats") }
    }
}

@Composable
fun PayScreen(vm: AppViewModel, back: () -> Unit, success: () -> Unit) {
    var net by remember { mutableStateOf("M-Pesa") }
    var phone by remember { mutableStateOf("") }
    LaunchedEffect(vm.payState) { if (vm.payState == "success") { vm.payState = "idle"; success() } }
    val total = vm.totals.total
    Box(Modifier.fillMaxSize()) {
        Page("Payment", back) {
            DCard {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Amount payable", color = muted(), fontSize = 12.sp)
                    Text(Data.tzs(total), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                listOf("M-Pesa", "Airtel Money", "Tigo Pesa", "HaloPesa", "Bank", "Card").forEach { n -> Chip(n, net == n) { net = n; if (vm.payState == "failed") vm.payState = "idle" } }
            }
            AnimatedVisibility(vm.payState == "failed") {
                DCard(border = Err) { Text("Payment failed", color = Err, fontWeight = FontWeight.Bold); Text("The request was declined. Check the number and try again.", fontSize = 13.sp) }
            }
            Spacer(Modifier.height(6.dp))
            Field(if (net == "Card") "Card number (demo only)" else if (net == "Bank") "Account reference" else "Mobile number", phone, { phone = it }, kb = KeyboardType.Phone)
            Text("This is a simulated payment. No money is charged. Numbers ending in 0 simulate a failure.", color = muted(), fontSize = 12.sp)
            DButton("Pay ${Data.tzs(total)}") { vm.pay(net, phone) }
            DButton("Cancel payment", kind = BK.Ghost) { back() }
        }
        AnimatedVisibility(vm.payState == "processing", enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
            val t = rememberInfiniteTransition(label = "spin")
            val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "r")
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clickable(enabled = false) {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.size(64.dp).graphicsLayer { rotationZ = rot }, color = Gold, strokeWidth = 6.dp)
                Spacer(Modifier.height(20.dp))
                Text("Awaiting $net confirmation…", fontWeight = FontWeight.Bold)
                Text("Simulated request. Please wait.", color = muted(), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun SuccessScreen(vm: AppViewModel, ticket: () -> Unit, home: () -> Unit) {
    val t = vm.cur ?: return
    val pop = remember { Animatable(0f) }
    val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
        fall.animateTo(1f, tween(2800, easing = LinearEasing))
    }
    val parts = remember { List(46) { floatArrayOf(Random.nextFloat(), Random.nextFloat() * 0.5f, Random.nextFloat() * 2 - 1) } }
    val colors = listOf(Gold, Blue, Ok, Color.White)
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(30.dp))
            Box(Modifier.size(100.dp).scale(pop.value).clip(CircleShape).background(Ok), Alignment.Center) { Text("✔", color = Color.White, fontSize = 48.sp) }
            Spacer(Modifier.height(16.dp))
            Text("Payment successful", color = Ok, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text("Simulated payment confirmed", color = muted(), fontSize = 13.sp)
            Spacer(Modifier.height(18.dp))
            DCard {
                KV("Amount", Data.tzs(t.paid)); KV("Booking ref", t.ref); KV("Transaction", t.tx); KV("Date", t.at)
            }
            DButton("View ticket") { ticket() }
            DButton("Back to home", kind = BK.Ghost) { home() }
        }
        Canvas(Modifier.fillMaxSize()) {
            parts.forEachIndexed { i, p ->
                val prog = (fall.value * 1.3f - p[1]).coerceIn(0f, 1f)
                if (prog > 0f && prog < 1f) drawRect(colors[i % 4], Offset(p[0] * size.width + p[2] * 90f * prog, prog * size.height), Size(10f, 18f))
            }
        }
    }
}

@Composable
fun TicketScreen(vm: AppViewModel, back: () -> Unit, home: () -> Unit) {
    val t = vm.cur ?: return
    val rot = remember { Animatable(-28f) }
    LaunchedEffect(Unit) { rot.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    val ctx = LocalContext.current
    val shape = RoundedCornerShape(24.dp)
    val line = MaterialTheme.colorScheme.outline
    Page("E-ticket", back) {
        Column(
            Modifier.graphicsLayer { rotationX = rot.value; cameraDistance = 14f * density }.fillMaxWidth()
                .clip(shape).background(MaterialTheme.colorScheme.surface).border(1.dp, line, shape)
        ) {
            Box(Modifier.fillMaxWidth()) {
                BusImg(2, Modifier.matchParentSize())
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Navy.copy(0.78f), Navy.copy(0.95f)))))
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("DIZAKI EXPRESS", color = Gold, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                        if (t.status == "Cancelled") ErrTag("Cancelled") else OkTag("Paid")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("${t.from} → ${t.to}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${t.date} · ${Data.clock(t.bus.dep.toDouble())} - ${Data.clock(t.bus.dep + Data.hrs(t.from, t.to))}", color = Color.White.copy(0.85f), fontSize = 13.sp)
                }
            }
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text("Passenger", color = muted(), fontSize = 11.sp); Text(t.paxs.firstOrNull()?.name ?: "", fontWeight = FontWeight.Bold) }
                    Column { Text("Seat", color = muted(), fontSize = 11.sp); Text(t.seats.joinToString(", "), fontWeight = FontWeight.Bold) }
                    Column { Text("Class", color = muted(), fontSize = 11.sp); Text(t.bus.cls, fontWeight = FontWeight.Bold) }
                }
                Text("${t.bus.name} · ${t.bus.reg}\nBoard: ${t.board}\nDrop: ${t.drop}\nPhone: ${t.paxs.firstOrNull()?.phone ?: ""}", color = muted(), fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            }
            Canvas(Modifier.fillMaxWidth().height(2.dp).padding(horizontal = 14.dp)) {
                drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f)))
            }
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Booking ref", color = muted(), fontSize = 11.sp)
                    Text(t.ref, fontWeight = FontWeight.ExtraBold)
                    Text("Ticket ${t.ref.replace("DZK", "TKT")}", color = muted(), fontSize = 11.sp)
                    Text("Paid ${Data.tzs(t.paid)}", color = muted(), fontSize = 11.sp)
                }
                Qr(qrPayload(t))
            }
        }
        Spacer(Modifier.height(8.dp))
        DButton("Share ticket") {
            shareTicket(ctx, t)
        }
        DButton("Save ticket", kind = BK.Ghost) { vm.say("Ticket saved in My Trips") }
        DButton("Back to home", kind = BK.Gold) { home() }
    }
}
