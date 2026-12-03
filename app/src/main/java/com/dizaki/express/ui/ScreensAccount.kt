@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.dizaki.express.ui

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dizaki.express.data.*
import kotlinx.coroutines.delay

@Composable
private fun TripCard(t: Trip, i: Int, onClick: () -> Unit) {
    DCard(Modifier.staggerIn(i), onClick) {
        Box(Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(14.dp))) {
            BusImg(t.busId - 1, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Navy.copy(0.85f), Color.Transparent))))
            Text("${t.from} → ${t.to}", Modifier.align(Alignment.CenterStart).padding(14.dp), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("${t.date} · ${Data.clock(t.bus.dep.toDouble())} · ${t.bus.name}", fontSize = 12.sp)
                Text("Seat ${t.seats.joinToString(", ")} · ${t.ref}", color = muted(), fontSize = 12.sp)
            }
            when (t.status) { "Upcoming" -> Tag("Upcoming"); "Cancelled" -> ErrTag("Cancelled"); else -> OkTag("Completed") }
        }
    }
}

@Composable
fun TripsScreen(vm: AppViewModel, open: () -> Unit) {
    var tab by remember { mutableStateOf("Upcoming") }
    Page("My trips") {
        Row { listOf("Upcoming", "Completed", "Cancelled").forEach { Chip(it, tab == it) { tab = it } } }
        AnimatedContent(tab, label = "tripTab") { tb ->
            Column {
                val l = vm.trips.filter { it.status == tb }
                if (l.isEmpty()) Empty("No ${tb.lowercase()} trips", "Your bookings will show up here.")
                l.forEachIndexed { i, t -> TripCard(t, i) { vm.curRef = t.ref; open() } }
            }
        }
    }
}

@Composable
fun TicketsScreen(vm: AppViewModel, open: () -> Unit) {
    Page("Tickets") {
        val l = vm.trips.filter { it.status == "Upcoming" }
        if (l.isEmpty()) Empty("No active tickets", "Book a trip to get your first e-ticket.")
        l.forEachIndexed { i, t -> TripCard(t, i) { vm.curRef = t.ref; open() } }
    }
}

@Composable
fun TripScreen(vm: AppViewModel, back: () -> Unit, ticket: () -> Unit, track: () -> Unit, support: () -> Unit) {
    val t = vm.cur ?: return
    var cancel by remember { mutableStateOf(false) }
    var res by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    Page("Booking ${t.ref}", back) {
        DCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${t.from} → ${t.to}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                when (t.status) { "Upcoming" -> Tag("Upcoming"); "Cancelled" -> ErrTag("Cancelled"); else -> OkTag("Completed") }
            }
            Spacer(Modifier.height(6.dp))
            KV("Date", t.date); KV("Departure", Data.clock(t.bus.dep.toDouble())); KV("Bus", t.bus.name)
            KV("Seats", t.seats.joinToString(", ")); KV("Paid", Data.tzs(t.paid)); KV("Boarding", t.board); KV("Drop-off", t.drop)
        }
        if (t.status == "Cancelled") DCard {
            Text("Refund status", fontWeight = FontWeight.Bold)
            Text(if (t.refund > 0) "Refund of ${Data.tzs(t.refund)} is being processed (simulated)." else "No refund for this booking.", color = muted(), fontSize = 13.sp)
        }
        DButton("View ticket") { ticket() }
        if (t.status == "Upcoming") {
            DButton("Track bus (simulated)", kind = BK.Ghost) { track() }
            DButton("Reschedule", kind = BK.Ghost) { if (vm.hoursLeft(t) < 2) vm.say("Rescheduling closes 2 hours before departure") else if (t.resched) vm.say("Already rescheduled once") else res = true }
            DButton("Cancel booking", kind = BK.Red) { if (vm.hoursLeft(t) < 2) vm.say("Cancellation closes 2 hours before departure") else cancel = true }
        }
        DButton("Share booking", kind = BK.Ghost) {
            val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Dizaki Express ${t.ref}: ${t.from} to ${t.to}, ${t.date}") }
            ctx.startActivity(Intent.createChooser(i, "Share booking"))
        }
        DButton("Contact support", kind = BK.Ghost) { support() }
    }
    if (cancel) Confirm("Cancel this booking? You will get an 80% refund.", "Cancel booking", { cancel = false; vm.cancel(t) }, { cancel = false })
    if (res) DatePickDialog({ res = false }) { vm.reschedule(t, it) }
}

@Composable
fun TrackScreen(vm: AppViewModel, back: () -> Unit) {
    val t = vm.cur ?: return
    var prog by remember { mutableIntStateOf(35) }
    LaunchedEffect(Unit) { while (prog < 98) { delay(1500); prog += 3 } }
    val ap by animateFloatAsState(prog / 100f, tween(900), label = "prog")
    val stops = listOf(t.from, "Chalinze", "Morogoro", "Dumila", t.to)
    Page("Bus tracking", back) {
        GoldTag("Simulated tracking, not live GPS")
        Spacer(Modifier.height(10.dp))
        DCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(t.bus.name, fontWeight = FontWeight.Bold); OkTag("On time") }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 30.dp, bottom = 8.dp)) {
                Text("🚌", Modifier.offset(x = maxWidth * ap - 14.dp, y = (-26).dp), fontSize = 22.sp)
                LinearProgressIndicator(progress = { ap }, Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = Gold, trackColor = MaterialTheme.colorScheme.outline)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(t.from, color = muted(), fontSize = 12.sp); Text("$prog%", fontSize = 12.sp); Text(t.to, color = muted(), fontSize = 12.sp) }
            Text("Now near ${stops[(prog / 25).coerceAtMost(4)]} · ETA ${Data.clock(t.bus.dep + Data.hrs(t.from, t.to))}", Modifier.padding(top = 10.dp), fontWeight = FontWeight.SemiBold)
        }
        DCard {
            stops.forEachIndexed { i, s ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(if (prog >= i * 25) Gold else MaterialTheme.colorScheme.outline))
                    Spacer(Modifier.width(12.dp)); Text(s)
                }
            }
        }
    }
}

