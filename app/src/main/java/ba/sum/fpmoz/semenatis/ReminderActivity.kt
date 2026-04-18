package ba.sum.fpmoz.semenatis

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.*
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class ReminderActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var reminderList: ListView
    private lateinit var fieldSpinner: Spinner
    private lateinit var input: EditText

    private val reminders = mutableListOf<String>()
    private val reminderIds = mutableListOf<String>()

    private val fieldNames = mutableListOf<String>()
    private val fieldIds = mutableListOf<String>()

    private var selectedDate = ""

    private var editingReminderId: String? = null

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
            val fieldId = fieldIds[fieldSpinner.selectedItemPosition]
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
                editingReminderId = reminderId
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

        val datePicker = findViewById<DatePicker>(R.id.datePicker)
        input = findViewById(R.id.reminderInput)
        val addBtn = findViewById<Button>(R.id.addReminderButton)

        reminderList = findViewById(R.id.reminderList)
        fieldSpinner = findViewById(R.id.fieldSpinner)

        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val calendar = Calendar.getInstance()
        selectedDate = format.format(calendar.time)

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

                    fieldSpinner.adapter = ArrayAdapter(
                        this,
                        android.R.layout.simple_spinner_item,
                        fieldNames
                    )
                }
        }

        // 📅 promjena datuma
        datePicker.setOnDateChangedListener { _, year, month, day ->
            calendar.set(year, month, day)
            selectedDate = format.format(calendar.time)
            loadReminders()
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

            val fieldId = fieldIds[fieldSpinner.selectedItemPosition]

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

        // 🔄 promjena parcele
        fieldSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                loadReminders()
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        // 🔻 navigation
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.selectedItemId = R.id.nav_reminder

        bottomNav.setOnItemSelectedListener {

            when (it.itemId) {
                R.id.nav_home -> startActivity(Intent(this, HomeActivity::class.java))
                R.id.nav_work -> startActivity(Intent(this, WorkActivity::class.java))
                R.id.nav_reminder -> {}
                R.id.nav_calc -> {startActivity(Intent(this, CalculatorActivity::class.java))}
                R.id.nav_weather -> {startActivity(Intent(this, WeatherActivity::class.java))}
            }

            true
        }

        loadReminders()
    }

    private fun loadReminders() {

        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (fieldIds.isEmpty()) return

        val fieldId = fieldIds[fieldSpinner.selectedItemPosition]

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

                reminderList.adapter = ReminderAdapter()
            }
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