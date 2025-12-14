# 🎲 D&D Adventure Game - Android RPG

A complete Dungeons & Dragons themed Android game written in Kotlin featuring animated battles, character progression, and strategic combat!

## 🎮 Features

### Character Creation
- **4 Character Classes**: Warrior, Rogue, Mage, and Cleric
- Each class has unique stats:
  - **Warrior**: High HP (12), Strong damage (1d8), +2 hit bonus
  - **Rogue**: Low HP (8), Quick attacks (1d6), +3 hit bonus  
  - **Mage**: Very low HP (6), Light damage (1d4), +1 hit bonus
  - **Cleric**: Balanced stats (10 HP, 1d6 damage, +1 hit bonus)
- Custom character naming
- Persistent save system

### Combat System
- **4 Enemy Types** with scaling difficulty:
  - Goblins (easiest)
  - Orcs (medium)
  - Trolls (hard)
  - Dragons (very hard)
- Enemy levels scale with player level
- D&D-style combat mechanics:
  - Roll d20 to hit (must beat enemy Armor Class)
  - Roll damage dice on successful hits
  - Turn-based combat
  - Critical hits on natural 20

### Animated 3D Dice Rolling
- Custom 3D dice view with rotation animation
- Shows actual roll results
- Smooth 30fps animation
- Realistic perspective effects

### Sprite Sheet Animation
- Custom animated sprites for all characters and enemies
- **4 Animation States**:
  - Idle (breathing animation)
  - Attack (forward lunge)
  - Hurt (damage flash and shake)
  - Death (fall over)
- Smooth frame-by-frame animation
- Different sprite designs for each enemy type

### Progression System
- **XP and Leveling**: Gain XP from battles, level up at 100 XP per level
- **Gold Economy**: Earn gold from defeating enemies
- **Weapon Shop** with 5 upgradable weapons:
  - Basic Sword (1d6, +0) - Free
  - Iron Sword (1d8, +1) - 100 gold
  - Steel Sword (1d10, +2) - 250 gold
  - Magic Sword (2d6, +3) - 500 gold
  - Legendary Blade (2d8, +4) - 1000 gold
- Stats increase on level up
- Full HP restoration after rest

## 📁 Project Structure

```
DnDGame/
├── app/
│   ├── src/main/
│   │   ├── java/com/dndgame/
│   │   │   ├── Models.kt              # Game data models
│   │   │   ├── GameState.kt           # Save/load system
│   │   │   ├── MainActivity.kt        # Main menu
│   │   │   ├── CharacterCreationActivity.kt
│   │   │   ├── ShopActivity.kt        # Weapon shop
│   │   │   ├── BattleActivity.kt      # Combat screen
│   │   │   ├── DiceView.kt            # 3D dice animation
│   │   │   └── AnimatedSpriteView.kt  # Sprite animations
│   │   ├── res/layout/
│   │   │   ├── activity_main.xml
│   │   │   ├── activity_character_creation.xml
│   │   │   ├── activity_shop.xml
│   │   │   └── activity_battle.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle
├── build.gradle
├── settings.gradle
└── gradle.properties
```

## 🚀 Setup Instructions

### Prerequisites
- Android Studio (Hedgehog 2023.1.1 or newer)
- Android SDK 24 or higher
- Kotlin 1.9.20 or higher

### Installation Steps

1. **Open in Android Studio**:
   ```
   File -> Open -> Select the DnDGame folder
   ```

2. **Sync Gradle**:
   - Android Studio will automatically prompt to sync
   - Or click: File -> Sync Project with Gradle Files

3. **Run the App**:
   - Connect an Android device or start an emulator
   - Click the green "Run" button or press Shift+F10
   - Select your device and click OK

## 🎯 How to Play

### Getting Started
1. **Create a Character**:
   - Launch the app and tap "Create New Character"
   - Enter a name for your hero
   - Select a class (each has unique strengths)
   - Confirm creation

2. **Main Menu Options**:
   - **Continue Adventure**: View your character stats
   - **Visit Shop**: Buy better weapons with gold
   - **Find Enemy**: Start a random battle

