package com.example.ft_hangouts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsMessage
import android.widget.Toast

// SmsReceiver files incoming texts into the right conversation. Bonus rule: a
// text from an unknown number becomes a new contact named after that number.
class SmsReceiver : BroadcastReceiver() {
    // "06 12 34 56 78", "+33 6 12 34 56 78" and "0033 6 12 34 56 78" are the
    // same French number to a human. Keep other countries as plain digits.
    private fun normalize(s: String): String {
        var d = s.filter { it.isDigit() }
        if (d.startsWith("00")) d = d.drop(2)
        if (d.startsWith("33")) {
            val rest = d.drop(2).removePrefix("0")
            d = "0$rest"
        }
        return d
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        val bundle = intent.extras ?: return
        val pdus = bundle.get("pdus") as Array<*>? ?: return
        val format = bundle.getString("format")
        val db = Db(ctx)
        for (p in pdus) {
            // minSdk 26: always use the format-aware overload.
            val msg = SmsMessage.createFromPdu(p as ByteArray, format)
            val from = msg.originatingAddress ?: continue
            val body = msg.messageBody ?: continue
            // find contact by normalized phone; create one if unknown (bonus rule)
            val fromKey = normalize(from)
            var cid: Long = -1
            for (row in db.contacts())
                if (fromKey.isNotEmpty() && normalize(row[2]) == fromKey) {
                    cid = row[0].toLong(); break
                }
            if (cid < 0L) {
                cid = db.save(0, from, from, "", "", "")
                Toast.makeText(ctx, ctx.getString(R.string.new_contact, from), Toast.LENGTH_SHORT).show()
            }
            db.addMessage(cid, body, 0)
        }
        // The resumed screen (home list or open chat) can reload itself.
        SmsBus.fire()
    }
}

// SmsBus is an in-process "a message was stored" ping. The screen that's
// currently resumed registers here, so a new SMS shows up right away on the
// home list or in an open conversation.
object SmsBus {
    private val listeners = mutableListOf<() -> Unit>()

    fun add(listener: () -> Unit) {
        if (!listeners.contains(listener)) listeners.add(listener)
    }

    fun remove(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun fire() {
        // Snapshot: a listener may navigate away and unregister itself.
        listeners.toList().forEach { it() }
    }
}
