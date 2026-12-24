package com.example.ft_hangouts

import android.os.Bundle
import android.telephony.SmsManager
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast

// ChatActivity — the conversation with one contact: sent + received in one
// history (both live in the `messages` table; SmsReceiver files incoming ones).
class ChatActivity : BaseActivity() {
    private lateinit var db: Db
    private lateinit var list: ListView
    private var id = 0L
    private var phone = ""
    private val onSms = { reload() }

    private fun reload() {
        val rows = db.messages(id)
        val t = Theme.current(this)
        // Custom adapter here. simple_list_item_2 isn't a plain TextView and the
        // 3-arg ArrayAdapter chokes on it, so I pass R.id.msg to the 4-arg form.
        // Sent messages go right with theme-colored text, received left in dark
        // gray. Each row resets its colors because the views get recycled.
        list.adapter = object : ArrayAdapter<Array<String>>(
            this, R.layout.chat_row, R.id.msg, rows) {
            override fun getView(pos: Int, v: View?,
                                 parent: android.view.ViewGroup): View {
                val row = v ?: layoutInflater.inflate(R.layout.chat_row, parent, false)
                val tv = row.findViewById<android.widget.TextView>(R.id.msg)
                val item = getItem(pos)!!
                val sent = item[1] == "1"
                tv.text = item[0]
                // Same gray bubble both sides; alignment + your theme-colored
                // text tell them apart.
                tv.setBackgroundResource(R.drawable.bubble_received)
                tv.setTextColor(if (sent) t else 0xFF212121.toInt())
                (row as android.widget.LinearLayout).gravity =
                    if (sent) android.view.Gravity.END else android.view.Gravity.START
                return row
            }
        }
    }

    private fun paint() {
        val theme = Theme.current(this)
        findViewById<View>(R.id.header_bar).setBackgroundColor(theme)
        findViewById<Button>(R.id.send).backgroundTintList =
            android.content.res.ColorStateList.valueOf(theme)
    }

    override fun onResume() {
        super.onResume()
        if (!::list.isInitialized) return
        // The other screen may have edited or deleted this contact. Refresh
        // both fields so the header and the send target stay current.
        val card = db.contact(id)
        if (card == null) { finish(); return }
        findViewById<android.widget.TextView>(R.id.header).text = card[0]
        phone = card[1]
        // SmsReceiver pings resumed screens; the listener is removed in
        // onPause so a stopped chat is never touched.
        SmsBus.add(onSms)
        paint()   // theme may have changed on another screen
        reload()
    }

    override fun onPause() {
        SmsBus.remove(onSms)
        super.onPause()
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.chat)
        db = Db(this)
        id = intent.getLongExtra("id", 0)
        val card = if (id > 0L) db.contact(id) else null
        if (card == null) { finish(); return }  // unknown contact -> nothing to show
        phone = card[1]
        findViewById<android.widget.TextView>(R.id.header).text = card[0]
        // Contact details live one tap away: header title -> editor.
        findViewById<android.widget.TextView>(R.id.header).setOnClickListener {
            startActivity(android.content.Intent(this, EditActivity::class.java)
                .putExtra("id", id))
        }
        findViewById<android.widget.TextView>(R.id.back).setOnClickListener { finish() }
        findViewById<android.widget.TextView>(R.id.menu).setOnClickListener {
            Theme.menu(this, it) { c ->
                findViewById<View>(R.id.header_bar).setBackgroundColor(c)
                findViewById<Button>(R.id.send).backgroundTintList =
                    android.content.res.ColorStateList.valueOf(c)
                reload()  // retint our bubbles to the new theme immediately
            }
        }
        paint()
        list = findViewById<ListView>(R.id.history)
        val input = findViewById<EditText>(R.id.input)
        val send = findViewById<Button>(R.id.send)
        send.setTextColor(0xFFFFFFFF.toInt())

        reload()

        send.setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isEmpty()) return@setOnClickListener
            // real send (works on a device with SMS); emulator needs console sms
            try {
                SmsManager.getDefault().sendTextMessage(phone, null, text, null, null)
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.send_failed), Toast.LENGTH_SHORT).show()
            }
            db.addMessage(id, text, 1)  // log it regardless, so demo works on emulators
            input.setText("")
            reload()
        }
    }
}
