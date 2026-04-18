package ba.sum.fpmoz.semenatis

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import okhttp3.*
import org.json.JSONObject
import java.io.IOException

class WeatherActivity : AppCompatActivity() {

    private val client = OkHttpClient()

    private val API_KEY = "f719fcb8e2676f51396a34ac646ed4ad"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_weather)

        val cityInput = findViewById<EditText>(R.id.cityInput)
        val button = findViewById<Button>(R.id.getWeatherBtn)
        val result = findViewById<TextView>(R.id.weatherResult)

        button.setOnClickListener {

            val city = cityInput.text.toString()

            if (city.isEmpty()) {
                Toast.makeText(this, "Unesi grad", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val url = "https://api.openweathermap.org/data/2.5/weather?q=$city&units=metric&appid=$API_KEY"

            val request = Request.Builder().url(url).build()

            client.newCall(request).enqueue(object : Callback {

                override fun onFailure(call: Call, e: IOException) {
                    runOnUiThread {
                        result.text = "Greška pri dohvaćanju"
                    }
                }

                override fun onResponse(call: Call, response: Response) {

                    val body = response.body?.string()
                    val json = JSONObject(body!!)

                    val temp = json.getJSONObject("main").getDouble("temp")
                    val desc = json.getJSONArray("weather")
                        .getJSONObject(0)
                        .getString("description")

                    val wind = json.getJSONObject("wind").getDouble("speed")

                    runOnUiThread {
                        result.text = """
                            🌡 Temperatura: $temp °C
                            ☁️ Vrijeme: $desc
                            💨 Vjetar: $wind m/s
                        """.trimIndent()
                    }
                }
            })
        }

        // 🔻 NAVIGATION
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.selectedItemId = R.id.nav_weather

        bottomNav.setOnItemSelectedListener {

            when (it.itemId) {
                R.id.nav_home -> startActivity(Intent(this, HomeActivity::class.java))
                R.id.nav_work -> startActivity(Intent(this, WorkActivity::class.java))
                R.id.nav_reminder -> startActivity(Intent(this, ReminderActivity::class.java))
                R.id.nav_calc -> startActivity(Intent(this, CalculatorActivity::class.java))
                R.id.nav_weather -> {}
            }

            true
        }
    }
}