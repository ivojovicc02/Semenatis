package ba.sum.fpmoz.semenatis

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CalculatorActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var fieldSpinner: Spinner

    private val fieldNames = mutableListOf<String>()
    private val fieldIds = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_calculator)

        db = FirebaseFirestore.getInstance()

        fieldSpinner = findViewById(R.id.fieldSpinner)

        val costInput = findViewById<EditText>(R.id.costInput)
        val yieldInput = findViewById<EditText>(R.id.yieldInput)
        val priceInput = findViewById<EditText>(R.id.priceInput)
        val calcBtn = findViewById<Button>(R.id.calcButton)
        val resultText = findViewById<TextView>(R.id.resultText)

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

                    fieldSpinner.adapter = ArrayAdapter(
                        this,
                        android.R.layout.simple_spinner_item,
                        fieldNames
                    )
                }
        }

        // 🧮 IZRAČUN
        calcBtn.setOnClickListener {

            val cost = costInput.text.toString().toDoubleOrNull() ?: 0.0
            val yield = yieldInput.text.toString().toDoubleOrNull() ?: 0.0
            val price = priceInput.text.toString().toDoubleOrNull() ?: 0.0

            val income = yield * price
            val profit = income - cost

            resultText.text = """
                Prihod: $income €
                Trošak: $cost €
                Zarada: $profit €
            """.trimIndent()

            // 🔥 SPREMI U FIRESTORE
            val index = fieldSpinner.selectedItemPosition
            if (userId != null && index >= 0) {

                val fieldId = fieldIds[index]

                val data = hashMapOf(
                    "cost" to cost,
                    "yield" to yield,
                    "price" to price,
                    "income" to income,
                    "profit" to profit
                )

                db.collection("users")
                    .document(userId)
                    .collection("fields")
                    .document(fieldId)
                    .collection("calculations")
                    .add(data)
            }
        }

        // 🔻 NAVIGATION
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.selectedItemId = R.id.nav_calc

        bottomNav.setOnItemSelectedListener {

            when (it.itemId) {
                R.id.nav_home -> startActivity(Intent(this, HomeActivity::class.java))
                R.id.nav_work -> startActivity(Intent(this, WorkActivity::class.java))
                R.id.nav_reminder -> startActivity(Intent(this, ReminderActivity::class.java))
                R.id.nav_calc -> {}
                R.id.nav_weather -> startActivity(Intent(this, WeatherActivity::class.java))
            }

            true
        }
    }
}