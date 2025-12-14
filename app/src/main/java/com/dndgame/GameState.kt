package com.dndgame

import android.content.Context
import android.content.SharedPreferences

object GameState {
    var character: Character? = null
    var currentEnemy: Enemy? = null
    
    private const val PREFS_NAME = "DnDGamePrefs"
    private const val KEY_CHARACTER_NAME = "character_name"
    private const val KEY_CHARACTER_CLASS = "character_class"
    private const val KEY_LEVEL = "level"
    private const val KEY_CURRENT_HP = "current_hp"
    private const val KEY_MAX_HP = "max_hp"
    private const val KEY_XP = "xp"
    private const val KEY_GOLD = "gold"
    private const val KEY_WEAPON = "weapon"
    
    fun saveCharacter(context: Context) {
        character?.let { char ->
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().apply {
                putString(KEY_CHARACTER_NAME, char.name)
                putString(KEY_CHARACTER_CLASS, char.characterClass.name)
                putInt(KEY_LEVEL, char.level)
                putInt(KEY_CURRENT_HP, char.currentHP)
                putInt(KEY_MAX_HP, char.maxHP)
                putInt(KEY_XP, char.xp)
                putInt(KEY_GOLD, char.gold)
                putString(KEY_WEAPON, char.weapon.name)
                apply()
            }
        }
    }
    
    fun loadCharacter(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_CHARACTER_NAME, null) ?: return false
        val className = prefs.getString(KEY_CHARACTER_CLASS, null) ?: return false
        
        val charClass = CharacterClass.valueOf(className)
        character = Character(
            name = name,
            characterClass = charClass,
            level = prefs.getInt(KEY_LEVEL, 1),
            currentHP = prefs.getInt(KEY_CURRENT_HP, charClass.baseHP),
            maxHP = prefs.getInt(KEY_MAX_HP, charClass.baseHP),
            xp = prefs.getInt(KEY_XP, 0),
            gold = prefs.getInt(KEY_GOLD, 50)
        )
        
        val weaponName = prefs.getString(KEY_WEAPON, Weapon.BASIC_SWORD.name)
        character?.weapon = Weapon.valueOf(weaponName ?: Weapon.BASIC_SWORD.name)
        
        return true
    }
    
    fun hasCharacter(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.contains(KEY_CHARACTER_NAME)
    }
    
    fun deleteCharacter(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        character = null
    }
}
