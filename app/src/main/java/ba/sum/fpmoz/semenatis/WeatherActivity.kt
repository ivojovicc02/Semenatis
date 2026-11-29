package ba.sum.fpmoz.semenatis

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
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
        val weatherCard = findViewById<MaterialCardView>(R.id.weatherCard)
        val weatherCity = findViewById<TextView>(R.id.weatherCity)
        val weatherTemp = findViewById<TextView>(R.id.weatherTemp)

        // "Traži" na tastaturi radi isto što i dugme
        cityInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                button.performClick()
                true
            } else false
        }

        button.setOnClickListener {

            val city = cityInput.text.toString().trim()

            if (city.isEmpty()) {
                Toast.makeText(this, "Unesi grad", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val url = "https://api.openweathermap.org/data/2.5/weather?q=$city&units=metric&lang=hr&appid=$API_KEY"

            val request = Request.Builder().url(url).build()

            client.newCall(request).enqueue(object : Callback {

                override fun onFailure(call: Call, e: IOException) {
                    runOnUiThread {
                        weatherCity.text = city
                        weatherTemp.text = "—"
                        result.text = "Greška pri dohvaćanju. Provjeri internet vezu."
                        weatherCard.visibility = View.VISIBLE
                    }
                }

                override fun onResponse(call: Call, response: Response) {

                    val body = response.body?.string()

                    if (!response.isSuccessful || body == null) {

                        runOnUiThread {
                            Toast.makeText(
                                this@WeatherActivity,
                                "Pogrešan unos grada",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                        return
                    }

                    try {

                        val json = JSONObject(body)

                        val temp = json.getJSONObject("main")
                            .getDouble("temp")

                        val desc = json.getJSONArray("weather")
                            .getJSONObject(0)
                            .getString("description")

                        val wind = json.getJSONObject("wind")
                            .getDouble("speed")

                        val name = json.optString("name", city)

                        runOnUiThread {
                            weatherCity.text = name
                            weatherTemp.text = "${Math.round(temp)} °C"
                            result.text = "${desc.replaceFirstChar { it.uppercase() }}\nVjetar: $wind m/s"
                            weatherCard.visibility = View.VISIBLE
                        }

                    } catch (e: Exception) {

                        runOnUiThread {
                            Toast.makeText(
                                this@WeatherActivity,
                                "Pogrešan input",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            })
        }

        // 🔻 NAVIGATION
        setupBottomNav(R.id.nav_weather)
    }
}