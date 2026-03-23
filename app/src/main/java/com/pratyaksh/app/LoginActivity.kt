package com.pratyaksh.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task

class LoginActivity : AppCompatActivity() {

    private lateinit var gsc: GoogleSignInClient
    private val RC_SIGN_IN = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Configure sign-in to request the user's ID, email address, and basic profile
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .build()
        gsc = GoogleSignIn.getClient(this, gso)

        // Auto login check
        val account = GoogleSignIn.getLastSignedInAccount(this)
        if (account != null) {
            navigateToMain(account.displayName ?: "Pratyaksh User", account.email ?: "")
        }

        findViewById<Button>(R.id.btnGoogleSignIn).setOnClickListener {
            signIn()
        }

        findViewById<android.widget.TextView>(R.id.tvTerms).setOnClickListener {
            startActivity(Intent(this, TermsActivity::class.java))
        }
    }

    private fun signIn() {
        val signInIntent = gsc.signInIntent
        startActivityForResult(signInIntent, RC_SIGN_IN)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == RC_SIGN_IN) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            handleSignInResult(task)
        }
    }

    private fun handleSignInResult(completedTask: Task<GoogleSignInAccount>) {
        try {
            val account = completedTask.getResult(ApiException::class.java)
            if (account != null) {
                navigateToMain(account.displayName ?: "Pratyaksh User", account.email ?: "")
            }
        } catch (e: ApiException) {
            e.printStackTrace()
            // If the user's Google Cloud console isn't linked, this might throw ApiException: 10
            // Since this is a demo environment, let's gracefully fallback or show a developer message
            Toast.makeText(this, "Google Sign-In failed or was cancelled. (Code: ${e.statusCode})", Toast.LENGTH_LONG).show()
            
            // DEMO FALLBACK: If google services aren't configured perfectly (e.g. SHA-1 missing), we can log them in anyway as a demo
            if (e.statusCode == 10 || e.statusCode == 12500) {
                Toast.makeText(this, "Demo Mode: Bypassing Developer Error", Toast.LENGTH_SHORT).show()
                navigateToMain("Demo Pratyaksh User", "demo@pratyaksh.app")
            }
        }
    }

    private fun navigateToMain(name: String, email: String) {
        val prefs = getSharedPreferences("PratyakshPrefs", Context.MODE_PRIVATE)
        prefs.edit().putString("user_name", name).putString("user_email", email).apply()
        startActivity(Intent(this, VideoConferenceActivity::class.java))
        finish()
    }
}
