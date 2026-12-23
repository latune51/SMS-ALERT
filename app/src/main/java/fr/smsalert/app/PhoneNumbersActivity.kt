
package fr.smsalert.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PhoneNumbersActivity : AppCompatActivity() {

    private lateinit var fields: List<EditText>

    private val preferences by lazy {
        getSharedPreferences("SMS_ALERT", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_phone_numbers)

        fields = listOf(
            findViewById(R.id.number1),
            findViewById(R.id.number2),
            findViewById(R.id.number3),
            findViewById(R.id.number4)
        )

        loadNumbers()

        findViewById<Button>(R.id.btnSaveNumbers)
            .setOnClickListener {
                saveNumbers()
            }

        findViewById<Button>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }
    }

    private fun loadNumbers() {
        fields.forEachIndexed { index, field ->
            field.setText(
                preferences.getString("number_${index + 1}", "")
            )
        }
    }

    private fun saveNumbers() {

        val numbers = fields.map {
            it.text.toString().trim()
        }

        for (number in numbers) {
            if (number.isNotEmpty()) {
                val digits = number.count { it.isDigit() }

                if (digits < 6 || digits > 15) {
                    Toast.makeText(
                        this,
                        "Vérifie les numéros saisis",
                        Toast.LENGTH_LONG
                    ).show()
                    return
                }
            }
        }

        val editor = preferences.edit()

        numbers.forEachIndexed { index, number ->
            editor.putString("number_${index + 1}", number)
        }

        editor.apply()

        Toast.makeText(
            this,
            "Numéros enregistrés",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }
}
