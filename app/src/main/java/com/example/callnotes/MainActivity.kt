package com.example.callnotes

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val navy = Color.rgb(20, 38, 79)
    private val blue = Color.rgb(49, 92, 222)
    private val pale = Color.rgb(242, 245, 252)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNeededPermissions()
        showHome()
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG, Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 77)
    }

    private fun showHome() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(pale) }
        val header = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 28, 24, 24); setBackgroundColor(navy) }
        header.addView(label("CALL NOTES", 12, Color.rgb(177, 196, 255), true))
        header.addView(label("Your conversations,\nremembered clearly.", 26, Color.WHITE, true).apply { setPadding(0, 10, 0, 8) })
        header.addView(label("Save a quick note after every call.", 14, Color.rgb(220, 228, 246), false))
        root.addView(header)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18, 18, 18, 24) }
        content.addView(label("Quick note", 20, navy, true))
        content.addView(label("Your latest call details are filled in when available.", 13, Color.DKGRAY, false).apply { setPadding(0, 4, 0, 14) })
        val prefs = getSharedPreferences("call_state", MODE_PRIVATE)
        val caller = EditText(this).field("Caller name", prefs.getString("last_caller_name", "") ?: "")
        val number = EditText(this).field("Mobile number", prefs.getString("last_number", "") ?: "")
        val type = callType(prefs.getInt("last_call_type", 0))
        content.addView(caller); content.addView(number)
        content.addView(label("Call type: $type", 13, Color.DKGRAY, false).apply { setPadding(4, 8, 4, 8) })
        val note = EditText(this).apply {
            hint = "Write your conversation notes here…"
            minLines = 5; gravity = Gravity.TOP or Gravity.START
            setPadding(14, 14, 14, 14); setTextColor(navy); setHintTextColor(Color.GRAY)
            background = rounded(Color.WHITE, 14)
        }
        content.addView(note, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
        val save = button("Save note to phone", blue)
        content.addView(save, LinearLayout.LayoutParams(-1, 52).apply { topMargin = 14 })
        save.setOnClickListener {
            if (note.text.toString().isBlank()) { toast("Please enter a note first"); return@setOnClickListener }
            try {
                val file = NoteStorage.save(this, caller.text.toString(), number.text.toString(), type, note.text.toString())
                toast("Saved: Download/CallNotes/$file")
                note.text.clear()
            } catch (e: Exception) { toast("Could not save note: ${e.message}") }
        }
        val saved = button("View saved notes", navy)
        content.addView(saved, LinearLayout.LayoutParams(-1, 50).apply { topMargin = 10 })
        saved.setOnClickListener { showSavedNotes() }
        val hint = label("Files are saved as .txt in Downloads / CallNotes.", 12, Color.DKGRAY, false)
        content.addView(hint.apply { setPadding(4, 14, 4, 0) })
        root.addView(content)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun showSavedNotes() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18, 24, 18, 18); setBackgroundColor(pale) }
        root.addView(label("Saved notes", 24, navy, true))
        root.addView(label("Text files in Downloads/CallNotes", 13, Color.DKGRAY, false).apply { setPadding(0, 5, 0, 16) })
        val back = button("← Back", navy); root.addView(back); back.setOnClickListener { showHome() }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)
        try {
            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            contentResolver.query(collection, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED, MediaStore.MediaColumns._ID, MediaStore.MediaColumns.RELATIVE_PATH), "${MediaStore.MediaColumns.RELATIVE_PATH}=?", arrayOf("Download/CallNotes/"), "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { c ->
                val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                while (c.moveToNext()) {
                    val name = c.getString(nameCol)
                    val id = c.getLong(idCol)
                    val uri = Uri.withAppendedPath(collection, id.toString())
                    val item = button("📄  $name", Color.WHITE).apply { setTextColor(navy); gravity = Gravity.START or Gravity.CENTER_VERTICAL }
                    list.addView(item, LinearLayout.LayoutParams(-1, 54).apply { topMargin = 7 })
                    item.setOnClickListener { openText(uri) }
                }
            }
        } catch (_: Exception) { }
        if (list.childCount == 0) list.addView(label("No saved notes yet.", 14, Color.DKGRAY, false).apply { setPadding(4, 20, 4, 10) })
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun openText(uri: Uri) {
        try { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "text/plain").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
        catch (_: Exception) { toast("No text viewer is available on this phone.") }
    }

    private fun callType(value: Int): String = when (value) {
        1 -> "Incoming"; 2 -> "Outgoing"; 3 -> "Missed"; 5 -> "Rejected"; else -> "Not available"
    }
    private fun EditText.field(hintText: String, value: String) = EditText(this).apply {
        hint = hintText; setText(value); setSingleLine(true);setPadding(14, 4, 14, 4)
        setTextColor(navy); setHintTextColor(Color.GRAY); background = rounded(Color.WHITE, 12)
        layoutParams = LinearLayout.LayoutParams(-1, 52).apply { bottomMargin = 9 }
    }
    private fun label(text: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply { this.text = text; textSize = size.toFloat(); setTextColor(color); if (bold) setTypeface(null, 1) }
    private fun button(text: String, color: Int) = Button(this).apply { this.text = text; isAllCaps = false; setTextColor(if (color == Color.WHITE) navy else Color.WHITE); background = rounded(color, 14) }
    private fun rounded(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat() }
    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
