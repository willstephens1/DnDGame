package com.dndgame

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class CharacterCreationActivity : AppCompatActivity() {
    
    private lateinit var etCharacterName: EditText
    private lateinit var spinnerClass: Spinner
    private lateinit var tvClassDescription: TextView
    private lateinit var btnCreateCharacter: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_character_creation)
        
        etCharacterName = findViewById(R.id.etCharacterName)
        spinnerClass = findViewById(R.id.spinnerClass)
        tvClassDescription = findViewById(R.id.tvClassDescription)
        btnCreateCharacter = findViewById(R.id.btnCreateCharacter)
        
        // Setup class spinner
        val classes = CharacterClass.values().map { it.displayName }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, classes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerClass.adapter = adapter
        
        // Update description when class changes
        spinnerClass.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                updateClassDescription(CharacterClass.values()[position])
            }
            
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        
        // Show initial description
        updateClassDescription(CharacterClass.WARRIOR)
        
        btnCreateCharacter.setOnClickListener {
            val name = etCharacterName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Please enter a character name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            val selectedClass = CharacterClass.values()[spinnerClass.selectedItemPosition]
            GameState.character = Character(name, selectedClass)
            GameState.saveCharacter(this)
            
            Toast.makeText(this, "Character created successfully!", Toast.LENGTH_SHORT).show()
            
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
    
    private fun updateClassDescription(characterClass: CharacterClass) {
        tvClassDescription.text = """
            ${characterClass.displayName}
            
            Base HP: ${characterClass.baseHP}
            Base Damage: ${characterClass.baseDamage}
            Hit Bonus: +${characterClass.hitBonus}
            
            ${getClassFlavor(characterClass)}
        """.trimIndent()
    }
    
    private fun getClassFlavor(characterClass: CharacterClass): String {
        return when (characterClass) {
            CharacterClass.WARRIOR -> "A mighty fighter with high HP and strong attacks. Best for beginners."
            CharacterClass.ROGUE -> "A nimble combatant with high accuracy. Quick but fragile."
            CharacterClass.MAGE -> "A master of arcane arts. Low HP but can acquire powerful weapons."
            CharacterClass.CLERIC -> "A balanced healer and fighter. Good all-around stats."
        }
    }
}
