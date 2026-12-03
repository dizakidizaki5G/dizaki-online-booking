@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.dizaki.express.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dizaki.express.data.Data
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(vm: AppViewModel, go: (String) -> Unit) {
    val scale = remember { Animatable(0.2f) }
    val alpha = remember { Animatable(0f) }
    val zoom = remember { Animatable(1f) }
    val load = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
        launch { alpha.animateTo(1f, tween(900)) }
        launch { zoom.animateTo(1.15f, tween(5000, easing = LinearEasing)) }
        load.animateTo(1f, tween(2400, easing = FastOutSlowInEasing))
        delay(200)
        go(if (!vm.seen) "onboarding" else if (vm.user == null) "auth" else "home")
    }
    Box(Modifier.fillMaxSize().background(Navy)) {
        BusImg(0, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom.value; scaleY = zoom.value })
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy.copy(0.55f), Navy.copy(0.95f)))))
        Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value; this.alpha = alpha.value }) { Logo(84.dp) }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.graphicsLayer { this.alpha = alpha.value }) { ShimmerText("DIZAKI EXPRESS", 28.sp) }
            Spacer(Modifier.height(8.dp))
            Text("Travel Smart. Travel Safe. Travel Dizaki.", color = Gold, textAlign = TextAlign.Center, modifier = Modifier.graphicsLayer { this.alpha = alpha.value })
            Spacer(Modifier.height(36.dp))
            LinearProgressIndicator(progress = { load.value }, Modifier.width(160.dp).height(5.dp).clip(CircleShape), color = Gold, trackColor = Color.White.copy(0.2f))
        }
    }
}

private val slides = listOf(
    Triple("Book your journey easily", "Search routes across Tanzania in seconds.", 0),
    Triple("Choose your preferred seats", "Pick a window or premium seat on the seat map.", 1),
    Triple("Pay securely", "Mobile money, bank and card options.", 2),
    Triple("Get your ticket instantly", "A QR e-ticket is ready right after payment.", 0),
    Triple("Travel with confidence", "Track your trip and reach support any time.", 1)
)

@Composable
fun OnboardingScreen(vm: AppViewModel, done: () -> Unit) {
    val pager = rememberPagerState { slides.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == slides.lastIndex
    Box(Modifier.fillMaxSize().background(Navy)) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { p ->
            val off = ((pager.currentPage - p) + pager.currentPageOffsetFraction)
            Box(Modifier.fillMaxSize()) {
                BusImg(slides[p].third, Modifier.fillMaxSize().graphicsLayer { translationX = off * 260f; scaleX = 1.2f; scaleY = 1.2f })
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy.copy(0.2f), Navy.copy(0.97f)), startY = 400f)))
                Column(Modifier.align(Alignment.BottomStart).padding(28.dp, 0.dp, 28.dp, 170.dp).graphicsLayer { alpha = 1f - kotlin.math.abs(off).coerceAtMost(1f); translationX = -off * 120f }) {
                    Text(slides[p].first, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 36.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(slides[p].second, color = Color.White.copy(0.85f), fontSize = 16.sp)
                }
            }
        }
        if (!last) Text("Skip", Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(20.dp).pressable(true) { vm.finishOnboarding(); done() }, color = Color.White, fontWeight = FontWeight.SemiBold)
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(slides.size) { i ->
                    val w by animateDpAsState(if (i == pager.currentPage) 26.dp else 8.dp, spring(Spring.DampingRatioMediumBouncy), label = "dot")
                    Box(Modifier.padding(3.dp).height(8.dp).width(w).clip(CircleShape).background(if (i == pager.currentPage) Gold else Color.White.copy(0.35f)))
                }
            }
            Spacer(Modifier.height(10.dp))
            DButton(if (last) "Get started" else "Next", kind = BK.Gold) {
                if (last) { vm.finishOnboarding(); done() } else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }
        }
    }
}

