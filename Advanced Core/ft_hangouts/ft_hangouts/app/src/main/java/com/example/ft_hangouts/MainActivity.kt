package com.example.ft_hangouts

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView

// The subject bans external libraries, so this is just a plain Activity using
// the permission calls that have been built into the framework since API 23.
// MainActivity is the contact list. The ⋮ menu changes the header color, and the
// background-timing rule lives in BaseActivity so every screen gets it for free.
// A language change re-creates us, which is fine: onResume rebuilds the list.
class MainActivity : BaseActivity() {
    private lateinit var db: Db
    private lateinit var list: ListView
    private var ids = listOf<Long>()
    private val onSms = { load() }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.main)
        db = Db(this)
        list = findViewById(R.id.contacts)
        findViewById<android.widget.TextView>(R.id.menu).setOnClickListener {
            Theme.menu(this, it) { c ->
                findViewById<android.view.View>(R.id.header_bar).setBackgroundColor(c)
            }
        }
        // (row taps are wired in load()'s adapter: name -> details, chat -> chat)
        // add = open the editor with no id -> creates a fresh contact
        findViewById<Button>(R.id.add).setOnClickListener {
            startActivity(android.content.Intent(this, EditActivity::class.java))
        }
        if (checkSelfPermission(Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED)
            requestPermissions(
                arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS), 1)
    }

    override fun onResume() {
        super.onResume()
        SmsBus.add(onSms)
        load()
        // re-apply the saved header color (it would reset on every restart)
        findViewById<android.view.View>(R.id.header_bar).setBackgroundColor(
            getSharedPreferences("app", MODE_PRIVATE).getInt("header", Theme.BLUE))
    }

    override fun onPause() {
        SmsBus.remove(onSms)
        super.onPause()
    }

    private fun load() {
        val rows = db.contacts()
        ids = rows.map { it[0].toLong() }
        // Two-zone rows (row.xml): tap contact -> details, tap chat -> chat.
        // A custom adapter is required — one shared row TextView can't have
        // two click targets.
        list.adapter = object : ArrayAdapter<Array<String>>(
            this, R.layout.row, R.id.row_name, rows) {
            override fun getView(pos: Int, v: android.view.View?,
                                 parent: android.view.ViewGroup): android.view.View {
                val row = v ?: layoutInflater.inflate(R.layout.row, parent, false)
                val item = getItem(pos)!!
                row.findViewById<android.widget.TextView>(R.id.row_name).text = item[1]
                row.findViewById<android.widget.TextView>(R.id.row_phone).text = item[2]
                // Avatar: initial letter on a per-contact color (no images needed).
                val av = row.findViewById<android.widget.TextView>(R.id.row_avatar)
                av.text = item[1].firstOrNull()?.uppercase() ?: "?"
                av.backgroundTintList = android.content.res.ColorStateList.valueOf(
                    Theme.values[(ids[pos] % Theme.values.size).toInt()])
                val openDetails = {
                    startActivity(android.content.Intent(context, EditActivity::class.java)
                        .putExtra("id", ids[pos]))
                }
                row.findViewById<android.view.View>(R.id.row_name_zone).setOnClickListener { openDetails() }
                row.findViewById<android.widget.TextView>(R.id.row_chat).setOnClickListener {
                    startActivity(android.content.Intent(context, ChatActivity::class.java)
                        .putExtra("id", ids[pos]))
                }
                return row
            }
        }
    }

}

// Theme holds the header colors and the code that draws the ⋮ menu. I put it
// in MainActivity.kt so there's still one file per screen, and every screen
// builds its menu from this same list, so they never drift apart. Adding a
// color means one line in `values` plus one string.
object Theme {
    val RED = 0xFFE53935.toInt()      // material red
    val GREEN = 0xFF43A047.toInt()    // material green
    val BLUE = 0xFF1E88E5.toInt()     // material blue
    val PINK = 0xFFEC407A.toInt()     // material pink
    val ORANGE = 0xFFFB8C00.toInt()   // material orange

    // themes[]: parallel arrays — values[i] is named names(ctx)[i].
    val values = intArrayOf(RED, GREEN, BLUE, PINK, ORANGE)

    fun names(c: android.content.Context) = listOf(
        c.getString(R.string.color_red),
        c.getString(R.string.color_green),
        c.getString(R.string.color_blue),
        c.getString(R.string.color_pink),
        c.getString(R.string.color_orange))

    fun current(c: android.content.Context) =
        c.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
            .getInt("header", BLUE)
    fun save(c: android.content.Context, v: Int) =
        c.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
            .edit().putInt("header", v).apply()

    // The Themes dropdown, anchored under the ⋮. I built the PopupWindow by
    // hand because PopupMenu can't show a title and an AlertDialog is
    // full-width. It's just a title plus one row per color, so a plain loop is
    // simpler than a ListView adapter. apply() is the caller's callback to
    // recolor its own bar.
    fun menu(a: android.app.Activity, anchor: android.view.View, apply: (Int) -> Unit) {
        val ns = names(a)
        val d = a.resources.displayMetrics.density
        val w = (200 * d).toInt()
        val wc = android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        lateinit var pop: android.widget.PopupWindow
        val box = android.widget.LinearLayout(a).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        box.addView(android.widget.TextView(a).apply {
            text = a.getString(R.string.themes)
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF212121.toInt())
            gravity = android.view.Gravity.CENTER
            val p = (16 * d).toInt()
            setPadding(p, p, p, (8 * d).toInt())
        }, w, wc)
        for (i in ns.indices) {
            box.addView(android.widget.TextView(a).apply {
                text = ns[i]
                textSize = 16f
                setTextColor(values[i])
                gravity = android.view.Gravity.CENTER
                val p = (12 * d).toInt()
                setPadding(p, p, p, p)
                setOnClickListener { save(a, values[i]); apply(values[i]); pop.dismiss() }
            }, w, wc)
        }
        pop = android.widget.PopupWindow(box, wc, wc, true).apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0xFFFFFFFF.toInt()))
            elevation = 8 * d
            isOutsideTouchable = true
        }
        pop.showAsDropDown(anchor)
    }
}
