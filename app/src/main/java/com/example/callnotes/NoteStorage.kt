package com.example.callnotes

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NoteStorage {
    fun save(context: Context, caller: String, number: String, callType: String, note: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeNumber = number.filter { it.isLetterOrDigit() }.take(18).ifBlank { "unknown" }
        val filename = "CallNote_${stamp}_$safeNumber.txt"
        val body = buildString {
            appendLine("CALL NOTES")
            appendLine("================================")
            appendLine("Caller: ${caller.ifBlank { "Unknown" }}")
            appendLine("Mobile: ${number.ifBlank { "Not available" }}")
            appendLine("Call type: $callType")
            appendLine("Saved: ${SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())}")
            appendLine("================================")
            appendLine()
            appendLine(note)
        }
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/CallNotes")
        }
        val collection = if (Build.VERSION.SDK_INT >= 29) MediaStore.Downloads.EXTERNAL_CONTENT_URI else MediaStore.Files.getContentUri("external")
        val uri = resolver.insert(collection, values) ?: throw IllegalStateException("Could not create note file")
        try {
            resolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(body) }
                ?: throw IllegalStateException("Could not open note file")
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return filename
    }
}
