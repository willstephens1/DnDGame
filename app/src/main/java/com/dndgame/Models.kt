package com.dndgame

import kotlin.random.Random

// Character classes with different stats
enum class CharacterClass(
    val displayName: String,
    val baseHP: Int,
    val baseDamage: String,
    val hitBonus: Int
) {
    WARRIOR("Warrior", 12, "1d8", 2),
    ROGUE("Rogue", 8, "1d6", 3),
    MAGE("Mage", 6, "1d4", 1),
    CLERIC("Cleric", 10, "1d6", 1)
}

// Player character
data class Character(
    var name: String,
    val characterClass: CharacterClass,
    var level: Int = 1,
    var currentHP: Int = characterClass.baseHP,
    var maxHP: Int = characterClass.baseHP,
    var xp: Int = 0,
    var gold: Int = 50,
    var weapon: Weapon = Weapon.BASIC_SWORD,
    var armorClass: Int = 10
) {
    fun takeDamage(damage: Int) {
        currentHP = maxOf(0, currentHP - damage)
    }

    fun heal(amount: Int) {
        currentHP = minOf(maxHP, currentHP + amount)
    }

    fun gainXP(amount: Int) {
        xp += amount
        checkLevelUp()
    }

    private fun checkLevelUp() {
        val xpNeeded = level * 100
        if (xp >= xpNeeded) {
            xp -= xpNeeded
            level++
            maxHP += characterClass.baseHP / 2
            currentHP = maxHP
        }
    }

    fun canAfford(cost: Int) = gold >= cost

    fun buyWeapon(newWeapon: Weapon): Boolean {
        if (canAfford(newWeapon.cost)) {
            gold -= newWeapon.cost
            weapon = newWeapon
            return true
        }
        return false
    }
}

// Weapons available for purchase
enum class Weapon(
    val displayName: String,
    val damage: String,
    val hitBonus: Int,
    val cost: Int
) {
    BASIC_SWORD("Basic Sword", "1d6", 0, 0),
    IRON_SWORD("Iron Sword", "1d8", 1, 100),
    STEEL_SWORD("Steel Sword", "1d10", 2, 250),
    MAGIC_SWORD("Magic Sword", "2d6", 3, 500),
    LEGENDARY_BLADE("Legendary Blade", "2d8", 4, 1000)
}

// Enemy creatures
data class Enemy(
    val name: String,
    val level: Int,
    var currentHP: Int,
    val maxHP: Int,
    val armorClass: Int,
    val damage: String,
    val hitBonus: Int,
    val xpReward: Int,
    val goldReward: Int,
    val spriteIndex: Int
) {
    fun takeDamage(damage: Int) {
        currentHP = maxOf(0, currentHP - damage)
    }

    fun isDead() = currentHP <= 0

    companion object {
        fun createGoblin(level: Int): Enemy {
            val hpMultiplier = 1 + (level - 1) * 0.5
            return Enemy(
                name = "Goblin",
                level = level,
                currentHP = (7 * hpMultiplier).toInt(),
                maxHP = (7 * hpMultiplier).toInt(),
                armorClass = 13 + level - 1,
                damage = "1d6",
                hitBonus = level,
                xpReward = 25 * level,
                goldReward = 10 * level,
                spriteIndex = 0
            )
        }

        fun createOrc(level: Int): Enemy {
            val hpMultiplier = 1 + (level - 1) * 0.5
            return Enemy(
                name = "Orc",
                level = level,
                currentHP = (15 * hpMultiplier).toInt(),
                maxHP = (15 * hpMultiplier).toInt(),
                armorClass = 14 + level - 1,
                damage = "1d8",
                hitBonus = level + 1,
                xpReward = 50 * level,
                goldReward = 20 * level,
                spriteIndex = 1
            )
        }

        fun createTroll(level: Int): Enemy {
            val hpMultiplier = 1 + (level - 1) * 0.5
            return Enemy(
                name = "Troll",
                level = level,
                currentHP = (30 * hpMultiplier).toInt(),
                maxHP = (30 * hpMultiplier).toInt(),
                armorClass = 15 + level - 1,
                damage = "2d6",
                hitBonus = level + 2,
                xpReward = 100 * level,
                goldReward = 40 * level,
                spriteIndex = 2
            )
        }

        fun createDragon(level: Int): Enemy {
            val hpMultiplier = 1 + (level - 1) * 0.5
            return Enemy(
                name = "Dragon",
                level = level,
                currentHP = (60 * hpMultiplier).toInt(),
                maxHP = (60 * hpMultiplier).toInt(),
                armorClass = 18 + level - 1,
                damage = "3d8",
                hitBonus = level + 3,
                xpReward = 300 * level,
                goldReward = 100 * level,
                spriteIndex = 3
            )
        }

        fun getRandomEnemy(playerLevel: Int): Enemy {
            val enemyLevel = maxOf(1, playerLevel + Random.nextInt(-1, 2))
            return when (Random.nextInt(0, 100)) {
                in 0..40 -> createGoblin(enemyLevel)
                in 41..70 -> createOrc(enemyLevel)
                in 71..90 -> createTroll(enemyLevel)
                else -> createDragon(enemyLevel)
            }
        }
    }
}

// Dice rolling utility
object DiceRoller {
    fun rollD20(): Int = Random.nextInt(1, 21)
    
    fun rollDamage(diceNotation: String): Int {
        // Parse notation like "1d6", "2d8", etc.
        val parts = diceNotation.split("d")
        if (parts.size != 2) return 1
        
        val numDice = parts[0].toIntOrNull() ?: 1
        val diceSize = parts[1].toIntOrNull() ?: 6
        
        var total = 0
        repeat(numDice) {
            total += Random.nextInt(1, diceSize + 1)
        }
        return total
    }

    fun attemptHit(attackBonus: Int, targetAC: Int): Pair<Boolean, Int> {
        val roll = rollD20()
        val totalRoll = roll + attackBonus
        val hit = totalRoll >= targetAC || roll == 20
        return Pair(hit, roll)
    }
}
