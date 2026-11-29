package ba.sum.fpmoz.semenatis

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class ReminderActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var reminderList: ListView
    private lateinit var fieldSpinner: MaterialAutoCompleteTextView
    private lateinit var input: EditText
    private lateinit var addBtn: MaterialButton
    private lateinit var emptyReminders: TextView

    private val reminders = mutableListOf<String>()
    private val reminderIds = mutableListOf<String>()

    private val fieldNames = mutableListOf<String>()
    private val fieldIds = mutableListOf<String>()

    private var selectedDate = ""

    private var editingReminderId: String? = null

    private var selectedFieldIndex = -1

    inner class ReminderAdapter : BaseAdapter() {

        override fun getCount(): Int = reminders.size
        override fun getItem(position: Int): Any = reminders[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup?): android.view.View {

            val view = layoutInflater.inflate(R.layout.reminder_item, parent, false)

            val text = view.findViewById<TextView>(R.id.reminderText)
            val editBtn = view.findViewById<ImageView>(R.id.editBtn)
            val deleteBtn = view.findViewById<ImageView>(R.id.deleteBtn)

            text.text = reminders[position]

            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return view
            if (selectedFieldIndex !in fieldIds.indices) return view
            val fieldId = fieldIds[selectedFieldIndex]
            val reminderId = reminderIds[position]

            // 🗑 DELETE
            deleteBtn.setOnClickListener {

                db.collection("users")
                    .document(userId)
                    .collection("fields")
                    .document(fieldId)
                    .collection("reminders")
                    .document(reminderId)
                    .delete()

                Toast.makeText(this@ReminderActivity, "Obrisano", Toast.LENGTH_SHORT).show()
                loadReminders()
            }

            // ✏️ EDIT
            editBtn.setOnClickListener {
                input.setText(reminders[position])
                input.setSelection(input.text.length)
                input.requestFocus()
                editingReminderId = reminderId
                addBtn.setText(R.string.action_save_changes)
            }

            return view
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_reminder)

        // 🔔 Android 13+ permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        db = FirebaseFirestore.getInstance()

        val dateInput = findViewById<EditText>(R.id.reminderDate)
        input = findViewById(R.id.reminderInput)
        addBtn = findViewById(R.id.addReminderButton)
        emptyReminders = findViewById(R.id.emptyReminders)

        reminderList = findViewById(R.id.reminderList)
        fieldSpinner = findViewById(R.id.fieldSpinner)

        selectedDate = Ui.todayStored()
        dateInput.setText(Ui.toDisplay(selectedDate))

        val userId = FirebaseAuth.getInstance().currentUser?.uid

        // 🔹 učitaj parcele
        if (userId != null) {
            db.collection("users")
                .document(userId)
                .collection("fields")
                .get()
                .addOnSuccessListener {

                    fieldNames.clear()
                    fieldIds.clear()

                    for (doc in it) {
                        fieldNames.add(doc.getString("name") ?: "")
                        fieldIds.add(doc.id)
                    }

                    // 🔄 promjena parcele
                    fieldSpinner.setupFieldDropdown(fieldNames) { position ->
                        selectedFieldIndex = position
                        loadReminders()
                    }

                    if (fieldIds.isEmpty()) showReminders()
                }
        }

        // 📅 promjena datuma
        dateInput.setOnClickListener {
            pickDate(selectedDate) { picked ->
                selectedDate = picked
                dateInput.setText(Ui.toDisplay(picked))
                loadReminders()
            }
        }

        // ➕ ADD / ✏️ UPDATE
        addBtn.setOnClickListener {

            val text = input.text.toString().trim()
            val userId = FirebaseAuth.getInstance().currentUser?.uid

            if (userId == null) {
                Toast.makeText(this, "Nisi loginan", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (text.isEmpty()) {
                Toast.makeText(this, "Unesi podsjetnik", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (fieldIds.isEmpty()) {
                Toast.makeText(this, "Nema parcela", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedFieldIndex !in fieldIds.indices) {
                Toast.makeText(this, "Odaberi parcelu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fieldId = fieldIds[selectedFieldIndex]

            val reminder = hashMapOf(
                "date" to selectedDate,
                "text" to text
            )

            val ref = db.collection("users")
                .document(userId)
                .collection("fields")
                .document(fieldId)
                .collection("reminders")

            if (editingReminderId != null) {
                // ✏️ UPDATE
                ref.document(editingReminderId!!)
                    .update(reminder as Map<String, Any>)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Ažurirano", Toast.LENGTH_SHORT).show()
                        editingReminderId = null
                        addBtn.setText(R.string.action_add_reminder)
                        input.text.clear()
                        loadReminders()
                    }
            } else {

                val calendarNotif = Calendar.getInstance()
                val formatNotif = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

                val date = try {
                    formatNotif.parse(selectedDate)
                } catch (e: Exception) {
                    null
                }

                if (date != null) {
                    calendarNotif.time = date
                } else {
                    Toast.makeText(this, "Greška u datumu", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                // ⏰ vrijeme 08:00
                calendarNotif.set(Calendar.HOUR_OF_DAY, 8)
                calendarNotif.set(Calendar.MINUTE, 0)
                calendarNotif.set(Calendar.SECOND, 0)

                if (calendarNotif.timeInMillis < System.currentTimeMillis()) {
                    calendarNotif.add(Calendar.DAY_OF_MONTH, 1)
                }

                // 🔔 NOTIFIKACIJA
                scheduleNotification(text, calendarNotif)

                // 🔥 FIRESTORE
                ref.add(reminder)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Dodano", Toast.LENGTH_SHORT).show()
                        input.text.clear()
                        loadReminders()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Greška: ${it.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }

        // 🔻 navigation
        setupBottomNav(R.id.nav_reminder)

        loadReminders()
    }

    private fun loadReminders() {

        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (selectedFieldIndex !in fieldIds.indices) return

        val fieldId = fieldIds[selectedFieldIndex]

        db.collection("users")
            .document(userId)
            .collection("fields")
            .document(fieldId)
            .collection("reminders")
            .whereEqualTo("date", selectedDate)
            .get()
            .addOnSuccessListener {

                reminders.clear()
                reminderIds.clear()

                for (doc in it) {
                    reminders.add(doc.getString("text") ?: "")
                    reminderIds.add(doc.id)
                }

                showReminders()
            }
    }

    private fun showReminders() {
        reminderList.adapter = ReminderAdapter()
        emptyReminders.visibility = if (reminders.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun scheduleNotification(text: String, calendar: Calendar) {

        val intent = Intent(this, ReminderReceiver::class.java)
        intent.putExtra("text", text)

        val pendingIntent = android.app.PendingIntent.getBroadcast(
            this,
            0,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = getSystemService(ALARM_SERVICE) as android.app.AlarmManager

        alarmManager.set(
            android.app.AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )
    }
}