@Composable
fun NotifScreen(vm: AppViewModel) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DHeader("Notifications", null)
        if (vm.notifs.isEmpty()) Column(Modifier.padding(16.dp)) { Empty("All caught up", "New alerts about your trips appear here.") }
        else {
            Row(Modifier.padding(16.dp, 12.dp, 16.dp, 0.dp)) { Chip("Mark all read") { vm.markAllRead() }; Chip("Clear all") { vm.clearNotifs() } }
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                items(vm.notifs.toList(), key = { it.id }) { n ->
                    DCard(Modifier.animateItem(), border = if (n.read) null else Gold) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(n.title, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            Icon(Icons.Rounded.Delete, "Delete", Modifier.clickable { vm.deleteNotif(n.id) }, tint = muted())
                        }
                        Text(n.msg, color = muted(), fontSize = 13.sp)
                        if (!n.read) Text("Mark read", Modifier.padding(top = 6.dp).clickable { vm.markRead(n.id) }, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(vm: AppViewModel, auth: () -> Unit, support: () -> Unit) {
    val u = vm.user
    var about by remember { mutableStateOf(false) }
    var out by remember { mutableStateOf(false) }
    val tier = if (vm.pts >= 1000) "Gold" else if (vm.pts >= 300) "Silver" else "Bronze"
    val prog by animateFloatAsState((vm.pts / 1000f).coerceAtMost(1f), tween(800), label = "pts")
    Page("Profile") {
        DCard(Modifier.staggerIn(0)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(Navy), Alignment.Center) { Text((u?.name ?: "Guest").take(1), color = Gold, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(8.dp))
                Text(u?.name ?: "Guest", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("${u?.phone ?: "-"} · ${u?.email ?: "-"}", color = muted(), fontSize = 12.sp)
                if (u == null) DButton("Create account") { auth() }
            }
        }
        DCard(Modifier.staggerIn(1)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("$tier member", fontWeight = FontWeight.Bold); Text("${vm.pts} pts", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            LinearProgressIndicator(progress = { prog }, Modifier.fillMaxWidth().padding(vertical = 8.dp).height(8.dp).clip(CircleShape), color = Gold, trackColor = MaterialTheme.colorScheme.outline)
            Text("Earn 1 point per TZS 1,000. Redeem 500 points for a TZS 5,000 voucher.", color = muted(), fontSize = 12.sp)
            DButton("Redeem voucher", kind = BK.Gold) { vm.redeem() }
        }
        DCard(Modifier.staggerIn(2)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text("Language", Modifier.weight(1f)); Chip(if (vm.sw) "Kiswahili" else "English") { vm.toggleLang() } }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text("Dark mode", Modifier.weight(1f)); Switch(vm.dark, { vm.toggleDark() }) }
        }
        DButton("Help and support", kind = BK.Ghost) { support() }
        DButton("About, terms and privacy", kind = BK.Ghost) { about = true }
        DButton("Logout", kind = BK.Red) { out = true }
    }
    if (about) AlertDialog({ about = false }, confirmButton = { TextButton({ about = false }) { Text("OK") } }, text = { Text("Dizaki Express v1.0\nTerms and Privacy Policy placeholders. Replace with official documents.") })
    if (out) Confirm("Log out of Dizaki Express?", "Logout", { out = false; vm.logout(); auth() }, { out = false })
}

@Composable
fun SupportScreen(vm: AppViewModel, back: () -> Unit) {
    var cat by remember { mutableStateOf("Booking problem") }
    var ref by remember { mutableStateOf(vm.curRef) }
    var subj by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var open by remember { mutableIntStateOf(-1) }
    val faqs = listOf(
        "How do refunds work?" to "Cancel 2+ hours before departure for an 80% refund.",
        "Lost luggage?" to "Report it here with your booking reference.",
        "Payment problem?" to "Send the transaction reference in a report."
    )
    Page("Support", back) {
        DCard {
            Text("Contact", fontWeight = FontWeight.Bold)
            Text("Phone +255 700 000 000\nWhatsApp +255 700 000 000\nsupport@dizakiexpress.example\n(placeholder details)", color = muted(), fontSize = 13.sp)
        }
        DCard {
            Text("FAQ", fontWeight = FontWeight.Bold)
            faqs.forEachIndexed { i, f ->
                Text(f.first, Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i }.padding(vertical = 8.dp), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                AnimatedVisibility(open == i) { Text(f.second, color = muted(), fontSize = 13.sp) }
            }
        }
        DCard {
            Text("Report a problem", fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                listOf("Booking problem", "Payment problem", "Refund question", "Lost luggage").forEach { Chip(it, cat == it) { cat = it } }
            }
            Field("Booking reference", ref, { ref = it })
            Field("Subject", subj, { subj = it })
            OutlinedTextField(desc, { desc = it }, Modifier.fillMaxWidth().height(110.dp), label = { Text("Description") }, shape = RoundedCornerShape(14.dp))
            DButton("Send report") { if (subj.length < 3 || desc.length < 5) vm.say("Add a subject and description") else { vm.say("Report sent (simulated)"); back() } }
        }
    }
}
