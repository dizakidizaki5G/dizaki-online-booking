package com.dizaki.express.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

data class User(val name: String, val phone: String, val email: String)
data class Bus(val id: Int, val name: String, val reg: String, val cls: String, val model: String, val dep: Int, val f: Double, val wifi: Boolean, val rate: Double)
data class Pax(val name: String, val phone: String, val email: String = "")
data class Promo(val pct: Double, val amt: Int, val label: String)
data class Notif(val id: Long, val title: String, val msg: String, val read: Boolean = false)
data class Trip(
    val ref: String, val tx: String, val at: String, val from: String, val to: String, val date: String,
    val busId: Int, val seats: List<String>, val paxs: List<Pax>, val board: String, val drop: String,
    val paid: Int, val status: String, val refund: Int = 0, val resched: Boolean = false,
    val pay: String = "Mobile money (M-Pesa)"
) {
    val bus: Bus get() = Data.bus(busId)
}

/** Mock data + pricing rules. Replace with a repository backed by a real API later. */
object Data {
    val CITIES = listOf("Dar es Salaam", "Dodoma", "Arusha", "Mwanza", "Mbeya", "Morogoro")
    private val HRS = mapOf(
        "Dar es Salaam-Dodoma" to 6.0, "Dar es Salaam-Arusha" to 9.0, "Dar es Salaam-Mwanza" to 14.0,
        "Dar es Salaam-Mbeya" to 11.0, "Dar es Salaam-Morogoro" to 3.5
    )
    fun hrs(a: String, b: String): Double = HRS["$a-$b"] ?: HRS["$b-$a"] ?: 8.0

    val BUSES = listOf(
        Bus(1, "Dizaki Royal", "T 482 DZK", "Luxury", "Scania Touring", 6, 1.25, true, 4.8),
        Bus(2, "Dizaki Executive", "T 215 DZE", "Executive", "Yutong Zhongtong", 9, 1.0, true, 4.6),
        Bus(3, "Dizaki Classic", "T 733 DZC", "Standard", "Marcopolo Paradiso", 14, 0.8, false, 4.3),
        Bus(4, "Dizaki Night Star", "T 901 DZN", "Luxury", "Scania Touring", 21, 1.25, true, 4.7)
    )
    fun bus(id: Int): Bus = BUSES.firstOrNull { it.id == id } ?: BUSES[0]

    val BOARD = listOf("Ubungo Bus Terminal", "Mawasiliano Pick-up", "Kimara Stop", "Mbezi Luis Stand")
    val DROP = mapOf(
        "Dodoma" to listOf("Dodoma Bus Terminal", "Nane Nane Stand"),
        "Arusha" to listOf("Arusha Bus Terminal", "Kisongo Stand"),
        "Mwanza" to listOf("Buzuruga Terminal", "Nyegezi Stand"),
        "Mbeya" to listOf("Mbeya Bus Terminal", "Mwanjelwa Stand"),
        "Morogoro" to listOf("Msamvu Terminal", "Morogoro Town Stand"),
        "Dar es Salaam" to listOf("Ubungo Bus Terminal", "Kimara Stop")
    )
    val PROMO = mapOf(
        "DIZAKI10" to Promo(0.10, 0, "10% off"),
        "EARLY15" to Promo(0.15, 0, "15% off"),
        "WELCOME" to Promo(0.0, 5000, "TZS 5,000 off")
    )

    fun price(b: Bus, from: String, to: String): Int = ((hrs(from, to) * 4500 * b.f / 500).roundToInt()) * 500
    fun clock(h: Double): String = String.format(Locale.US, "%02d:%02d", h.toInt() % 24, ((h % 1) * 60).toInt())
    fun tsh(n: Int): String = "TSh " + String.format(Locale.US, "%,d", n)
    fun tzs(n: Int): String = "TZS " + String.format(Locale.US, "%,d", n)

    /** Deterministic fake seat occupancy so the same bus/date always looks the same. */
    fun occupied(b: Bus, date: String): Set<String> {
        var x = ((b.id * 7L + date.filter { it.isDigit() }.toLong()) % 97).toInt()
        val s = mutableSetOf<String>()
        for (r in 1..10) for (c in "ABCD") {
            x = (x * 31 + 13) % 101
            if (x % 4 == 0) s.add("$r$c")
        }
        return s
    }

