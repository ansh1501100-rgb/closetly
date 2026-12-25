package com.closetly.app.core.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.closetly.app.data.local.entity.OutfitEntity
import com.closetly.app.data.local.entity.OutfitWearLogEntity
import com.closetly.app.data.local.entity.WardrobeItemEntity
import com.closetly.app.data.local.entity.WishlistItemEntity
import com.closetly.app.data.repository.UserProfilePreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ClosetlyExportPayload(
    val exportedAtMillis: Long,
    val appVersion: String = "1.0.0",
    val preferences: UserProfilePreferences,
    val wardrobeItems: List<WardrobeItemEntity>,
    val outfits: List<OutfitEntity>,
    val wearLogs: List<OutfitWearLogEntity>,
    val wishlistItems: List<WishlistItemEntity>
)

object DataExportHelper {
    suspend fun exportAndShare(
        context: Context,
        payload: ClosetlyExportPayload
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
            val adapter = moshi.adapter(ClosetlyExportPayload::class.java).indent("  ")
            val json = adapter.toJson(payload)

            val exportDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
            val file = File(exportDir, "closetly_backup_${System.currentTimeMillis()}.json")
            file.writeText(json)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Closetly Wardrobe Data Export")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, "Export Closetly Data").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
