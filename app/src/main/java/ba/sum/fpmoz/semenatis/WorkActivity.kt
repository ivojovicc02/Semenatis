package ba.sum.fpmoz.semenatis

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class WorkActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var fieldSpinner: MaterialAutoCompleteTextView
    private lateinit var workList: ListView
    private lateinit var emptyWorks: TextView

    private val fieldNames = mutableListOf<String>()
    private val fieldIds = mutableListOf<String>()
    private val works = mutableListOf<CardItem>()

    private var selectedFieldIndex = -1
    private var selectedDate = Ui.todayStored()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_work)

        db = FirebaseFirestore.getInstance()

        fieldSpinner = findViewById(R.id.fieldSpinner)
        workList = findViewById(R.id.workList)
        emptyWorks = findViewById(R.id.emptyWorks)

        val typeInput = findViewById<EditText>(R.id.workType)
        val dateInput = findViewById<EditText>(R.id.workDate)
        val noteInput = findViewById<EditText>(R.id.workNote)
        val addButton = findViewById<Button>(R.id.addWorkButton)

        // 📅 DATUM: klik otvara date picker, sprema se kao "yyyy-MM-dd"
        dateInput.setText(Ui.toDisplay(selectedDate))
        dateInput.setOnClickListener {
            pickDate(selectedDate) { picked ->
                selectedDate = picked
                dateInput.setText(Ui.toDisplay(picked))
            }
        }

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

                    // 🔹 PROMJENA PARCELE
                    fieldSpinner.setupFieldDropdown(fieldNames) { position ->
                        selectedFieldIndex = position
                        loadWorks(fieldIds[position])
                    }

                    if (fieldIds.isEmpty()) showWorks()
                }
        }

        // 🔹 DODAJ RAD
        addButton.setOnClickListener {

            val type = typeInput.text.toString().trim()
            val note = noteInput.text.toString().trim()

            val currentUser = FirebaseAuth.getInstance().currentUser?.uid

            if (currentUser == null) {
                Toast.makeText(this, "Nisi loginan", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (fieldIds.isEmpty()) {
                Toast.makeText(this, "Nema parcela", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val index = selectedFieldIndex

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
                "date" to selectedDate,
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
                    typeInput.text.clear()
                    noteInput.text.clear()
                    loadWorks(fieldId)
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Greška: ${it.message}", Toast.LENGTH_LONG).show()
                }
        }

        // 🔻 BOTTOM NAVIGATION
        setupBottomNav(R.id.nav_work)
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

                // najnoviji radovi prvi (datum je "yyyy-MM-dd" pa se sortira kao tekst)
                val sortedDocs = it.documents.sortedByDescending { d -> d.getString("date").orEmpty() }
                works.clear()
                for (doc in sortedDocs) {
                    val date = Ui.toDisplay(doc.getString("date"))
                    val note = doc.getString("note").orEmpty()
                    val subtitle = listOf(date, note).filter { s -> s.isNotBlank() }.joinToString(" · ")
                    works.add(CardItem(doc.getString("type").orEmpty(), subtitle))
                }

                showWorks()
            }
    }

    private fun showWorks() {
        workList.adapter = CardListAdapter(this, works, R.drawable.ic_work)
        emptyWorks.visibility = if (works.isEmpty()) View.VISIBLE else View.GONE
    }
}
