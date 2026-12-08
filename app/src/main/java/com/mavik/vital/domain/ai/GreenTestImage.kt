package com.mavik.vital.domain.ai

import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream

/** 64×64 solid forest-green JPEG for the Settings image capability test. */
fun createForestGreenTestJpeg(): ByteArray {
    val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(Color.rgb(0x2F, 0x6B, 0x4F)) // forest-ish
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
    bmp.recycle()
    return out.toByteArray()
}
