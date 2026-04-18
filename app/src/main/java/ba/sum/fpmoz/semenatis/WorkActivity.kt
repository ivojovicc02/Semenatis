package ba.sum.fpmoz.semenatis

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class WorkActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var fieldSpinner: Spinner
    private lateinit var workList: ListView

    private val fieldNames = mutableListOf<String>()
    private val fieldIds = mutableListOf<String>()
    private val works = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_work)

        db = FirebaseFirestore.getInstance()

        fieldSpinner = findViewById(R.id.fieldSpinner)
        workList = findViewById(R.id.workList)

        val typeInput = findViewById<EditText>(R.id.workType)
        val dateInput = findViewById<EditText>(R.id.workDate)
        val noteInput = findViewById<EditText>(R.id.workNote)
        val addButton = findViewById<Button>(R.id.addWorkButton)

        val userId = FirebaseAuth.getInstance().currentUser?.uid

        // 🔹 UČITAJ PARCELE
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

                    val adapter = ArrayAdapter(
                        this,
                        android.R.layout.simple_spinner_item,
                        fieldNames
                    )
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    fieldSpinner.adapter = adapter
                }
        }

        // 🔹 DODAJ RAD
        addButton.setOnClickListener {

            val type = typeInput.text.toString()
            val date = dateInput.text.toString()
            val note = noteInput.text.toString()

            val currentUser = FirebaseAuth.getInstance().currentUser?.uid

            if (currentUser == null) {
                Toast.makeText(this, "Nisi loginan", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (fieldIds.isEmpty()) {
                Toast.makeText(this, "Nema parcela", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val index = fieldSpinner.selectedItemPosition

            if (index < 0 || index >= fieldIds.size) {
                Toast.makeText(this, "Odaberi parcelu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (type.isEmpty()) {
                Toast.makeText(this, "Unesi tip rada", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fieldId = fieldIds[index]

            val work = hashMapOf(
                "type" to type,
                "date" to date,
                "note" to note
            )

            db.collection("users")
                .document(currentUser)
                .collection("fields")
                .document(fieldId)
                .collection("works")
                .add(work)
                .addOnSuccessListener {
                    Toast.makeText(this, "Rad dodan", Toast.LENGTH_SHORT).show()
                    loadWorks(fieldId)
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Greška: ${it.message}", Toast.LENGTH_LONG).show()
                }
        }

        // 🔹 PROMJENA PARCELE
        fieldSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                if (position < fieldIds.size) {
                    loadWorks(fieldIds[position])
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        // 🔻 BOTTOM NAVIGATION
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.selectedItemId = R.id.nav_work

        bottomNav.setOnItemSelectedListener {

            when (it.itemId) {

                R.id.nav_home -> {
                    startActivity(Intent(this, HomeActivity::class.java))
                }

                R.id.nav_work -> {
                    // već si ovdje
                }

                R.id.nav_reminder -> {
                    startActivity(Intent(this, ReminderActivity::class.java))
                }

                R.id.nav_calc -> {
                    startActivity(Intent(this, CalculatorActivity::class.java))
                }

                R.id.nav_weather -> {
                    startActivity(Intent(this, WeatherActivity::class.java))
                }
            }

            true
        }
    }

    // 🔹 UČITAJ RADOVE
    private fun loadWorks(fieldId: String) {

        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .collection("fields")
            .document(fieldId)
            .collection("works")
            .get()
            .addOnSuccessListener {

                works.clear()

                for (doc in it) {
                    val text = "${doc.getString("type")} - ${doc.getString("date")} (${doc.getString("note")})"
                    works.add(text)
                }

                workList.adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_list_item_1,
                    works
                )
            }
    }
}