@Composable
fun AuthScreen(vm: AppViewModel, onHome: () -> Unit, onOtp: () -> Unit) {
    var reg by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var pc by remember { mutableStateOf("") }
    var acc by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Navy)) {
        BusImg(1, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy.copy(0.5f), Navy.copy(0.97f)))))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(20.dp))
            Logo(56.dp)
            Text("DIZAKI EXPRESS", color = Color.White, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp, fontSize = 22.sp)
            Text("Travel Smart. Travel Safe. Travel Dizaki.", color = Gold, fontSize = 12.sp)
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.surface).padding(18.dp)) {
                Text(if (reg) "Create account" else "Welcome back", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(10.dp))
                AnimatedContent(reg, label = "authForm") { r ->
                    Column {
                        if (r) { Field("Full name", name, { name = it }); Field("Email", email, { email = it }, kb = KeyboardType.Email) }
                        Field("Phone number", phone, { phone = it }, kb = KeyboardType.Phone)
                        Field("Password", pw, { pw = it }, password = true)
                        if (r) Field("Confirm password", pc, { pc = it }, password = true)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(acc, { acc = it })
                    Text(if (reg) "I accept the Terms and Privacy Policy" else "Remember me", fontSize = 12.sp)
                }
                DButton(if (reg) "Register" else "Login") {
                    val e = if (reg) vm.register(name, email, phone, pw, pc, acc) else vm.login(phone, pw)
                    if (e != null) vm.say(e) else if (reg) onOtp() else onHome()
                }
                DButton(if (reg) "I already have an account" else "Create account", kind = BK.Ghost) { reg = !reg }
                if (!reg) Text("Forgot password?", Modifier.fillMaxWidth().padding(top = 12.dp).clickable { vm.say("Reset link sent (simulated)") }, textAlign = TextAlign.Center, color = muted(), fontSize = 13.sp)
            }
            Spacer(Modifier.height(10.dp))
            DButton("Continue as guest", kind = BK.Gold) { onHome() }
        }
    }
}

@Composable
fun OtpScreen(vm: AppViewModel, back: () -> Unit, done: () -> Unit) {
    var code by remember { mutableStateOf("") }
    Page("Verify phone", back) {
        Text("Enter the 6-digit code we sent you. Demo code: 123456", color = muted())
        Spacer(Modifier.height(12.dp))
        Field("Code", code, { code = it.take(6) }, kb = KeyboardType.Number)
        DButton("Verify") { val e = vm.verify(code); if (e != null) vm.say(e) else { vm.say("Account created"); done() } }
    }
}

@Composable
private fun CityField(label: String, value: String, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, fontSize = 12.sp, color = muted())
        Box {
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp).pressable(true) { open = true }
                    .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp)
            ) { Text(value, Modifier.weight(1f), fontWeight = FontWeight.Bold); Text("v", color = muted()) }
            DropdownMenu(open, { open = false }) { Data.CITIES.forEach { c -> DropdownMenuItem({ Text(c) }, { onPick(c); open = false }) } }
        }
    }
}

