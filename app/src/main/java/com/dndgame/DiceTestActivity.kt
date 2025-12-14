package com.dndgame

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class DiceTestActivity : AppCompatActivity() {
    
    private lateinit var diceView: Dice3DView
    private lateinit var tvCurrentNumber: TextView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dice_test)
        
        diceView = findViewById(R.id.diceView)
        tvCurrentNumber = findViewById(R.id.tvCurrentNumber)
        
        // Setup all 20 number buttons
        for (i in 1..20) {
            val buttonId = resources.getIdentifier("btn$i", "id", packageName)
            findViewById<Button>(buttonId).setOnClickListener {
                showNumber(i)
            }
        }
        
        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish()
        }
    }
    
    private fun showNumber(number: Int) {
        tvCurrentNumber.text = "Number: $number"
        diceView.testShowNumber(number)
    }
    
    override fun onResume() {
        super.onResume()
        diceView.onResume()
    }
    
    override fun onPause() {
        super.onPause()
        diceView.onPause()
    }
}
