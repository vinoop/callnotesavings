package com.example.callnotes

import android.app.Activity
import android.graphics.Color
import android.os.Bundle 
import android.view.Gravity
import android.widget.*

class PopupActivity : Activity() {
    private val navy = Color.rgb(20, 38, 79)
    private val blue = Color.rgb(49, 92, 222)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("call_state", MODE_PRIVATE)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 22, 22, 22); setBackgroundColor(Color.rgb(242,245,252)) }
        root.addView(TextView(this).apply { text = "CALL NOTES"; textSize = 12f; setTextColor(blue); setTypeface(null, 1) })
        root.addView(TextView(this).apply { text = "How did the call go?"; textSize = 24f; setTextColor(navy); setTypeface(null, 1); setPadding(0, 8, 0, 16) })
        val caller = field("Caller name", prefs.getString("last_caller_name", "") ?: "")
        val number = field("Mobile number", prefs.getString("last_number", "") ?: "")
        root.addView(caller); root.addView(number)
        root.addView(TextView(this).apply { text = "Add your personal notes"; textSize = 14f; setTextColor(navy); setPadding(2, 8, 0, 6) })
        val note = EditText(this).apply { hint = "Type important points, follow-ups or reminders…"; minLines = 5; gravity = Gravity.TOP; setPadding(14,14,14,14); setTextColor(navy); background = rounded(Color.WHITE) }
        root.addView(note)
        val save = Button(this).apply { text = "Save as TXT"; isAllCaps = false; setTextColor(Color.WHITE); background = rounded(blue) }
        root.addView(save)
        save.setOnClickListener {
            if (note.text.toString().isBlank()) { Toast.makeText(this, "Please enter a note", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            try {
                val type = when (prefs.getInt("last_call_type", 0)) { 1 -> "Incoming"; 2 -> "Outgoing"; 3 -> "Missed"; 5 -> "Rejected"; else -> "Not available" }
                val filename = NoteStorage.save(this, caller.text.toString(), number.text.toString(), type, note.text.toString())
                Toast.makeText(this, "Saved to Downloads/CallNotes/$filename", Toast.LENGTH_LONG).show()
                finish()
            } catch (e: Exception) { Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_LONG).show() }
        }
        setContentView(ScrollView(this).apply { addView(root) })
    }
    private fun field(hintText: String, value: String) = EditText(this).apply { hint = hintText; setText(value); setSingleLine(true); setPadding(14, 4, 14, 4); setTextColor(navy); background = rounded(Color.WHITE); layoutParams = LinearLayout.LayoutParams(-1, 52).apply { bottomMargin = 9 } }
    private fun rounded(color: Int) = android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = 14f }
}