### Combat
1. **Battle Screen**:
   - Your character appears on the left
   - Enemy appears on the right
   - Stats displayed above each character

2. **Your Turn**:
   - Tap "ATTACK" to roll to hit
   - Watch the 3D dice animation
   - If hit succeeds, damage is rolled automatically
   - Attack animation plays

3. **Enemy Turn**:
   - Enemy attacks automatically
   - Another dice roll determines hit/miss
   - Defend and plan your next move

4. **Victory**:
   - Defeat enemies to gain XP and gold
   - Level up increases your max HP
   - Use gold to buy better weapons

5. **Defeat**:
   - Lose 25% of your gold
   - Return to main menu
   - Rest to restore HP

### Tips & Strategy
- **Warriors** are great for beginners (high HP)
- **Rogues** hit more often but are fragile
- **Save gold** for the Legendary Blade
- **Level up** before fighting dragons
- **Run away** if you're low on HP
- Higher level enemies give more rewards but are tougher

## 🎨 Technical Highlights

### Custom Views
- **DiceView**: Custom Canvas drawing with 3D perspective transforms
- **AnimatedSpriteView**: Frame-based animation system with state machine

### Combat Mechanics
```kotlin
// D&D-style hit calculation
fun attemptHit(attackBonus: Int, targetAC: Int): Pair<Boolean, Int> {
    val roll = rollD20()
    val totalRoll = roll + attackBonus
    val hit = totalRoll >= targetAC || roll == 20  // Natural 20 always hits
    return Pair(hit, roll)
}

// Damage rolling from dice notation
fun rollDamage(diceNotation: String): Int {
    // Parses "2d6" and rolls 2 six-sided dice
}
```

### Animation System
- Idle animations use sine wave for breathing effect
- Attack animations use interpolation for smooth movement
- Hurt animations combine color flashing with shake effects
- Death animations rotate sprites for falling effect

### Save System
- Uses SharedPreferences for persistent storage
- Saves character data, progress, and inventory
- Auto-saves after every battle and purchase

## 🔧 Customization

### Adding New Enemies
In `Models.kt`, add a new enemy creation function:
```kotlin
fun createNewEnemy(level: Int): Enemy {
    val hpMultiplier = 1 + (level - 1) * 0.5
    return Enemy(
        name = "New Enemy",
        level = level,
        currentHP = (baseHP * hpMultiplier).toInt(),
        maxHP = (baseHP * hpMultiplier).toInt(),
        armorClass = baseAC + level - 1,
        damage = "1d8",
        hitBonus = level,
        xpReward = 75 * level,
        goldReward = 30 * level,
        spriteIndex = 4  // Add new sprite design
    )
}
```

### Adding New Weapons
In `Models.kt`, add to the Weapon enum:
```kotlin
NEW_WEAPON("Epic Weapon", "3d6", 5, 2000)
```

### Customizing Sprites
Edit the draw functions in `AnimatedSpriteView.kt` to create new character designs.

## 📊 Game Balance

| Enemy | Base HP | AC | Damage | XP | Gold |
|-------|---------|----|---------|----|------|
| Goblin | 7 | 13 | 1d6 | 25 | 10 |
| Orc | 15 | 14 | 1d8 | 50 | 20 |
| Troll | 30 | 15 | 2d6 | 100 | 40 |
| Dragon | 60 | 18 | 3d8 | 300 | 100 |

*All values scale with enemy level*

## 🐛 Known Issues / Future Enhancements

### Potential Improvements
- Add sound effects and music
- Include healing potions
- Add more character classes (Paladin, Ranger, etc.)
- Implement equipment system (armor, accessories)
- Add boss battles
- Create dungeon exploration mode
- Multiplayer battles
- Achievement system

## 📝 License

This is a demonstration project created for educational purposes. Feel free to modify and expand upon it!

## 🤝 Contributing

This is an example project, but feel free to fork it and add your own features!

---

**Enjoy your adventure in the world of D&D! ⚔️🐉**