    val seedTrips = listOf(
        Trip("DZK-A1B2C3", "SIM00000001", "2026-11-20 10:00", "Dar es Salaam", "Dodoma", "2026-12-05", 1, listOf("3A"),
            listOf(Pax("Neema Joseph", "0712345678")), BOARD[0], "Dodoma Bus Terminal", 46000, "Upcoming"),
        Trip("DZK-D4E5F6", "SIM00000002", "2026-10-01 09:00", "Dar es Salaam", "Mbeya", "2026-10-12", 2, listOf("5C"),
            listOf(Pax("Neema Joseph", "0712345678")), BOARD[1], "Mbeya Bus Terminal", 49500, "Completed"),
        Trip("DZK-G7H8I9", "SIM00000003", "2026-08-25 15:00", "Arusha", "Dar es Salaam", "2026-09-02", 3, listOf("8B"),
            listOf(Pax("Neema Joseph", "0712345678")), BOARD[0], "Ubungo Bus Terminal", 36000, "Cancelled", 28800)
    )
    val seedNotifs = listOf(
        Notif(1, "Booking confirmed", "Dar es Salaam to Dodoma is confirmed."),
        Notif(2, "Weekend offer", "Use DIZAKI10 for 10% off this weekend."),
        Notif(3, "Bus delay", "Your Arusha bus departs 20 minutes late.", true)
    )
}

private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }

private fun Trip.toJson(): JSONObject = JSONObject().put("ref", ref).put("tx", tx).put("at", at).put("from", from)
    .put("to", to).put("date", date).put("busId", busId).put("seats", JSONArray(seats))
    .put("paxs", JSONArray(paxs.map { JSONObject().put("n", it.name).put("p", it.phone).put("e", it.email) }))
    .put("board", board).put("drop", drop).put("paid", paid).put("status", status).put("refund", refund).put("resched", resched).put("pay", pay)

private fun JSONObject.toTrip(): Trip {
    val pa = getJSONArray("paxs")
    return Trip(
        getString("ref"), getString("tx"), getString("at"), getString("from"), getString("to"), getString("date"),
        getInt("busId"), getJSONArray("seats").strings(),
        (0 until pa.length()).map { i -> val o = pa.getJSONObject(i); Pax(o.getString("n"), o.getString("p"), o.optString("e")) },
        getString("board"), getString("drop"), getInt("paid"), getString("status"), optInt("refund"), optBoolean("resched"), optString("pay", "Mobile money (M-Pesa)")
    )
}

/** Local persistence (SharedPreferences + JSON). Swap for Room/DataStore/API when ready. */
class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("dizaki", Context.MODE_PRIVATE)
    fun flag(k: String) = p.getBoolean(k, false)
    fun setFlag(k: String, v: Boolean) = p.edit().putBoolean(k, v).apply()
    fun points() = p.getInt("pts", 320)
    fun setPoints(v: Int) = p.edit().putInt("pts", v).apply()

    fun loadUser(): User? = try {
        p.getString("user", null)?.let { JSONObject(it) }?.let { User(it.getString("n"), it.getString("p"), it.getString("e")) }
    } catch (e: Exception) { null }

    fun saveUser(u: User?) {
        if (u == null) p.edit().remove("user").apply()
        else p.edit().putString("user", JSONObject().put("n", u.name).put("p", u.phone).put("e", u.email).toString()).apply()
    }

    fun loadTrips(): List<Trip> = try {
        p.getString("trips", null)?.let { s -> JSONArray(s).let { a -> (0 until a.length()).map { a.getJSONObject(it).toTrip() } } } ?: Data.seedTrips
    } catch (e: Exception) { Data.seedTrips }

    fun saveTrips(l: List<Trip>) = p.edit().putString("trips", JSONArray(l.map { it.toJson() }).toString()).apply()

    fun loadNotifs(): List<Notif> = try {
        p.getString("notifs", null)?.let { s ->
            JSONArray(s).let { a -> (0 until a.length()).map { i -> a.getJSONObject(i).let { Notif(it.getLong("id"), it.getString("t"), it.getString("m"), it.getBoolean("r")) } } }
        } ?: Data.seedNotifs
    } catch (e: Exception) { Data.seedNotifs }

    fun saveNotifs(l: List<Notif>) = p.edit().putString("notifs",
        JSONArray(l.map { JSONObject().put("id", it.id).put("t", it.title).put("m", it.msg).put("r", it.read) }).toString()).apply()

    fun loadHist(): List<Pair<String, String>> =
        (p.getString("hist", "") ?: "").split(";").filter { it.contains("|") }.map { it.substringBefore("|") to it.substringAfter("|") }

    fun saveHist(l: List<Pair<String, String>>) = p.edit().putString("hist", l.joinToString(";") { "${it.first}|${it.second}" }).apply()
}
