package com.dizaki.express.ui

import android.content.Context
import android.content.Intent
import com.dizaki.express.data.Data
import com.dizaki.express.data.Trip
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

private fun parse(s: String, p: String) = try { SimpleDateFormat(p, Locale.US).parse(s) } catch (e: Exception) { null }

/** 0625038710 or +255625038710 -> +255 625 038 710 */
fun fmtPhone(p: String): String {
    val d = p.filter { it.isDigit() }
    val n = if (d.startsWith("255")) d.drop(3) else d.removePrefix("0")
    return if (n.length == 9) "+255 ${n.substring(0, 3)} ${n.substring(3, 6)} ${n.substring(6)}" else p
}

/** Same payload is used for the on-screen QR and the shared text. */
fun qrPayload(t: Trip) = "${t.ref}|${t.seats.size}|${t.from}|${t.to}|${t.date}|${t.seats.joinToString(",")}"

fun ticketText(t: Trip): String {
    val loc = Locale.US
    val b = t.bus
    val hrs = Data.hrs(t.from, t.to)
    val mins = (hrs * 60).roundToInt()
    val booked = parse(t.at, "yyyy-MM-dd HH:mm")?.let { SimpleDateFormat("MMMM d, yyyy HH:mm", loc).format(it) } ?: t.at
    val travel = parse(t.date, "yyyy-MM-dd")?.let { SimpleDateFormat("MMMM d, yyyy", loc).format(it) } ?: t.date
    val gate = "G" + (1 + t.ref.sumOf { it.code } % 6)
    val cancelled = t.status == "Cancelled"
    val p = t.paxs.firstOrNull()
    fun head(title: String, c: Char) = title + "\n" + c.toString().repeat(title.length)
    return buildString {
        appendLine(head("DIZAKI EXPRESS - E-TICKET", '='))
        appendLine()
        appendLine("Booking Reference: ${t.ref}")
        appendLine("Booking Date: $booked")
        appendLine("Status: ${if (cancelled) "CANCELLED" else "CONFIRMED"}")
        appendLine()
        appendLine(head("PASSENGER DETAILS", '-'))
        appendLine("Name: ${t.paxs.joinToString(", ") { it.name }.ifEmpty { "-" }}")
        appendLine("Email: ${p?.email?.ifBlank { "-" } ?: "-"}")
        appendLine("Phone: ${p?.phone?.let { fmtPhone(it) } ?: "-"}")
        appendLine()
        appendLine(head("JOURNEY DETAILS", '-'))
        appendLine("Bus: ${b.name} (${b.cls})")
        appendLine("Bus Number: ${b.reg}")
        appendLine("Route: ${t.from} → ${t.to}")
        appendLine("Travel Date: $travel")
        appendLine("Departure: ${Data.clock(b.dep.toDouble())} (${t.board})")
        appendLine("Arrival: ${Data.clock(b.dep + hrs)} (${t.drop})")
        appendLine("Duration: ${String.format(loc, "%dh %02dm", mins / 60, mins % 60)}")
        appendLine("Seats: ${t.seats.joinToString(", ")}")
        appendLine("Gate: $gate")
        appendLine()
        appendLine(head("FARE DETAILS", '-'))
        appendLine("Total Amount: ${Data.tsh(t.paid)}")
        appendLine("Payment Method: ${t.pay}")
        appendLine("Payment Status: ${if (cancelled) "CANCELLED, refund ${Data.tsh(t.refund)} (SIMULATED)" else "COMPLETED (SIMULATED)"}")
        appendLine()
        appendLine(head("IMPORTANT INFORMATION", '-'))
        appendLine("• Please carry a valid ID (NIDA, passport or driving licence) with this ticket")
        appendLine("• Arrive at the boarding point 30 minutes before departure")
        appendLine("• This is an e-ticket, no printout required (show on mobile)")
        appendLine("• Cancel up to 2 hours before departure (80% refund)")
        appendLine("• For support: +255 700 000 000 | support@dizakiexpress.example")
        appendLine()
        appendLine("QR Code: ${qrPayload(t)}")
        appendLine()
        appendLine("Thank you for choosing Dizaki Express!")
        append("Safe travels! 🚌")
    }
}

fun shareTicket(ctx: Context, t: Trip) {
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Dizaki Express e-ticket ${t.ref}")
        putExtra(Intent.EXTRA_TEXT, ticketText(t))
    }
    ctx.startActivity(Intent.createChooser(i, "Share ticket"))
}
