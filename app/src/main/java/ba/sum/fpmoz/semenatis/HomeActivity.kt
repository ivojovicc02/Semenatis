package ba.sum.fpmoz.semenatis

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class HomeActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        db = FirebaseFirestore.getInstance()

        val nameInput = findViewById<EditText>(R.id.fieldName)
        val cropInput = findViewById<EditText>(R.id.fieldCrop)
        val sizeInput = findViewById<EditText>(R.id.fieldSize)
        val addButton = findViewById<Button>(R.id.addFieldButton)
        val message = findViewById<TextView>(R.id.messageText)

        // 🔹 DODAVANJE PARCELE
        addButton.setOnClickListener {

            val name = nameInput.text.toString()
            val crop = cropInput.text.toString()
            val size = sizeInput.text.toString().toDoubleOrNull() ?: 0.0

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
                    }
                    .addOnFailureListener {
                        message.text = it.message
                    }
            } else {
                message.text = "Nisi loginan"
            }
        }

        // 🔻 BOTTOM NAVIGATION
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.setOnItemSelectedListener {

            when (it.itemId) {

                R.id.nav_home -> {
                    // već si na home, ne radi ništa
                }

                R.id.nav_work -> {
                    startActivity(Intent(this, WorkActivity::class.java))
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
}