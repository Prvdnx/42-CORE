package com.example.ft_hangouts

// Our own SQLite tables (the subject says not to use the system contacts
// provider). contacts: id, name, phone, email, address, birthday.
// messages: id, contact_id, body, sent (1 = we sent it), at (when).
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class Db(c: Context) : SQLiteOpenHelper(c, "hangouts.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE contacts(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL, phone TEXT NOT NULL,
            email TEXT, address TEXT, birthday TEXT)""")
        db.execSQL("""CREATE TABLE messages(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            contact_id INTEGER NOT NULL REFERENCES contacts(id),
            body TEXT NOT NULL, sent INTEGER NOT NULL,
            at INTEGER DEFAULT (strftime('%s','now')))""")
    }
    override fun onUpgrade(db: SQLiteDatabase, o: Int, n: Int) {
        db.execSQL("DROP TABLE IF EXISTS messages")
        db.execSQL("DROP TABLE IF EXISTS contacts")
        onCreate(db)
    }

    fun contacts(): List<Array<String>> {
        val out = mutableListOf<Array<String>>()
        readableDatabase.rawQuery("SELECT id, name, phone FROM contacts ORDER BY name", null)
            .use { c -> while (c.moveToNext()) out.add(arrayOf(c.getString(0), c.getString(1), c.getString(2))) }
        return out
    }

    fun contact(id: Long): Array<String>? =
        readableDatabase.rawQuery("SELECT name, phone, email, address, birthday FROM contacts WHERE id=?", arrayOf(id.toString()))
            .use { c -> if (c.moveToFirst()) arrayOf(c.getString(0) ?: "", c.getString(1) ?: "", c.getString(2) ?: "", c.getString(3) ?: "", c.getString(4) ?: "") else null }

    fun save(id: Long, name: String, phone: String, email: String, address: String, birthday: String): Long {
        if (id > 0) {
            writableDatabase.execSQL("UPDATE contacts SET name=?,phone=?,email=?,address=?,birthday=? WHERE id=?",
                arrayOf<Any?>(name, phone, email, address, birthday, id))
            return id
        }
        writableDatabase.execSQL("INSERT INTO contacts(name,phone,email,address,birthday) VALUES(?,?,?,?,?)",
            arrayOf<Any?>(name, phone, email, address, birthday))
        return readableDatabase.rawQuery("SELECT last_insert_rowid()", null)
            .use { cur -> cur.moveToFirst(); cur.getLong(0) }
    }

    fun delete(id: Long) {
        // no ON DELETE CASCADE in this schema: drop the conversation too
        val db = writableDatabase
        db.execSQL("DELETE FROM messages WHERE contact_id=?", arrayOf<Any?>(id))
        db.execSQL("DELETE FROM contacts WHERE id=?", arrayOf<Any?>(id))
    }

    fun messages(contactId: Long): List<Array<String>> {
        val out = mutableListOf<Array<String>>()
        readableDatabase.rawQuery("SELECT body, sent FROM messages WHERE contact_id=? ORDER BY at, id", arrayOf(contactId.toString()))
            .use { c -> while (c.moveToNext()) out.add(arrayOf(c.getString(0), c.getString(1))) }
        return out
    }

    fun addMessage(contactId: Long, body: String, sent: Int) =
        writableDatabase.execSQL("INSERT INTO messages(contact_id,body,sent) VALUES(?,?,?)",
            arrayOf<Any?>(contactId, body, sent))
}
