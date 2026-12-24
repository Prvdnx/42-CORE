package com.example.ft_hangouts

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*

// EditActivity: a blank create form with no id extra, an existing contact with one.
class EditActivity : BaseActivity() {
    private lateinit var db: Db
    private var id = 0L

    private fun paint() {
        val theme = Theme.current(this)
        findViewById<View>(R.id.header_bar).setBackgroundColor(theme)
        // Tint SAVE with the theme color, like the SEND button on the chat screen.
        findViewById<Button>(R.id.save).backgroundTintList =
            android.content.res.ColorStateList.valueOf(theme)
        findViewById<Button>(R.id.save).setTextColor(0xFFFFFFFF.toInt())
    }

    override fun onResume() {
        super.onResume()
        paint()  // theme may have changed on another screen
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.edit)
        db = Db(this)
        id = intent.getLongExtra("id", 0)
        findViewById<android.widget.TextView>(R.id.back).setOnClickListener { finish() }
        paint()
        findViewById<android.widget.TextView>(R.id.menu).setOnClickListener {
            Theme.menu(this, it) { paint() }
        }
        findViewById<android.widget.TextView>(R.id.header).text =
            if (id > 0L) db.contact(id)?.get(0) ?: "" else getString(R.string.new_contact_title)
        if (id > 0L) {
            db.contact(id)?.let { c ->
                findViewById<EditText>(R.id.name).setText(c[0])
                findViewById<EditText>(R.id.phone).setText(c[1])
                findViewById<EditText>(R.id.email).setText(c[2])
                findViewById<EditText>(R.id.address).setText(c[3])
                findViewById<EditText>(R.id.birthday).setText(c[4])
            }
            findViewById<Button>(R.id.delete).visibility = View.VISIBLE
        }
        findViewById<Button>(R.id.save).setOnClickListener {
            val name = findViewById<EditText>(R.id.name).text.toString()
            val phone = findViewById<EditText>(R.id.phone).text.toString()
            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, getString(R.string.name_phone_required), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            db.save(id, name, phone,
                findViewById<EditText>(R.id.email).text.toString(),
                findViewById<EditText>(R.id.address).text.toString(),
                findViewById<EditText>(R.id.birthday).text.toString())
            finish()
        }
        findViewById<Button>(R.id.delete).setOnClickListener {
            android.app.AlertDialog.Builder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_message)
                .setPositiveButton(R.string.delete) { _, _ -> db.delete(id); finish() }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
        findViewById<Button>(R.id.chat).setOnClickListener {
            if (id <= 0L) {  // brand new contact, not saved yet -> no chat yet
                Toast.makeText(this, getString(R.string.save_first), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            startActivity(Intent(this, ChatActivity::class.java).putExtra("id", id))
        }
        // bonus: dialer shortcut
        findViewById<Button>(R.id.call).setOnClickListener {
            val phone = findViewById<EditText>(R.id.phone).text.toString()
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
        }
    }
}
