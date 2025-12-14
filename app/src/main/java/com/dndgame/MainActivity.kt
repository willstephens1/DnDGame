package com.dndgame

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        val btnFight = findViewById<android.widget.ImageButton>(R.id.btnFight)
        val btnShop = findViewById<android.widget.ImageButton>(R.id.btnShop)
        val btnExit = findViewById<android.widget.ImageButton>(R.id.btnExit)
        val tvCharacterInfo = findViewById<TextView>(R.id.tvCharacterInfo)
        
        // Check if character exists
        if (GameState.hasCharacter(this)) {
            GameState.loadCharacter(this)
            updateCharacterInfo(tvCharacterInfo)
            btnFight.isEnabled = true
            btnShop.isEnabled = true
        } else {
            btnFight.isEnabled = false
            btnShop.isEnabled = false
            tvCharacterInfo.text = "No character created\n\nCreate a character to begin your adventure!"
        }
        
        btnFight.setOnClickListener {
            GameState.character?.let { character ->
                if (character.currentHP <= 0) {
                    AlertDialog.Builder(this)
                        .setTitle("Cannot Battle")
                        .setMessage("You need to rest! Your HP will be restored.")
                        .setPositiveButton("Rest") { _, _ ->
                            character.heal(character.maxHP)
                            GameState.saveCharacter(this)
                            updateCharacterInfo(tvCharacterInfo)
                        }
                        .show()
                } else {
                    GameState.currentEnemy = Enemy.getRandomEnemy(character.level)
                    startActivity(Intent(this, BattleActivity::class.java))
                }
            } ?: run {
                // No character - start character creation
                startActivity(Intent(this, CharacterCreationActivity::class.java))
                finish()
            }
        }
        
        btnShop.setOnClickListener {
            if (GameState.hasCharacter(this)) {
                startActivity(Intent(this, ShopActivity::class.java))
            } else {
                // No character - start character creation
                startActivity(Intent(this, CharacterCreationActivity::class.java))
                finish()
            }
        }
        
        btnExit.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Exit Game")
                .setMessage("Are you sure you want to exit?")
                .setPositiveButton("Yes") { _, _ ->
                    finishAffinity()  // Close all activities and exit app
                }
                .setNegativeButton("No", null)
                .show()
        }
    }
    
    override fun onResume() {
        super.onResume()
        if (GameState.hasCharacter(this)) {
            GameState.loadCharacter(this)
            val tvCharacterInfo = findViewById<TextView>(R.id.tvCharacterInfo)
            updateCharacterInfo(tvCharacterInfo)
            
            findViewById<android.widget.ImageButton>(R.id.btnFight).isEnabled = true
            findViewById<android.widget.ImageButton>(R.id.btnShop).isEnabled = true
        }
    }
    
    private fun updateCharacterInfo(textView: TextView) {
        GameState.character?.let { char ->
            val xpNeeded = char.level * 100
            textView.text = """
                ${char.name} - Level ${char.level} ${char.characterClass.displayName}
                HP: ${char.currentHP}/${char.maxHP}
                XP: ${char.xp}/$xpNeeded
                Gold: ${char.gold}
                Weapon: ${char.weapon.displayName}
                AC: ${char.armorClass}
            """.trimIndent()
        }
    }
}
