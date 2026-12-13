package com.hero3mk.playzo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream

/**
 * A player's own photo and banner, with no file storage and no cost: the picture is cropped and
 * compressed on the phone, stored as base64 on that player's own profile node, and decoded back
 * for display.
 *
 * Everything here is written to survive a real gallery: a 12 megapixel photo, a PNG with
 * transparency, a camera shot with a rotation flag, and a file that is not an image at all.
 * Each of those returns null or a message instead of throwing.
 */
object Photo {

    const val AVATAR = 96
    const val AVATAR_QUALITY = 62
    const val BANNER_W = 720
    const val BANNER_H = 240
    const val BANNER_QUALITY = 55

    /** Decoded pictures, keyed by the base64 text itself, so a list of friends decodes once. */
    private val cache = object : LruCache<String, Bitmap>(12) {}

    /** Why a pick failed, in the player's language, or null when it worked. */
    fun problem(ar: Boolean, code: String): String = when (code) {
        "read" -> if (ar) "مش قادر أقرا الصورة دي" else "Could not read that image"
        "big" -> if (ar) "الصورة كبيرة أوي" else "That image is too large"
        "empty" -> if (ar) "الملف فاضي" else "That file is empty"
        else -> if (ar) "حصلت مشكلة في الصورة" else "Something went wrong with that image"
    }

    /**
     * Load [uri] at roughly [reqW] x [reqH], honouring the camera's rotation flag and
     * flattening any transparency onto the app's own dark background.
     */
    fun load(ctx: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= reqW && bounds.outHeight / (sample * 2) >= reqH) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            val turned = rotate(ctx, uri, raw)
            val flat = flatten(turned)
            if (flat !== turned) turned.recycle()
            flat
        } catch (e: Throwable) {
            Diag.log("photo: " + (e.message ?: e.javaClass.simpleName))
            null
        }
    }

    private fun rotate(ctx: Context, uri: Uri, src: Bitmap): Bitmap {
        val degrees = try {
            val exif = ctx.contentResolver.openInputStream(uri)?.use { android.media.ExifInterface(it) }
            when (exif?.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (e: Throwable) {
            0f
        }
        if (degrees == 0f) return src
        return try {
            val m = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        } catch (e: Throwable) {
            src
        }
    }

    /** A PNG with transparency becomes a solid picture on the app's background. */
    private fun flatten(src: Bitmap): Bitmap {
        if (src.hasAlpha()) {
            val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            c.drawColor(Color.rgb(8, 7, 16))
            c.drawBitmap(src, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
            return out
        }
        if (src.config == Bitmap.Config.ARGB_8888) return src
        return src.copy(Bitmap.Config.ARGB_8888, false) ?: src
    }

    /** Centre crop to the target shape, then scale down. This is what the player previews. */
    fun crop(src: Bitmap, w: Int, h: Int): Bitmap {
        val targetRatio = w.toFloat() / h.toFloat()
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val cropW: Int
        val cropH: Int
        if (srcRatio > targetRatio) {
            cropH = src.height
            cropW = (src.height * targetRatio).toInt().coerceAtLeast(1)
        } else {
            cropW = src.width
            cropH = (src.width / targetRatio).toInt().coerceAtLeast(1)
        }
        val x = (src.width - cropW) / 2
        val y = (src.height - cropH) / 2
        val piece = Bitmap.createBitmap(src, x, y, cropW, cropH)
        val out = Bitmap.createScaledBitmap(piece, w, h, true)
        if (out !== piece) piece.recycle()
        return out
    }

    /** JPEG bytes as base64. Small on purpose: the database is not a photo store. */
    fun encode(bmp: Bitmap, quality: Int): String? = try {
        val bytes = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, bytes)
        Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
    } catch (e: Throwable) {
        Diag.log("photo-encode: " + (e.message ?: e.javaClass.simpleName))
        null
    }

    /** Decoded once per distinct string, then kept. */
    fun bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        cache.get(base64)?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            cache.put(base64, bmp)
            bmp
        } catch (e: Throwable) {
            null
        }
    }

    /** Rough size of the stored text, for the line under the buttons. */
    fun kb(base64: String?): Int = if (base64.isNullOrBlank()) 0 else base64.length * 3 / 4 / 1024
}
