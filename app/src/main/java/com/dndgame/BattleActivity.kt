package com.dndgame

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class BattleActivity : AppCompatActivity() {
    
    private lateinit var playerSprite: AnimatedSpriteView
    private lateinit var enemySprite: AnimatedSpriteView
    private lateinit var diceView: Dice3DView
    private lateinit var tvDiceResult: TextView
    // private lateinit var tvBattleLog: TextView  // Removed from UI
    private lateinit var tvPlayerStats: TextView
    private lateinit var tvEnemyStats: TextView
    private lateinit var btnAttack: Button
    private lateinit var btnRun: Button
    
    private val handler = Handler(Looper.getMainLooper())
    private var battleInProgress = false
    private val battleLog = StringBuilder()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battle)
        
        playerSprite = findViewById(R.id.playerSprite)
        enemySprite = findViewById(R.id.enemySprite)
        diceView = findViewById(R.id.diceView)
        tvDiceResult = findViewById(R.id.tvDiceResult)
        // tvBattleLog = findViewById(R.id.tvBattleLog)  // Removed from UI
        tvPlayerStats = findViewById(R.id.tvPlayerStats)
        tvEnemyStats = findViewById(R.id.tvEnemyStats)
        btnAttack = findViewById(R.id.btnAttack)
        btnRun = findViewById(R.id.btnRun)
        
        // Setup sprites
        playerSprite.setCharacter(true, 0)
        
        val enemy = GameState.currentEnemy
        if (enemy != null) {
            enemySprite.setCharacter(false, enemy.spriteIndex)
        }
        
        updateStats()
        addLog("Battle begins!")
        addLog("You encounter a ${enemy?.name} (Level ${enemy?.level})!")
        
        btnAttack.setOnClickListener {
            if (!battleInProgress) {
                performPlayerAttack()
            }
        }
        
        btnRun.setOnClickListener {
            if (!battleInProgress) {
                AlertDialog.Builder(this)
                    .setTitle("Flee Battle")
                    .setMessage("Are you sure you want to run away?")
                    .setPositiveButton("Yes") { _, _ ->
                        addLog("You fled from battle!")
                        finish()
                    }
                    .setNegativeButton("No", null)
                    .show()
            }
        }
        
        // Setup calibration controls
        setupCalibrationControls()
    }
    
    override fun onResume() {
        super.onResume()
        diceView.onResume()
    }
    
    override fun onPause() {
        super.onPause()
        diceView.onPause()
    }
    
    private fun setupCalibrationControls() {
        val btnRotXMinus: Button = findViewById(R.id.btnRotXMinus)
        val btnRotXPlus: Button = findViewById(R.id.btnRotXPlus)
        val btnRotYMinus: Button = findViewById(R.id.btnRotYMinus)
        val btnRotYPlus: Button = findViewById(R.id.btnRotYPlus)
        val btnLogRotation: Button = findViewById(R.id.btnLogRotation)
        val tvRotation: TextView = findViewById(R.id.tvRotation)
        val etNumberSeen: android.widget.EditText = findViewById(R.id.etNumberSeen)
        
        btnRotXMinus.setOnClickListener {
            diceView.adjustRotation(-10f, 0f, 0f)
            updateRotationDisplay(tvRotation)
        }
        
        btnRotXPlus.setOnClickListener {
            diceView.adjustRotation(10f, 0f, 0f)
            updateRotationDisplay(tvRotation)
        }
        
        btnRotYMinus.setOnClickListener {
            diceView.adjustRotation(0f, -10f, 0f)
            updateRotationDisplay(tvRotation)
        }
        
        btnRotYPlus.setOnClickListener {
            diceView.adjustRotation(0f, 10f, 0f)
            updateRotationDisplay(tvRotation)
        }
        
        btnLogRotation.setOnClickListener {
            val numberSeen = etNumberSeen.text.toString().toIntOrNull()
            if (numberSeen in 1..20) {
                val (x, y, z) = diceView.getCurrentRotation()
                val logMessage = "$numberSeen -> { rotationX = ${x}f; rotationY = ${y}f; rotationZ = ${z}f }"
                android.util.Log.d("DiceCalibration", logMessage)
                Toast.makeText(this, "Logged: $logMessage", Toast.LENGTH_SHORT).show()
                etNumberSeen.text.clear()
            } else {
                Toast.makeText(this, "Enter number 1-20", Toast.LENGTH_SHORT).show()
            }
        }
        
        updateRotationDisplay(tvRotation)
    }
    
    private fun updateRotationDisplay(tvRotation: TextView) {
        handler.postDelayed({
            val (x, y, z) = diceView.getCurrentRotation()
            tvRotation.text = "X: ${x.toInt()}° Y: ${y.toInt()}° Z: ${z.toInt()}°"
        }, 50)
    }
    
    private fun performPlayerAttack() {
        val character = GameState.character ?: return
        val enemy = GameState.currentEnemy ?: return
        
        battleInProgress = true
        btnAttack.isEnabled = false
        btnRun.isEnabled = false
        
        addLog("\n--- Your Turn ---")
        addLog("Rolling to hit...")
        
        // Roll to hit - let dice generate the roll
        val totalHitBonus = character.characterClass.hitBonus + character.weapon.hitBonus
        
        diceView.startRoll(0) { actualRoll ->  // Pass 0, dice generates random
            // Show dice result with bonus
            tvDiceResult.text = "Rolled: $actualRoll + $totalHitBonus = ${actualRoll + totalHitBonus}"
            tvDiceResult.visibility = android.view.View.VISIBLE
            
            addLog("Rolled: $actualRoll + $totalHitBonus = ${actualRoll + totalHitBonus}")
            
            // Calculate hit with the actual dice roll
            val totalRoll = actualRoll + totalHitBonus
            val actualHit = totalRoll >= enemy.armorClass || actualRoll == 20  // Natural 20 always hits
            
            // Wait 1.5 seconds before showing hit/miss
            handler.postDelayed({
                if (actualHit) {
                    addLog("HIT!")
                    
                    // Roll damage
                    val damageRoll = DiceRoller.rollDamage(character.weapon.damage)
                    addLog("Rolling damage: ${character.weapon.damage}")
                    addLog("Damage dealt: $damageRoll")
                    
                    android.util.Log.d("Battle", "Before damage - Enemy HP: ${enemy.currentHP}/${enemy.maxHP}")
                    
                    tvDiceResult.text = "HIT! Damage: $damageRoll"
                    
                    enemy.takeDamage(damageRoll)
                    
                    android.util.Log.d("Battle", "After damage - Enemy HP: ${enemy.currentHP}/${enemy.maxHP}")
                    
                    updateStats()
                    
                    // Play attack animation
                    playerSprite.playAttackAnimation {
                        enemySprite.playHurtAnimation {
                            handler.postDelayed({
                                tvDiceResult.visibility = android.view.View.GONE
                                if (enemy.isDead()) {
                                    enemyDefeated()
                                } else {
                                    performEnemyAttack()
                                }
                            }, 1000)
                        }
                    }
                } else {
                    addLog("MISS!")
                    tvDiceResult.text = "MISS!"
                    
                    playerSprite.playAttackAnimation {
                        handler.postDelayed({
                            tvDiceResult.visibility = android.view.View.GONE
                            performEnemyAttack()
                        }, 1000)
                    }
                }
            }, 1500)  // 1.5 seconds
        }
    }
    
    private fun performEnemyAttack() {
        val character = GameState.character ?: return
        val enemy = GameState.currentEnemy ?: return
        
        addLog("\n--- Enemy Turn ---")
        addLog("${enemy.name} attacks!")
        
        handler.postDelayed({
            // Don't pre-calculate - let the dice generate the roll
            diceView.startRoll(0) { actualRoll ->  // Pass 0, dice generates random
                // Show enemy roll result with bonus
                tvDiceResult.text = "Enemy: $actualRoll + ${enemy.hitBonus} = ${actualRoll + enemy.hitBonus}"
                tvDiceResult.visibility = android.view.View.VISIBLE
                
                addLog("Enemy rolled: $actualRoll + ${enemy.hitBonus} = ${actualRoll + enemy.hitBonus}")
                
                // Calculate hit with the actual dice roll
                val totalRoll = actualRoll + enemy.hitBonus
                val actualHit = totalRoll >= character.armorClass || actualRoll == 20  // Natural 20 always hits
                
                // Wait 1.5 seconds before showing hit/miss
                handler.postDelayed({
                    if (actualHit) {
                        addLog("HIT!")
                        
                        val damageRoll = DiceRoller.rollDamage(enemy.damage)
                        addLog("Damage taken: $damageRoll")
                        
                        tvDiceResult.text = "Enemy HIT! Damage: $damageRoll"
                        
                        android.util.Log.d("Battle", "Before player damage - Player HP: ${character.currentHP}/${character.maxHP}")
                        
                        character.takeDamage(damageRoll)
                        
                        android.util.Log.d("Battle", "After player damage - Player HP: ${character.currentHP}/${character.maxHP}")
                        
                        updateStats()
                        
                        enemySprite.playAttackAnimation {
                            playerSprite.playHurtAnimation {
                                handler.postDelayed({
                                    tvDiceResult.visibility = android.view.View.GONE
                                    if (character.currentHP <= 0) {
                                        playerDefeated()
                                    } else {
                                        battleInProgress = false
                                        btnAttack.isEnabled = true
                                        btnRun.isEnabled = true
                                    }
                                }, 1000)
                            }
                        }
                    } else {
                        addLog("MISS!")
                        tvDiceResult.text = "Enemy MISS!"
                        
                        enemySprite.playAttackAnimation {
                            handler.postDelayed({
                                tvDiceResult.visibility = android.view.View.GONE
                                battleInProgress = false
                                btnAttack.isEnabled = true
                                btnRun.isEnabled = true
                            }, 1000)
                        }
                    }
                }, 1500)  // 1.5 seconds
            }
        }, 1000)
    }
    
    private fun enemyDefeated() {
        val character = GameState.character ?: return
        val enemy = GameState.currentEnemy ?: return
        
        enemySprite.playDeathAnimation()
        
        addLog("\n${enemy.name} defeated!")
        addLog("You gained ${enemy.xpReward} XP!")
        addLog("You gained ${enemy.goldReward} gold!")
        
        character.gainXP(enemy.xpReward)
        character.gold += enemy.goldReward
        
        GameState.saveCharacter(this)
        
        handler.postDelayed({
            AlertDialog.Builder(this)
                .setTitle("Victory!")
                .setMessage("""
                    You defeated the ${enemy.name}!
                    
                    Rewards:
                    +${enemy.xpReward} XP
                    +${enemy.goldReward} Gold
                    
                    ${if (character.xp < character.level * 100) 
                        "XP: ${character.xp}/${character.level * 100}" 
                    else 
                        "LEVEL UP! You are now level ${character.level}!"}
                """.trimIndent())
                .setPositiveButton("Continue") { _, _ ->
                    finish()
                }
                .setCancelable(false)
                .show()
        }, 2000)
    }
    
    private fun playerDefeated() {
        val character = GameState.character ?: return
        
        playerSprite.playDeathAnimation()
        
        addLog("\nYou have been defeated!")
        
        // Lose some gold
        val goldLost = character.gold / 4
        character.gold -= goldLost
        character.currentHP = 0
        
        GameState.saveCharacter(this)
        
        handler.postDelayed({
            AlertDialog.Builder(this)
                .setTitle("Defeat")
                .setMessage("""
                    You were defeated in battle!
                    
                    You lost $goldLost gold.
                    Rest to restore your HP.
                """.trimIndent())
                .setPositiveButton("Return") { _, _ ->
                    finish()
                }
                .setCancelable(false)
                .show()
        }, 2000)
    }
    
    private fun updateStats() {
        val character = GameState.character ?: return
        val enemy = GameState.currentEnemy ?: return
        
        tvPlayerStats.text = """
            ${character.name}
            HP: ${character.currentHP}/${character.maxHP}
            AC: ${character.armorClass}
        """.trimIndent()
        
        tvEnemyStats.text = """
            ${enemy.name} (Lv ${enemy.level})
            HP: ${enemy.currentHP}/${enemy.maxHP}
            AC: ${enemy.armorClass}
        """.trimIndent()
    }
    
    private fun addLog(message: String) {
        // Battle log UI removed - keeping for future use
        battleLog.append(message).append("\n")
        // tvBattleLog.text = battleLog.toString()
        
        // Auto-scroll to bottom
        // handler.post {
        //     val scrollView = findViewById<android.widget.ScrollView>(R.id.scrollViewLog)
        //     scrollView.fullScroll(android.view.View.FOCUS_DOWN)
        // }
    }
}
