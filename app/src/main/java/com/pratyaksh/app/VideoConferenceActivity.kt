package com.pratyaksh.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class VideoConferenceActivity : AppCompatActivity() {

    // Global Server URL
    private val SERVER = Constants.API_SERVER_URL

    private lateinit var meetingInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val joinBtn       = findViewById<Button>(R.id.joinMeetingBtn)
        val createBtn     = findViewById<android.widget.ImageButton>(R.id.createMeetingBtn)
        meetingInput      = findViewById<EditText>(R.id.meetingIdEditText)
        val shareBtn      = findViewById<android.widget.ImageButton>(R.id.shareMeetingBtn)
        val joinQuickBtn  = findViewById<android.widget.ImageButton>(R.id.btnJoinWithCode)
        val settingsQuick = findViewById<android.widget.ImageButton>(R.id.btnSettingsQuick)

        joinBtn.setOnClickListener {
            val roomId = meetingInput.text.toString().trim()
            if (roomId.isEmpty()) {
                meetingInput.error = "Enter a Meeting ID"
            } else {
                logMeeting(roomId)
                launchCall(roomId, getUserName())
            }
        }

        // Quick-action: generate a new room code and immediately enter
        createBtn.setOnClickListener {
            val roomId = UUID.randomUUID().toString().substring(0, 8)
            meetingInput.setText(roomId)
            logMeeting(roomId)
            launchCall(roomId, getUserName())
        }

        // Quick-action: focus the input so user can type a code
        joinQuickBtn.setOnClickListener {
            meetingInput.requestFocus()
            val roomId = meetingInput.text.toString().trim()
            if (roomId.isNotEmpty()) {
                logMeeting(roomId)
                launchCall(roomId, getUserName())
            } else {
                meetingInput.error = "Enter a Meeting ID first"
            }
        }

        fun doShare() {
            var roomId = meetingInput.text.toString().trim()
            if (roomId.isEmpty()) {
                roomId = UUID.randomUUID().toString().substring(0, 8)
                meetingInput.setText(roomId)
            }
            
            val shareUrl = "${Constants.API_SERVER_URL}/join/$roomId"
            
            val intent = Intent(Intent.ACTION_SEND)
            intent.type = "text/plain"
            intent.putExtra(Intent.EXTRA_SUBJECT, "Join my Pratyaksh Meeting")
            intent.putExtra(Intent.EXTRA_TEXT, "Join my video meeting!\n\nLink: $shareUrl\n\nMeeting ID: $roomId")
            startActivity(Intent.createChooser(intent, "Share Meeting via"))
        }

        shareBtn.setOnClickListener { doShare() }

        settingsQuick.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<android.widget.ImageButton>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        fetchUpdates()
        fetchSettings()
        registerUser()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_VIEW) return
        
        val data = intent.data ?: return
        var roomId: String? = null

        // Handle pratyaksh://meeting?id=xxx
        if (data.scheme == "pratyaksh") {
            roomId = data.getQueryParameter("id")
        } 
        // Handle https://.../join/xxx
        else if (data.scheme == "https") {
            val path = data.path
            if (path != null && path.startsWith("/join/")) {
                roomId = path.substring(6) // Remove "/join/"
            }
        }

        if (roomId != null && roomId.isNotEmpty()) {
            meetingInput.setText(roomId)
            launchCall(roomId, getUserName())
        }
    }

    private fun getUserName() = getSharedPreferences("PratyakshPrefs", android.content.Context.MODE_PRIVATE).getString("user_name", "Pratyaksh User") ?: "Pratyaksh User"

    private fun launchCall(roomId: String, name: String = "Pratyaksh User") {
        val intent = Intent(this, CallActivity::class.java)
        intent.putExtra("room_id", "pratyaksh-$roomId")
        intent.putExtra("display_name", name.ifEmpty { "Pratyaksh User" })
        startActivity(intent)
    }

    private fun logMeeting(roomId: String) {
        Thread {
            try {
                val url  = URL("${Constants.ADMIN_SERVER_URL}/api.php?route=meetings")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json; utf-8")
                conn.doOutput = true
                OutputStreamWriter(conn.outputStream).use { it.write("{\"meeting_id\":\"$roomId\"}") }
                conn.responseCode
                conn.disconnect()
            } catch (e: Exception) { e.printStackTrace() }
        }.start()
    }

    private fun fetchUpdates() {
        Thread {
            try {
                val url  = URL("${Constants.ADMIN_SERVER_URL}/api.php?route=updates")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                conn.disconnect()

                val arr = JSONArray(resp)
                runOnUiThread {
                    val container = findViewById<LinearLayout>(R.id.updatesContainer)
                    container.removeAllViews()
                    if (arr.length() == 0) {
                        val tv = TextView(this); tv.text = "No updates yet."; tv.setTextColor(0xFF888888.toInt())
                        container.addView(tv); return@runOnUiThread
                    }
                    for (i in 0 until arr.length()) {
                        val obj     = arr.getJSONObject(i)
                        val title   = obj.getString("title")
                        val info    = obj.getString("info")
                        val imgUrl  = obj.getString("imageUrl")
                        val view    = LayoutInflater.from(this).inflate(R.layout.update_item, container, false)
                        view.findViewById<TextView>(R.id.upTitle).text = title
                        view.findViewById<TextView>(R.id.upInfo).text  = info
                        val iv = view.findViewById<ImageView>(R.id.upImg)
                        if (imgUrl.startsWith("http")) Glide.with(this).load(imgUrl).into(iv)
                        container.addView(view)
                    }
                }
                // Poll again in 60 seconds
                Thread.sleep(60000); fetchUpdates()
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    val container = findViewById<LinearLayout>(R.id.updatesContainer)
                    container.removeAllViews()
                    val tv = TextView(this); tv.text = "Could not fetch updates."; tv.setTextColor(0xFFFF4444.toInt())
                    container.addView(tv)
                }
            }
        }.start()
    }

    private fun fetchSettings() {
        Thread {
            try {
                val url  = URL("${Constants.ADMIN_SERVER_URL}/api.php?route=settings")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                conn.disconnect()
                val logo = JSONObject(resp).optString("appLogo", "")
                if (logo.startsWith("http")) {
                    runOnUiThread {
                        Glide.with(this).load(logo).into(findViewById(R.id.appLogoImg))
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }.start()
    }

    private fun registerUser() {
        Thread {
            try {
                val deviceId = android.provider.Settings.Secure.getString(contentResolver, android.provider.Settings.Secure.ANDROID_ID) ?: "unknown"
                val wampUrl  = URL("${Constants.ADMIN_SERVER_URL}/api.php?route=register_user")
                val conn = wampUrl.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                val j = JSONObject(); j.put("device_id", deviceId)
                OutputStreamWriter(conn.outputStream).use { it.write(j.toString()) }
                conn.responseCode
                conn.disconnect()
            } catch (e: Exception) { e.printStackTrace() }
        }.start()
    }
}
