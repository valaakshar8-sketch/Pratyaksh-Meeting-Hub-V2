package com.pratyaksh.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import android.widget.GridLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.drawable.toBitmap
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class SettingsActivity : AppCompatActivity() {

    private lateinit var gsc: GoogleSignInClient
    private lateinit var avatarImageView: ImageView
    private lateinit var avatarInitialsView: TextView
    private lateinit var prefs: SharedPreferences
    private val AVATAR_COLORS = listOf(
        "#FF6B6B", "#4ECDC4", "#45B7D1", "#96CEB4",
        "#FFEAA7", "#DDA0DD", "#98D8C8", "#F7DC6F",
        "#BB8FCE", "#85C1E9", "#F8B500", "#00CED1"
    )

    private val pickImage = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                saveProfileImage(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
        gsc = GoogleSignIn.getClient(this, gso)

        prefs = getSharedPreferences("PratyakshPrefs", Context.MODE_PRIVATE)

        val profileName = findViewById<TextView>(R.id.profileName)
        val profileEmail = findViewById<TextView>(R.id.profileEmail)
        val muteMic = findViewById<Switch>(R.id.switchMuteMic)
        val muteCam = findViewById<Switch>(R.id.switchMuteCam)
        val btnChangeAvatar = findViewById<Button>(R.id.btnChangeAvatar)
        val btnEditName = findViewById<Button>(R.id.btnEditName)
        
        avatarImageView = findViewById(R.id.avatarPreview)
        avatarInitialsView = findViewById(R.id.avatarInitials)

        profileName.text = prefs.getString("user_name", "Pratyaksh User")
        profileEmail.text = prefs.getString("user_email", "demo@pratyaksh.app")
        muteMic.isChecked = prefs.getBoolean("mute_mic", false)
        muteCam.isChecked = prefs.getBoolean("mute_cam", false)

        loadProfileImage()

        muteMic.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("mute_mic", isChecked).apply()
        }

        muteCam.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("mute_cam", isChecked).apply()
        }

        btnChangeAvatar.setOnClickListener { showAvatarOptions() }
        btnEditName.setOnClickListener { showNameEditor(profileName) }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            gsc.signOut().addOnCompleteListener {
                prefs.edit()
                    .remove("user_name")
                    .remove("user_email")
                    .remove("profile_image")
                    .remove("avatar_color")
                    .apply()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }
    }

    private fun showAvatarOptions() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_avatar_options, null)
        val dialog = AlertDialog.Builder(this, R.style.AlertDialogTheme)
            .setView(dialogView)
            .create()

        dialogView.findViewById<View>(R.id.optionGallery).setOnClickListener {
            dialog.dismiss()
            openGallery()
        }

        dialogView.findViewById<View>(R.id.optionColor).setOnClickListener {
            dialog.dismiss()
            showColorPicker()
        }

        dialogView.findViewById<View>(R.id.optionRemove).setOnClickListener {
            dialog.dismiss()
            removeProfilePhoto()
        }

        dialog.show()
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK).apply {
            type = "image/*"
        }
        pickImage.launch(intent)
    }

    private fun saveProfileImage(uri: Uri) {
        try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val bitmap = BitmapFactory.decodeStream(inputStream)
                val scaledBitmap = scaleBitmapToCircle(bitmap)
                val base64String = AvatarUtils.bitmapToBase64(scaledBitmap)
                
                prefs.edit().putString("profile_image", base64String).apply()
                prefs.edit().remove("avatar_color").apply()
                
                avatarImageView.setImageBitmap(scaledBitmap)
                avatarInitialsView.visibility = View.GONE
                avatarImageView.visibility = View.VISIBLE
                
                Toast.makeText(this, "Profile photo updated!", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to save image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun scaleBitmapToCircle(bitmap: Bitmap): Bitmap {
        val size = minOf(bitmap.width, bitmap.height)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        
        val canvas = android.graphics.Canvas(output)
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
        }
        
        val rect = android.graphics.Rect(0, 0, size, size)
        val rectF = android.graphics.RectF(rect)
        
        canvas.drawOval(rectF, paint)
        
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
        
        val left = (bitmap.width - size) / 2
        val top = (bitmap.height - size) / 2
        val srcRect = android.graphics.Rect(left, top, left + size, top + size)
        
        canvas.drawBitmap(bitmap, srcRect, rect, paint)
        
        return output
    }


    private fun loadProfileImage() {
        val base64String = prefs.getString("profile_image", null)
        
        if (base64String != null) {
            val bitmap = AvatarUtils.bitmapFromBase64(base64String)
            if (bitmap != null) {
                avatarImageView.setImageBitmap(bitmap)
                avatarInitialsView.visibility = View.GONE
                avatarImageView.visibility = View.VISIBLE
                return
            }
        }
        
        showInitialsAvatar()
    }

    private fun showInitialsAvatar() {
        val name = prefs.getString("user_name", "P") ?: "P"
        val color = prefs.getString("avatar_color", AVATAR_COLORS[0]) ?: AVATAR_COLORS[0]
        
        avatarInitialsView.text = AvatarUtils.initialsFromName(name)
        avatarInitialsView.visibility = View.VISIBLE
        avatarImageView.visibility = View.GONE
        
        try {
            avatarInitialsView.background.setTint(android.graphics.Color.parseColor(color))
        } catch (_: Exception) {
            avatarInitialsView.background.setTint(0xFFFF6B6B.toInt())
        }
    }

    private fun removeProfilePhoto() {
        prefs.edit().remove("profile_image").apply()
        showInitialsAvatar()
        Toast.makeText(this, "Profile photo removed", Toast.LENGTH_SHORT).show()
    }

    private fun showColorPicker() {
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFF1C1C1E.toInt())
        }

        val title = TextView(this).apply {
            text = "Pick an Avatar Color"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 24)
        }
        dialogView.addView(title)

        val grid = GridLayout(this).apply {
            columnCount = 4
            alignmentMode = GridLayout.ALIGN_BOUNDS
            useDefaultMargins = true
            setPadding(0, 8, 0, 8)
        }

        val currentColor = prefs.getString("avatar_color", AVATAR_COLORS[0]) ?: AVATAR_COLORS[0]

        AVATAR_COLORS.forEachIndexed { index, color ->
            val colorWrapper = FrameLayout(this).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(index % 4, 1f)
                    setMargins(8, 8, 8, 8)
                }
            }

            val colorView = ImageView(this).apply {
                val size = (52 * resources.displayMetrics.density).toInt()
                layoutParams = FrameLayout.LayoutParams(size, size).apply {
                    gravity = android.view.Gravity.CENTER
                }
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(android.graphics.Color.parseColor(color))
                    if (color == currentColor) {
                        setStroke(6, 0xFFFFFFFF.toInt())
                    }
                }
                setOnClickListener {
                    prefs.edit().putString("avatar_color", color).apply()
                    prefs.edit().remove("profile_image").apply()
                    showInitialsAvatar()
                    (dialogView.parent as? AlertDialog)?.dismiss()
                    Toast.makeText(this@SettingsActivity, "Avatar color updated!", Toast.LENGTH_SHORT).show()
                }
            }
            colorWrapper.addView(colorView)
            grid.addView(colorWrapper)
        }

        dialogView.addView(grid)

        AlertDialog.Builder(this, R.style.AlertDialogTheme)
            .setView(dialogView)
            .show()
    }

    private fun showNameEditor(nameView: TextView) {
        val editText = EditText(this).apply {
            setText(prefs.getString("user_name", "Pratyaksh User"))
            hint = "Enter your name"
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF636366.toInt())
            background = android.graphics.drawable.GradientDrawable().apply {
                setStroke(2, 0xFF3A3A3C.toInt())
                setCornerRadius(16f)
                setColor(0xFF2C2C2E.toInt())
            }
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            textSize = 16f
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 30, 40, 10)
            setBackgroundColor(0xFF1A1A24.toInt())
            addView(editText)
        }

        AlertDialog.Builder(this, R.style.AlertDialogTheme)
            .setTitle("Edit Display Name")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val newName = editText.text.toString().trim()
                if (newName.isNotEmpty()) {
                    prefs.edit().putString("user_name", newName).apply()
                    nameView.text = newName
                    showInitialsAvatar()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

}
