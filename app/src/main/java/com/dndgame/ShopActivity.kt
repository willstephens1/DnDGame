package com.dndgame

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class ShopActivity : AppCompatActivity() {
    
    private lateinit var tvGold: TextView
    private lateinit var lvWeapons: ListView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop)
        
        tvGold = findViewById(R.id.tvGold)
        lvWeapons = findViewById(R.id.lvWeapons)
        
        updateGold()
        setupWeaponList()
    }
    
    private fun updateGold() {
        tvGold.text = "Gold: ${GameState.character?.gold ?: 0}"
    }
    
    private fun setupWeaponList() {
        val weapons = Weapon.values().filter { it != Weapon.BASIC_SWORD }
        
        val weaponStrings = weapons.map { weapon ->
            "${weapon.displayName} - ${weapon.damage} damage, +${weapon.hitBonus} to hit - ${weapon.cost} gold"
        }
        
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, weaponStrings)
        lvWeapons.adapter = adapter
        
        lvWeapons.setOnItemClickListener { _, _, position, _ ->
            val selectedWeapon = weapons[position]
            showPurchaseDialog(selectedWeapon)
        }
    }
    
    private fun showPurchaseDialog(weapon: Weapon) {
        val character = GameState.character ?: return
        
        if (character.weapon == weapon) {
            Toast.makeText(this, "You already have this weapon!", Toast.LENGTH_SHORT).show()
            return
        }
        
        AlertDialog.Builder(this)
            .setTitle("Purchase ${weapon.displayName}?")
            .setMessage("""
                Cost: ${weapon.cost} gold
                Your gold: ${character.gold}
                
                Damage: ${weapon.damage}
                Hit Bonus: +${weapon.hitBonus}
            """.trimIndent())
            .setPositiveButton("Buy") { _, _ ->
                if (character.buyWeapon(weapon)) {
                    GameState.saveCharacter(this)
                    updateGold()
                    Toast.makeText(this, "Purchased ${weapon.displayName}!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Not enough gold!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
