package ba.sum.fpmoz.semenatis

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class HomeActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var fieldList: ListView
    private lateinit var emptyFields: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        db = FirebaseFirestore.getInstance()

        val nameInput = findViewById<EditText>(R.id.fieldName)
        val cropInput = findViewById<EditText>(R.id.fieldCrop)
        val sizeInput = findViewById<EditText>(R.id.fieldSize)
        val addButton = findViewById<Button>(R.id.addFieldButton)
        val message = findViewById<TextView>(R.id.messageText)
        fieldList = findViewById(R.id.fieldList)
        emptyFields = findViewById(R.id.emptyFields)

        // 🔹 DODAVANJE PARCELE
        addButton.setOnClickListener {

            val name = nameInput.text.toString().trim()
            val crop = cropInput.text.toString().trim()
            val size = sizeInput.text.toString().toDoubleOrNull() ?: 0.0

            if (name.isEmpty()) {
                message.text = "Unesi naziv parcele"
                return@setOnClickListener
            }

            val userId = FirebaseAuth.getInstance().currentUser?.uid

            if (userId != null) {
                val field = hashMapOf(
                    "name" to name,
                    "crop" to crop,
                    "size" to size
                )

                db.collection("users")
                    .document(userId)
                    .collection("fields")
                    .add(field)
                    .addOnSuccessListener {
                        message.text = "Parcela dodana"
                        nameInput.text.clear()
                        cropInput.text.clear()
                        sizeInput.text.clear()
                        loadFields()
                    }
                    .addOnFailureListener {
                        message.text = it.message
                    }
            } else {
                message.text = "Nisi loginan"
            }
        }

        // 🔻 BOTTOM NAVIGATION
        setupBottomNav(R.id.nav_home)

        loadFields()
    }

    // 🔹 LISTA PARCELA
    private fun loadFields() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .collection("fields")
            .get()
            .addOnSuccessListener {

                val items = it.map { doc ->
                    val crop = doc.getString("crop").orEmpty()
                    val size = doc.getDouble("size") ?: 0.0
                    val subtitle = listOf(crop, if (size > 0) "${size.money()} ha" else "")
                        .filter { s -> s.isNotBlank() }
                        .joinToString(" · ")
                    CardItem(doc.getString("name").orEmpty(), subtitle)
                }

                fieldList.adapter = CardListAdapter(this, items, R.drawable.ic_eco)
                emptyFields.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            }
    }
}
