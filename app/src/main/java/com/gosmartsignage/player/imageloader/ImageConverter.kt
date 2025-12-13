package com.gosmartsignage.player.imageloader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64


object ImageConverter {
    fun convertBase64ToBitmap(imageEncodedData: String): Bitmap {
        val decodedString: ByteArray = Base64.decode(imageEncodedData, Base64.DEFAULT)
        // Bitmap Image
        // Bitmap Image
        return BitmapFactory.decodeByteArray(decodedString, 0, decodedString.size)


    }
}