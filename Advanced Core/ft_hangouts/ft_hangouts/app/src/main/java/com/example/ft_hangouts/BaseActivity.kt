package com.example.ft_hangouts

import android.app.Activity
import android.text.format.DateFormat
import android.widget.Toast
import java.util.Date

// BaseActivity is the one place that handles the subject's "tell me when the app
// comes back from the background" rule.
//
// It counts how many of our activities are started. During an in-app jump the new
// activity's onStart runs *before* the old one's onStop, so the count goes
// 1 -> 2 -> 1 and never hits 0. Only a real background (Home, another app, screen
// off) takes it to 0, and that's when we save the timestamp. Coming back to 1 is
// a genuine return to the foreground, so that's where the toast belongs. Rotation
// isn't a background, so a config change is skipped. No Application subclass.
open class BaseActivity : Activity() {
    private val prefs get() = getSharedPreferences("app", MODE_PRIVATE)

    companion object {
        // Lives for the process; survives activity recreation but not a kill.
        private var started = 0
    }

    override fun onStart() {
        super.onStart()
        started++
        if (started != 1) return
        val at = prefs.getLong("bg_at", 0)
        if (at <= 0) return
        val secs = (System.currentTimeMillis() - at) / 1000
        val clock = DateFormat.getTimeFormat(this).format(Date(at))
        Toast.makeText(this, getString(R.string.background_toast, clock, secs),
            Toast.LENGTH_SHORT).show()
        // consume the stamp so the next start has nothing to report
        prefs.edit().remove("bg_at").apply()
    }

    override fun onStop() {
        if (!isChangingConfigurations) {  // rotation is not going to background
            started--
            if (started == 0) {
                prefs.edit().putLong("bg_at", System.currentTimeMillis()).apply()
            }
        }
        super.onStop()
    }

    override fun onDestroy() {
        // Configuration changes skip the onStop decrement above, so balance
        // the count here before the recreated activity starts.
        if (isChangingConfigurations && started > 0) started--
        super.onDestroy()
    }
}
