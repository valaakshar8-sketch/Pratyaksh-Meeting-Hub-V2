package com.pratyaksh.app

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class TermsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_terms)

        val termsContent = findViewById<TextView>(R.id.termsContent)

        findViewById<Button>(R.id.btnCloseTerms).setOnClickListener {
            finish()
        }

        // Fetch Terms from Server
        Thread {
            try {
                val url  = URL("${Constants.API_SERVER_URL}/api/settings")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                conn.disconnect()

                val terms = JSONObject(resp).optString("terms", "No Terms Available")
                runOnUiThread {
                    termsContent.text = terms
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    termsContent.text = "Failed to load Terms & Conditions. Please check your connection."
                }
            }
        }.start()
    }
}
