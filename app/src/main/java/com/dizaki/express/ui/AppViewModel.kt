package com.dizaki.express.ui

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dizaki.express.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

data class Totals(val base: Int, val fee: Int, val disc: Int, val total: Int)

val PHONE = Regex("^(0|\\+255)[67]\\d{8}$")
fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
fun tomorrow(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() + 86_400_000))

/** Single source of truth for the whole booking flow. State survives back/forward navigation. */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val st = Store(app)

    var user by mutableStateOf(st.loadUser())
    var seen by mutableStateOf(st.flag("seen"))
    var dark by mutableStateOf(st.flag("dark"))
    var sw by mutableStateOf(st.flag("sw"))
    var pts by mutableIntStateOf(st.points())
    val trips = mutableStateListOf<Trip>().apply { addAll(st.loadTrips()) }
    val notifs = mutableStateListOf<Notif>().apply { addAll(st.loadNotifs()) }
    val hist = mutableStateListOf<Pair<String, String>>().apply { addAll(st.loadHist()) }
    var toast by mutableStateOf<String?>(null)

    // Booking draft
    var from by mutableStateOf("Dar es Salaam")
    var to by mutableStateOf("Dodoma")
    var date by mutableStateOf(tomorrow())
    var ret by mutableStateOf("")
    var pax by mutableIntStateOf(1)
    var busId by mutableIntStateOf(1)
    val seats = mutableStateListOf<String>()
    val paxs = mutableStateListOf<Pax>()
    var board by mutableStateOf("")
    var drop by mutableStateOf("")
    var promo by mutableStateOf<String?>(null)
    var agree by mutableStateOf(false)

    var loading by mutableStateOf(false)
    var payState by mutableStateOf("idle")
    var curRef by mutableStateOf("")
    private var pending: User? = null
    private var payNet = "M-Pesa"

    val bus: Bus get() = Data.bus(busId)
    val cur: Trip? get() = trips.firstOrNull { it.ref == curRef }

    val totals: Totals
        get() {
            val b = bus
            val base = seats.sumOf { Data.price(b, from, to) + if ((it.dropLast(1).toIntOrNull() ?: 9) <= 2) 5000 else 0 }
            val fee = seats.size * 500
            val p = promo?.let { Data.PROMO[it] }
            val disc = when {
                p == null -> 0
                p.amt > 0 -> minOf(p.amt, base)
                else -> (base * p.pct).roundToInt()
            }
            return Totals(base, fee, disc, base + fee - disc)
        }

    fun say(m: String) { toast = m }

    fun persist() {
        st.saveTrips(trips); st.saveNotifs(notifs); st.saveHist(hist); st.setPoints(pts)
    }

    private fun addNotif(t: String, m: String) { notifs.add(0, Notif(System.nanoTime(), t, m)) }

    fun finishOnboarding() { seen = true; st.setFlag("seen", true) }
    fun toggleDark() { dark = !dark; st.setFlag("dark", dark) }
    fun toggleLang() { sw = !sw; st.setFlag("sw", sw) }

    // ---- Auth (mock) ----
    fun login(phone: String, pw: String): String? {
        if (!PHONE.matches(phone.replace(" ", ""))) return "Enter a valid phone, e.g. 0712345678"
        if (pw.length < 6) return "Password needs 6+ characters"
        if (user == null) { user = User("Neema Joseph", phone, "neema@example.com"); st.saveUser(user) }
        return null
    }

    fun register(name: String, email: String, phone: String, pw: String, pc: String, ok: Boolean): String? {
        if (name.trim().length < 3) return "Enter your full name"
        if (!Regex("\\S+@\\S+\\.\\S+").matches(email)) return "Enter a valid email"
        if (!PHONE.matches(phone.replace(" ", ""))) return "Enter a valid phone, e.g. 0712345678"
        if (pw.length < 6) return "Password needs 6+ characters"
        if (pw != pc) return "Passwords do not match"
        if (!ok) return "Accept the terms to continue"
        pending = User(name.trim(), phone, email)
        return null
    }

    fun verify(code: String): String? {
        if (code != "123456") return "Wrong code. Use 123456"
        user = pending; st.saveUser(user)
        addNotif("Welcome to Dizaki", "Your account is ready."); persist()
        return null
    }

    fun logout() { user = null; st.saveUser(null) }

    // ---- Search & booking ----
    fun validateSearch(): String? = when {
        from == to -> "Choose different cities"
        date < today() -> "Pick a future date"
        else -> null
    }

    fun startSearch() {
        hist.removeAll { it.first == from && it.second == to }
        hist.add(0, from to to)
        while (hist.size > 4) hist.removeAt(hist.lastIndex)
        persist()
        seats.clear()
        loading = true
        viewModelScope.launch { delay(800); loading = false }
    }

    fun toggleSeat(id: String) {
        if (id in Data.occupied(bus, date) || id == "9D") { say("Seat unavailable"); return }
        when {
            id in seats -> seats.remove(id)
            seats.size >= pax -> say("You can only select $pax seat(s)")
            else -> seats.add(id)
        }
    }

    fun applyPromo(code: String) {
        if (promo != null) { promo = null; return }
        val c = code.trim().uppercase()
        if (Data.PROMO[c] == null) say("Invalid promo code") else { promo = c; say(Data.PROMO[c]!!.label + " applied") }
    }

    // ---- Payment simulation (no real money moves) ----
    fun pay(net: String, phone: String) {
        val p = phone.replace(" ", "")
        if (net != "Card" && net != "Bank" && !PHONE.matches(p)) { say("Enter a valid mobile number"); return }
        if (payState == "processing") return
        payNet = net
        payState = "processing"
        viewModelScope.launch {
            delay(2800)
            if (p.endsWith("0")) payState = "failed" else book()
        }
    }

    private fun book() {
        val t = totals
        val clash = trips.any { x -> x.status == "Upcoming" && x.busId == busId && x.date == date && x.seats.any { s -> s in seats } }
        if (clash) { payState = "failed"; say("Seat already booked"); return }
        val ref = "DZK-" + UUID.randomUUID().toString().take(6).uppercase()
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        trips.add(0, Trip(ref, "SIM" + System.currentTimeMillis().toString().takeLast(8), now, from, to, date, busId,
            seats.toList(), paxs.toList(), board, drop, t.total, "Upcoming",
            pay = when (payNet) { "Bank" -> "Bank payment"; "Card" -> "Card payment"; else -> "Mobile money ($payNet)" }))
        pts += t.total / 1000
        addNotif("Payment confirmed", Data.tzs(t.total) + " received (simulated) for " + ref)
        addNotif("Booking confirmed", "$from to $to on $date")
        curRef = ref
        seats.clear(); paxs.clear(); promo = null; agree = false; board = ""; drop = ""
        persist()
        payState = "success"
    }

    // ---- Booking management ----
    fun hoursLeft(t: Trip): Double {
        val f = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val d = f.parse("${t.date} ${String.format(Locale.US, "%02d", t.bus.dep)}:00")?.time ?: 0L
        return (d - System.currentTimeMillis()) / 3.6e6
    }

    private fun replace(t: Trip) { val i = trips.indexOfFirst { it.ref == t.ref }; if (i >= 0) trips[i] = t; persist() }

    fun cancel(t: Trip) {
        if (hoursLeft(t) < 2) { say("Cancellation closes 2 hours before departure"); return }
        val refund = (t.paid * 0.8).roundToInt()
        replace(t.copy(status = "Cancelled", refund = refund))
        addNotif("Cancellation confirmed", "Refund of ${Data.tzs(refund)} is processing")
        say("Booking cancelled")
    }

    fun reschedule(t: Trip, newDate: String) {
        when {
            hoursLeft(t) < 2 -> say("Rescheduling closes 2 hours before departure")
            t.resched -> say("Already rescheduled once")
            newDate < today() -> say("Pick a future date")
            else -> { replace(t.copy(date = newDate, resched = true)); addNotif("Schedule changed", "Trip ${t.ref} moved to $newDate"); say("Rescheduled") }
        }
    }

    fun redeem() {
        if (pts < 500) { say("You need 500 points"); return }
        pts -= 500; addNotif("Voucher", "Use WELCOME for TZS 5,000 off."); persist(); say("Voucher WELCOME unlocked")
    }

    fun markAllRead() { for (i in notifs.indices) notifs[i] = notifs[i].copy(read = true); persist() }
    fun markRead(id: Long) { val i = notifs.indexOfFirst { it.id == id }; if (i >= 0) notifs[i] = notifs[i].copy(read = true); persist() }
    fun deleteNotif(id: Long) { notifs.removeAll { it.id == id }; persist() }
    fun clearNotifs() { notifs.clear(); persist() }
}
