package ba.sum.fpmoz.semenatis

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CalculatorActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var fieldSpinner: MaterialAutoCompleteTextView

    private val fieldNames = mutableListOf<String>()
    private val fieldIds = mutableListOf<String>()

    private var selectedFieldIndex = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calculator)

        db = FirebaseFirestore.getInstance()

        fieldSpinner = findViewById(R.id.fieldSpinner)

        val costInput = findViewById<EditText>(R.id.costInput)
        val yieldInput = findViewById<EditText>(R.id.yieldInput)
        val priceInput = findViewById<EditText>(R.id.priceInput)
        val calcBtn = findViewById<Button>(R.id.calcButton)
        val resultCard = findViewById<MaterialCardView>(R.id.resultCard)
        val resultText = findViewById<TextView>(R.id.resultText)
        val resultDetails = findViewById<TextView>(R.id.resultDetails)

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

                    fieldSpinner.setupFieldDropdown(fieldNames) { position ->
                        selectedFieldIndex = position
                    }
                }
        }

        // 🧮 IZRAČUN
        calcBtn.setOnClickListener {

            val cost = costInput.text.toString().toDoubleOrNull() ?: 0.0
            val yield = yieldInput.text.toString().toDoubleOrNull() ?: 0.0
            val price = priceInput.text.toString().toDoubleOrNull() ?: 0.0

            val income = yield * price
            val profit = income - cost

            // 📊 PRIKAZ: zarada istaknuta, gubitak u boji greške
            resultText.text = "${profit.money()} €"
            resultText.setTextColor(
                MaterialColors.getColor(
                    resultText,
                    if (profit < 0) com.google.android.material.R.attr.colorError
                    else com.google.android.material.R.attr.colorOnPrimaryContainer
                )
            )
            resultDetails.text = "Prihod: ${income.money()} €\nTrošak: ${cost.money()} €"
            resultCard.visibility = View.VISIBLE

            // 🔥 SPREMI U FIRESTORE
            val index = selectedFieldIndex
            if (userId != null && index >= 0 && index < fieldIds.size) {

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
        setupBottomNav(R.id.nav_calc)
    }
}