@Composable
fun HomeScreen(vm: AppViewModel, go: (String) -> Unit) {
    val sc = rememberScrollState()
    var turns by remember { mutableIntStateOf(0) }
    val rot by animateFloatAsState(turns * 180f, spring(Spring.DampingRatioMediumBouncy), label = "swap")
    fun search() { val e = vm.validateSearch(); if (e != null) vm.say(e) else { vm.startSearch(); go("results") } }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(sc)) {
        Box(Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))) {
            BusImg(1, Modifier.fillMaxSize().graphicsLayer { translationY = sc.value * 0.4f; scaleX = 1.1f; scaleY = 1.1f })
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy.copy(0.7f), Navy.copy(0.25f), Navy.copy(0.9f)))))
            Row(Modifier.statusBarsPadding().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text((if (vm.sw) "Habari, " else "Hello, ") + (vm.user?.name?.substringBefore(' ') ?: "Guest"), color = Color.White.copy(0.85f), fontSize = 13.sp)
                    Text("DIZAKI EXPRESS", color = Gold, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                }
                IconBtn(Icons.Rounded.Notifications) { go("notifs") }
                Spacer(Modifier.width(8.dp))
                IconBtn(Icons.Rounded.Person) { go("profile") }
            }
            Text("Where to next?", Modifier.align(Alignment.BottomStart).padding(20.dp, 0.dp, 20.dp, 70.dp), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        }
        Column(Modifier.offset(y = (-52).dp).padding(horizontal = 16.dp)) {
            DCard(Modifier.staggerIn(0)) {
                CityField("From", vm.from, Modifier.fillMaxWidth()) { vm.from = it }
                Box(Modifier.fillMaxWidth(), Alignment.Center) {
                    Box(Modifier.size(38.dp).pressable(true) { val t = vm.from; vm.from = vm.to; vm.to = t; turns++ }.clip(CircleShape).background(Gold), Alignment.Center) {
                        Icon(Icons.Rounded.SwapVert, "Swap", tint = Navy, modifier = Modifier.rotate(rot))
                    }
                }
                CityField("To", vm.to, Modifier.fillMaxWidth()) { vm.to = it }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DateField("Departure", vm.date, Modifier.weight(1f)) { vm.date = it }
                    DateField("Return (optional)", vm.ret, Modifier.weight(1f)) { vm.ret = it }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Passengers", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text("-", Modifier.pressable(true) { if (vm.pax > 1) vm.pax-- }.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp, 6.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${vm.pax}", Modifier.padding(horizontal = 16.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("+", Modifier.pressable(true) { if (vm.pax < 5) vm.pax++ }.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp, 6.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                DButton("Search buses") { search() }
            }
            val banners = listOf("Early booking" to "15% off with EARLY15", "Weekend offer" to "10% off with DIZAKI10", "New route" to "Dar es Salaam to Mbeya daily", "Holiday promo" to "Book December trips now")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(banners.withIndex().toList()) { (i, b) ->
                    Column(
                        Modifier.width(240.dp).clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(if (i % 2 == 0) listOf(Navy, Blue) else listOf(Color(0xFF7A5A14), Gold))).padding(16.dp)
                    ) { Text(b.first, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp); Text(b.second, color = Color.White.copy(0.9f), fontSize = 13.sp) }
                }
            }
            Text("Popular routes", Modifier.padding(top = 18.dp, bottom = 8.dp), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            val routes = listOf("Dar es Salaam" to "Dodoma", "Dar es Salaam" to "Arusha", "Dar es Salaam" to "Mwanza", "Dar es Salaam" to "Mbeya", "Dar es Salaam" to "Morogoro", "Dodoma" to "Dar es Salaam", "Arusha" to "Dar es Salaam")
            LazyRow { items(routes) { r -> Chip("${r.first} → ${r.second}") { vm.from = r.first; vm.to = r.second; search() } } }
            if (vm.hist.isNotEmpty()) {
                Text("Recent searches", Modifier.padding(top = 10.dp, bottom = 8.dp), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                LazyRow { items(vm.hist.toList()) { r -> Chip("${r.first} → ${r.second}") { vm.from = r.first; vm.to = r.second; search() } } }
            }
            Text("Recommended", Modifier.padding(top = 10.dp, bottom = 8.dp), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            DCard(onClick = { vm.from = "Dar es Salaam"; vm.to = "Dodoma"; search() }) {
                Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp))) { BusImg(2, Modifier.fillMaxSize()) }
                Spacer(Modifier.height(8.dp))
                Text("Dizaki Royal to Dodoma", fontWeight = FontWeight.Bold)
                Text("06:00 daily, from ${Data.tzs(Data.price(Data.BUSES[0], "Dar es Salaam", "Dodoma"))}", color = muted(), fontSize = 12.sp)
            }
        }
    }
}
