package ba.sum.fpmoz.semenatis

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Filter
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Zajednički UI pomoćnici za sve ekrane.
 */
object Ui {

    /** Format u kojem se datum sprema u Firestore (ostaje isti kao prije). */
    val storeFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    /** Format u kojem se datum prikazuje korisniku. */
    val displayFormat = SimpleDateFormat("dd.MM.yyyy.", Locale.getDefault())

    fun todayStored(): String = storeFormat.format(Calendar.getInstance().time)

    /** "2026-04-23" -> "23.04.2026." (ako ne uspije, vrati original). */
    fun toDisplay(stored: String?): String {
        if (stored.isNullOrBlank()) return ""
        return try {
            displayFormat.format(storeFormat.parse(stored)!!)
        } catch (e: Exception) {
            stored
        }
    }
}

/**
 * Bottom navigacija: jedna implementacija umjesto kopije u svakoj Activity.
 * Prelazak je bez animacije, pa se tabovi mijenjaju bez "treptanja".
 */
fun AppCompatActivity.setupBottomNav(currentItemId: Int) {
    val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
    bottomNav.selectedItemId = currentItemId

    bottomNav.setOnItemSelectedListener { item ->
        if (item.itemId == currentItemId) return@setOnItemSelectedListener true

        val target = when (item.itemId) {
            R.id.nav_home -> HomeActivity::class.java
            R.id.nav_work -> WorkActivity::class.java
            R.id.nav_reminder -> ReminderActivity::class.java
            R.id.nav_calc -> CalculatorActivity::class.java
            R.id.nav_weather -> WeatherActivity::class.java
            else -> return@setOnItemSelectedListener false
        }

        val intent = Intent(this, target)
        if (target == HomeActivity::class.java) {
            // vrati postojeći Home umjesto da praviš novi
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)

        // Home ostaje u pozadini; ostali tabovi se zatvaraju, pa se back stack ne gomila
        // i "Nazad" s bilo kojeg taba vodi na Home.
        if (this !is HomeActivity) finish()

        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)

        // false = tab se ne označava ovdje (ekran koji se otvara označi svoj)
        false
    }
}

/**
 * Material dropdown za odabir parcele (zamjena za Spinner).
 * Automatski odabere prvu parcelu i javi indeks kroz [onSelected].
 */
fun MaterialAutoCompleteTextView.setupFieldDropdown(
    names: List<String>,
    onSelected: (Int) -> Unit
) {
    setAdapter(NoFilterAdapter(context, names))
    setOnItemClickListener { _, _, position, _ -> onSelected(position) }

    if (names.isNotEmpty()) {
        setText(names[0], false)
        onSelected(0)
    } else {
        setText("", false)
    }
}

/** ArrayAdapter koji ne filtrira, inače dropdown nakon odabira pokaže samo jednu stavku. */
private class NoFilterAdapter(context: Context, private val items: List<String>) :
    ArrayAdapter<String>(context, R.layout.dropdown_item, android.R.id.text1, items) {

    private val noFilter = object : Filter() {
        override fun performFiltering(constraint: CharSequence?) =
            FilterResults().apply { values = items; count = items.size }

        override fun publishResults(constraint: CharSequence?, results: FilterResults?) =
            notifyDataSetChanged()
    }

    override fun getFilter(): Filter = noFilter
}

/**
 * Otvara Material date picker. [initialStored] i rezultat su u formatu "yyyy-MM-dd".
 */
fun AppCompatActivity.pickDate(initialStored: String, onPicked: (String) -> Unit) {
    val utc = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    val initialMillis = try {
        utc.parse(initialStored)!!.time
    } catch (e: Exception) {
        MaterialDatePicker.todayInUtcMilliseconds()
    }

    val picker = MaterialDatePicker.Builder.datePicker()
        .setTitleText(getString(R.string.pick_date))
        .setSelection(initialMillis)
        .build()

    picker.addOnPositiveButtonClickListener { millis ->
        onPicked(utc.format(millis))
    }
    picker.show(supportFragmentManager, "date_picker")
}

/** Jedan red liste: naslov i (opcionalno) podnaslov. */
data class CardItem(val title: String, val subtitle: String = "")

/** Adapter koji svaki red prikazuje kao karticu s ikonicom (layout list_item_card). */
class CardListAdapter(
    context: Context,
    private val items: List<CardItem>,
    @DrawableRes private val iconRes: Int
) : ArrayAdapter<CardItem>(context, R.layout.list_item_card, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView
            ?: LayoutInflater.from(context).inflate(R.layout.list_item_card, parent, false)

        val item = items[position]
        view.findViewById<ImageView>(R.id.itemIcon).setImageResource(iconRes)
        view.findViewById<TextView>(android.R.id.text1).text = item.title

        val subtitle = view.findViewById<TextView>(android.R.id.text2)
        subtitle.text = item.subtitle
        subtitle.visibility = if (item.subtitle.isBlank()) View.GONE else View.VISIBLE

        return view
    }
}

/** Formatira broj za prikaz: 1234.5 -> "1.234,50". */
fun Double.money(): String = String.format(Locale.GERMANY, "%,.2f", this)
