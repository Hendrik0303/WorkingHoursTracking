package com.example.keysightworkinghours.data.local

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.sqlite.db.SimpleSQLiteQuery
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object DatabaseBackupHelper {

    const val BACKUP_FILENAME = "KeysightWorkingHours_Backup.db"

    fun backupToKeysightFolder(context: Context, database: AppDatabase): String? {
        return try {
            database.openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)"))

            val dbFile = context.getDatabasePath("working_hours.db")
            if (!dbFile.exists()) return null

            // Try direct file creation in top-level /sdcard/Keysight/
            val keysightDir = File(Environment.getExternalStorageDirectory(), "Keysight")
            if (!keysightDir.exists()) {
                keysightDir.mkdirs()
            }

            val targetFile = File(keysightDir, BACKUP_FILENAME)
            if (targetFile.exists()) {
                targetFile.delete()
            }

            FileInputStream(dbFile).use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }

            targetFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            fallbackMediaStoreBackup(context, database)
        }
    }

    private fun fallbackMediaStoreBackup(context: Context, database: AppDatabase): String? {
        return try {
            database.openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)"))

            val dbFile = context.getDatabasePath("working_hours.db")
            if (!dbFile.exists()) return null

            val resolver = context.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Files.getContentUri("external")
            }

            // Delete old backup if it exists
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
            val selectionArgs = arrayOf(BACKUP_FILENAME)
            resolver.delete(collection, selection, selectionArgs)

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, BACKUP_FILENAME)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/Keysight/")
            }

            val uri = resolver.insert(collection, contentValues) ?: return null
            resolver.openOutputStream(uri)?.use { output ->
                FileInputStream(dbFile).use { input ->
                    input.copyTo(output)
                }
            }
            "Download/Keysight/$BACKUP_FILENAME"
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
