package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.annotation.DrawableRes
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageUtils {
    const val PRESET_CLOUD = "preset:cloud"
    const val PRESET_SECURITY = "preset:security"
    const val PRESET_ANALYTICS = "preset:analytics"
    const val PRESET_HERO = "preset:hero"
    const val PRESET_LOGO = "preset:logo"

    val productPresets = listOf(
        PRESET_CLOUD to "Cloud Node",
        PRESET_SECURITY to "Firewall Shield",
        PRESET_ANALYTICS to "Neural Analytics",
        PRESET_HERO to "Control Deck"
    )

    @DrawableRes
    fun presetDrawableRes(presetKey: String?): Int? = when (presetKey) {
        PRESET_CLOUD -> R.drawable.img_panel_cloud
        PRESET_SECURITY -> R.drawable.img_panel_security
        PRESET_ANALYTICS -> R.drawable.img_panel_analytics
        PRESET_HERO -> R.drawable.img_hero_banner
        PRESET_LOGO -> R.drawable.img_app_logo
        else -> null
    }

    fun decodeBase64Bitmap(dataUriOrBase64: String?): Bitmap? {
        if (dataUriOrBase64.isNullOrBlank()) return null
        if (!dataUriOrBase64.startsWith("data:image/")) return null
        return try {
            val base64Part = dataUriOrBase64.substringAfter("base64,", "")
            if (base64Part.isBlank()) return null
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun compressUriToDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                val sampleSize = (maxDim / 512).coerceAtLeast(1)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext Result.failure(IllegalArgumentException("Could not decode selected image"))

                val scale = 480f / max(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
                val finalBitmap = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        rawBitmap,
                        (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                        (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    rawBitmap
                }

                val out = ByteArrayOutputStream()
                var quality = 78
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                while (out.size() > 140_000 && quality > 30) {
                    out.reset()
                    quality -= 12
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                }
                val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val dataUri = "data:image/jpeg;base64,$encoded"
                if (dataUri.length > 240_000) {
                    Result.failure(IllegalArgumentException("Image is too large even after compression"))
                } else {
                    Result.success(dataUri)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
