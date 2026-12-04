package com.example.workinghours.data.local

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.sqlite.db.SimpleSQLiteQuery
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object DatabaseBackupHelper {

    const val BACKUP_FILENAME = "WorkingHours_Backup.db"

    fun backupToWorkingHoursFolder(context: Context, database: AppDatabase): String? {
        return try {
            database.openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)"))

            val dbFile = context.getDatabasePath("working_hours.db")
            if (!dbFile.exists()) return null

            val folder = File(Environment.getExternalStorageDirectory(), "WorkingHours")
            if (!folder.exists()) {
                folder.mkdirs()
            }

            val targetFile = File(folder, BACKUP_FILENAME)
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

            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
            val selectionArgs = arrayOf(BACKUP_FILENAME)
            resolver.delete(collection, selection, selectionArgs)

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, BACKUP_FILENAME)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/WorkingHours/")
            }

            val uri = resolver.insert(collection, contentValues) ?: return null
            resolver.openOutputStream(uri)?.use { output ->
                FileInputStream(dbFile).use { input ->
                    input.copyTo(output)
                }
            }
            "Download/WorkingHours/$BACKUP_FILENAME"
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun importDatabase(context: Context, sourceUri: Uri): Boolean {
        return try {
            val dbFile = context.getDatabasePath("working_hours.db")
            val walFile = File(dbFile.path + "-wal")
            val shmFile = File(dbFile.path + "-shm")

            if (walFile.exists()) walFile.delete()
            if (shmFile.exists()) shmFile.delete()

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return false

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
