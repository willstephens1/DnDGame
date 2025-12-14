package com.dndgame

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin

class AnimatedSpriteView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var currentFrame = 0
    private var animationState = AnimationState.IDLE
    private var frameTimer = 0
    private val framesPerAnimation = 8
    private var isPlayer = false
    private var spriteType = 0 // 0=warrior, 1=goblin, 2=orc, 3=troll, 4=dragon
    
    enum class AnimationState {
        IDLE, ATTACK, HURT, DEAD
    }
    
    private var idleAnimation: Runnable? = null
    
    init {
        paint.style = Paint.Style.FILL
    }
    
    fun setCharacter(isPlayerCharacter: Boolean, type: Int) {
        isPlayer = isPlayerCharacter
        spriteType = type
        startIdleAnimation()
    }
    
    fun playAttackAnimation(onComplete: () -> Unit) {
        animationState = AnimationState.ATTACK
        currentFrame = 0
        
        val runnable = object : Runnable {
            override fun run() {
                if (currentFrame < framesPerAnimation) {
                    currentFrame++
                    invalidate()
                    postDelayed(this, 60)
                } else {
                    animationState = AnimationState.IDLE
                    currentFrame = 0
                    invalidate()
                    onComplete()
                    startIdleAnimation()
                }
            }
        }
        
        stopIdleAnimation()
        post(runnable)
    }
    
    fun playHurtAnimation(onComplete: () -> Unit) {
        animationState = AnimationState.HURT
        currentFrame = 0
        
        val runnable = object : Runnable {
            override fun run() {
                if (currentFrame < 4) {
                    currentFrame++
                    invalidate()
                    postDelayed(this, 100)
                } else {
                    animationState = AnimationState.IDLE
                    currentFrame = 0
                    invalidate()
                    onComplete()
                    startIdleAnimation()
                }
            }
        }
        
        stopIdleAnimation()
        post(runnable)
    }
    
    fun playDeathAnimation() {
        animationState = AnimationState.DEAD
        currentFrame = 0
        stopIdleAnimation()
        invalidate()
    }
    
    private fun startIdleAnimation() {
        stopIdleAnimation()
        idleAnimation = object : Runnable {
            override fun run() {
                if (animationState == AnimationState.IDLE) {
                    frameTimer++
                    invalidate()
                    postDelayed(this, 100)
                }
            }
        }
        post(idleAnimation!!)
    }
    
    private fun stopIdleAnimation() {
        idleAnimation?.let { removeCallbacks(it) }
        idleAnimation = null
    }
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val centerX = width / 2f
        val centerY = height / 2f
        
        when (animationState) {
            AnimationState.IDLE -> drawIdle(canvas, centerX, centerY)
            AnimationState.ATTACK -> drawAttack(canvas, centerX, centerY)
            AnimationState.HURT -> drawHurt(canvas, centerX, centerY)
            AnimationState.DEAD -> drawDead(canvas, centerX, centerY)
        }
    }
    
    private fun drawIdle(canvas: Canvas, centerX: Float, centerY: Float) {
        // Simple breathing animation
        val breathe = sin(frameTimer * 0.1) * 5
        
        if (isPlayer) {
            drawPlayerSprite(canvas, centerX, centerY + breathe.toFloat())
        } else {
            drawEnemySprite(canvas, centerX, centerY + breathe.toFloat(), spriteType)
        }
    }
    
    private fun drawAttack(canvas: Canvas, centerX: Float, centerY: Float) {
        val progress = currentFrame.toFloat() / framesPerAnimation
        val offset = if (progress < 0.5f) {
            // Move forward
            if (isPlayer) progress * 100 else -progress * 100
        } else {
            // Move back
            if (isPlayer) (1 - progress) * 100 else -(1 - progress) * 100
        }
        
        if (isPlayer) {
            drawPlayerSprite(canvas, centerX + offset, centerY)
        } else {
            drawEnemySprite(canvas, centerX + offset, centerY, spriteType)
        }
    }
    
    private fun drawHurt(canvas: Canvas, centerX: Float, centerY: Float) {
        // Flash red and shake
        val offset = if (currentFrame % 2 == 0) 5f else -5f
        
        paint.color = Color.RED
        paint.alpha = 128
        
        if (isPlayer) {
            drawPlayerSprite(canvas, centerX + offset, centerY)
        } else {
            drawEnemySprite(canvas, centerX + offset, centerY, spriteType)
        }
        
        paint.alpha = 255
    }
    
    private fun drawDead(canvas: Canvas, centerX: Float, centerY: Float) {
        // Fallen over
        paint.alpha = 150
        canvas.save()
        canvas.translate(centerX, centerY)
        canvas.rotate(90f)
        
        if (isPlayer) {
            drawPlayerSprite(canvas, 0f, 0f)
        } else {
            drawEnemySprite(canvas, 0f, 0f, spriteType)
        }
        
        canvas.restore()
        paint.alpha = 255
    }
    
    private fun drawPlayerSprite(canvas: Canvas, x: Float, y: Float) {
        // Draw a simple warrior sprite
        paint.color = Color.rgb(70, 130, 180) // Steel blue
        
        // Body
        canvas.drawRect(x - 30, y - 20, x + 30, y + 40, paint)
        
        // Head
        paint.color = Color.rgb(255, 220, 177)
        canvas.drawCircle(x, y - 40, 25f, paint)
        
        // Arms
        paint.color = Color.rgb(70, 130, 180)
        canvas.drawRect(x - 50, y - 10, x - 30, y + 20, paint)
        canvas.drawRect(x + 30, y - 10, x + 50, y + 20, paint)
        
        // Legs
        canvas.drawRect(x - 25, y + 40, x - 10, y + 80, paint)
        canvas.drawRect(x + 10, y + 40, x + 25, y + 80, paint)
        
        // Sword
        paint.color = Color.GRAY
        canvas.drawRect(x + 40, y - 30, x + 50, y + 10, paint)
        paint.color = Color.rgb(139, 69, 19)
        canvas.drawRect(x + 42, y + 5, x + 48, y + 20, paint)
    }
    
    private fun drawEnemySprite(canvas: Canvas, x: Float, y: Float, type: Int) {
        when (type) {
            0 -> drawGoblin(canvas, x, y)
            1 -> drawOrc(canvas, x, y)
            2 -> drawTroll(canvas, x, y)
            3 -> drawDragon(canvas, x, y)
            else -> drawGoblin(canvas, x, y)
        }
    }
    
    private fun drawGoblin(canvas: Canvas, x: Float, y: Float) {
        // Small green creature
        paint.color = Color.rgb(100, 150, 50)
        
        // Body
        canvas.drawRect(x - 20, y, x + 20, y + 30, paint)
        
        // Head (large)
        canvas.drawCircle(x, y - 15, 20f, paint)
        
        // Eyes
        paint.color = Color.YELLOW
        canvas.drawCircle(x - 8, y - 18, 5f, paint)
        canvas.drawCircle(x + 8, y - 18, 5f, paint)
        
        // Arms
        paint.color = Color.rgb(100, 150, 50)
        canvas.drawRect(x - 35, y + 5, x - 20, y + 20, paint)
        canvas.drawRect(x + 20, y + 5, x + 35, y + 20, paint)
        
        // Legs
        canvas.drawRect(x - 15, y + 30, x - 5, y + 50, paint)
        canvas.drawRect(x + 5, y + 30, x + 15, y + 50, paint)
    }
    
    private fun drawOrc(canvas: Canvas, x: Float, y: Float) {
        // Muscular green creature
        paint.color = Color.rgb(80, 120, 40)
        
        // Body (larger)
        canvas.drawRect(x - 35, y - 10, x + 35, y + 50, paint)
        
        // Head
        canvas.drawCircle(x, y - 35, 28f, paint)
        
        // Tusks
        paint.color = Color.WHITE
        canvas.drawRect(x - 12, y - 30, x - 8, y - 20, paint)
        canvas.drawRect(x + 8, y - 30, x + 12, y - 20, paint)
        
        // Eyes
        paint.color = Color.RED
        canvas.drawCircle(x - 10, y - 40, 6f, paint)
        canvas.drawCircle(x + 10, y - 40, 6f, paint)
        
        // Arms
        paint.color = Color.rgb(80, 120, 40)
        canvas.drawRect(x - 55, y, x - 35, y + 30, paint)
        canvas.drawRect(x + 35, y, x + 55, y + 30, paint)
        
        // Legs
        canvas.drawRect(x - 25, y + 50, x - 10, y + 85, paint)
        canvas.drawRect(x + 10, y + 50, x + 25, y + 85, paint)
    }
    
    private fun drawTroll(canvas: Canvas, x: Float, y: Float) {
        // Large gray creature
        paint.color = Color.rgb(100, 100, 100)
        
        // Body (very large)
        canvas.drawRect(x - 40, y - 15, x + 40, y + 60, paint)
        
        // Head (small compared to body)
        canvas.drawCircle(x, y - 40, 25f, paint)
        
        // Eyes
        paint.color = Color.GREEN
        canvas.drawCircle(x - 10, y - 42, 7f, paint)
        canvas.drawCircle(x + 10, y - 42, 7f, paint)
        
        // Arms (long)
        paint.color = Color.rgb(100, 100, 100)
        canvas.drawRect(x - 60, y + 10, x - 40, y + 50, paint)
        canvas.drawRect(x + 40, y + 10, x + 60, y + 50, paint)
        
        // Legs (thick)
        canvas.drawRect(x - 30, y + 60, x - 10, y + 100, paint)
        canvas.drawRect(x + 10, y + 60, x + 30, y + 100, paint)
    }
    
    private fun drawDragon(canvas: Canvas, x: Float, y: Float) {
        // Large dragon
        paint.color = Color.rgb(180, 50, 50)
        
        // Body
        canvas.drawOval(x - 50, y, x + 50, y + 70, paint)
        
        // Head
        val headPath = Path()
        headPath.moveTo(x, y - 50)
        headPath.lineTo(x - 30, y - 10)
        headPath.lineTo(x + 30, y - 10)
        headPath.close()
        canvas.drawPath(headPath, paint)
        
        // Eyes
        paint.color = Color.YELLOW
        canvas.drawCircle(x - 15, y - 25, 8f, paint)
        canvas.drawCircle(x + 15, y - 25, 8f, paint)
        
        // Wings
        paint.color = Color.rgb(150, 40, 40)
        val leftWing = Path()
        leftWing.moveTo(x - 50, y + 20)
        leftWing.lineTo(x - 90, y - 20)
        leftWing.lineTo(x - 60, y + 40)
        leftWing.close()
        canvas.drawPath(leftWing, paint)
        
        val rightWing = Path()
        rightWing.moveTo(x + 50, y + 20)
        rightWing.lineTo(x + 90, y - 20)
        rightWing.lineTo(x + 60, y + 40)
        rightWing.close()
        canvas.drawPath(rightWing, paint)
        
        // Tail
        paint.color = Color.rgb(180, 50, 50)
        val tail = Path()
        tail.moveTo(x, y + 70)
        tail.lineTo(x + 20, y + 100)
        tail.lineTo(x + 10, y + 110)
        canvas.drawPath(tail, paint)
    }
    
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopIdleAnimation()
    }
}
