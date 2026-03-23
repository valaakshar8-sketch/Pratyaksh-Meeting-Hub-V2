package com.pratyaksh.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64

object AvatarUtils {
    fun initialsFromName(name: String): String {
        val p = name.trim().split(" ")
        return when {
            p.size >= 2 && p[0].isNotEmpty() && p[1].isNotEmpty() -> "${p[0][0]}${p[1][0]}".uppercase()
            p.isNotEmpty() && p[0].isNotEmpty() -> p[0][0].toString().uppercase()
            else -> "P"
        }
    }

    fun bitmapFromBase64(base64: String): Bitmap? {
        return try {
            val byteArray = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)
        } catch (e: Exception) {
            null
        }
    }

    fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        val byteArray = outputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.DEFAULT)
    }
}