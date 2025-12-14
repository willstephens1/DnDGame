package com.dndgame

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.*

class DiceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    private var rotationX = 0f
    private var rotationY = 0f
    private var rotationZ = 0f
    private var scale = 1f
    private var diceValue = 20
    private var isRolling = false
    private var bounceHeight = 0f
    
    // D20 vertices (icosahedron approximation)
    private val vertices = floatArrayOf(
        0f, 1f, 0f,      // Top
        0f, -1f, 0f,     // Bottom
        0.894f, 0.447f, 0f,
        0.276f, 0.447f, 0.851f,
        -0.724f, 0.447f, 0.526f,
        -0.724f, 0.447f, -0.526f,
        0.276f, 0.447f, -0.851f,
        0.724f, -0.447f, 0.526f,
        -0.276f, -0.447f, 0.851f,
        -0.894f, -0.447f, 0f,
        -0.276f, -0.447f, -0.851f,
        0.724f, -0.447f, -0.526f
    )
    
    init {
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        
        textPaint.color = Color.BLACK
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = Typeface.DEFAULT_BOLD
        
        shadowPaint.style = Paint.Style.FILL
        shadowPaint.color = Color.argb(80, 0, 0, 0)
    }
    
    fun startRoll(finalValue: Int, onComplete: () -> Unit) {
        diceValue = finalValue
        isRolling = true
        
        // Animate the roll with physics
        var frame = 0
        val maxFrames = 40
        val rotationSpeed = 35f
        
        val runnable = object : Runnable {
            override fun run() {
                if (frame < maxFrames) {
                    val progress = frame.toFloat() / maxFrames
                    
                    // Decelerate rotation
                    val speedMultiplier = (1f - progress).pow(0.5f)
                    rotationX += rotationSpeed * speedMultiplier * 1.3f
                    rotationY += rotationSpeed * speedMultiplier * 1.7f
                    rotationZ += rotationSpeed * speedMultiplier * 0.9f
                    
                    // Bounce effect
                    val bounceProgress = progress * PI.toFloat()
                    bounceHeight = abs(sin(bounceProgress * 3) * (1 - progress) * 100f)
                    
                    // Scale effect
                    scale = 1f + sin(progress * PI.toFloat()) * 0.2f
                    
                    invalidate()
                    frame++
                    postDelayed(this, 33) // ~30 fps
                } else {
                    // Settle the dice to show the final value
                    isRolling = false
                    setDiceRotationForValue(finalValue)
                    bounceHeight = 0f
                    scale = 1f
                    invalidate()
                    
                    // Small delay before callback
                    postDelayed({
                        onComplete()
                    }, 200)
                }
            }
        }
        
        post(runnable)
    }
    
    private fun setDiceRotationForValue(value: Int) {
        // Set rotation to show specific face for the value
        when (value) {
            20 -> { rotationX = 0f; rotationY = 0f; rotationZ = 0f }
            1 -> { rotationX = 180f; rotationY = 0f; rotationZ = 0f }
            in 2..10 -> {
                rotationX = (value - 2) * 36f
                rotationY = 45f
                rotationZ = 20f
            }
            in 11..19 -> {
                rotationX = (value - 11) * 40f
                rotationY = -45f
                rotationZ = -20f
            }
            else -> { rotationX = 0f; rotationY = 0f; rotationZ = 0f }
        }
    }
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val centerX = width / 2f
        val centerY = height / 2f - bounceHeight
        val size = min(width, height) * 0.25f * scale
        
        // Draw shadow (gets smaller as dice bounces higher)
        val shadowAlpha = (80 * (1f - bounceHeight / 100f)).toInt().coerceIn(20, 80)
        shadowPaint.alpha = shadowAlpha
        val shadowSize = size * 1.2f * (1f - bounceHeight / 200f)
        canvas.drawOval(
            centerX - shadowSize,
            height * 0.7f - shadowSize * 0.3f,
            centerX + shadowSize,
            height * 0.7f + shadowSize * 0.3f,
            shadowPaint
        )
        
        // Draw 3D dice
        canvas.save()
        canvas.translate(centerX, centerY)
        
        // Convert rotation angles to radians
        val rx = Math.toRadians(rotationX.toDouble())
        val ry = Math.toRadians(rotationY.toDouble())
        val rz = Math.toRadians(rotationZ.toDouble())
        
        // Create faces for the icosahedron (simplified D20)
        val faces = listOf(
            // Top pyramid faces
            intArrayOf(0, 2, 3), intArrayOf(0, 3, 4), intArrayOf(0, 4, 5),
            intArrayOf(0, 5, 6), intArrayOf(0, 6, 2),
            // Upper belt
            intArrayOf(2, 7, 3), intArrayOf(3, 8, 4), intArrayOf(4, 9, 5),
            intArrayOf(5, 10, 6), intArrayOf(6, 11, 2),
            // Lower belt
            intArrayOf(7, 8, 3), intArrayOf(8, 9, 4), intArrayOf(9, 10, 5),
            intArrayOf(10, 11, 6), intArrayOf(11, 7, 2),
            // Bottom pyramid faces
            intArrayOf(1, 7, 8), intArrayOf(1, 8, 9), intArrayOf(1, 9, 10),
            intArrayOf(1, 10, 11), intArrayOf(1, 11, 7)
        )
        
        // Store transformed faces with their Z-depth for sorting
        val transformedFaces = mutableListOf<Pair<IntArray, Float>>()
        
        for (face in faces) {
            // Get the three vertices
            val v1 = getRotatedVertex(face[0], rx, ry, rz, size)
            val v2 = getRotatedVertex(face[1], rx, ry, rz, size)
            val v3 = getRotatedVertex(face[2], rx, ry, rz, size)
            
            // Calculate average Z for depth sorting
            val avgZ = (v1[2] + v2[2] + v3[2]) / 3f
            transformedFaces.add(Pair(face, avgZ))
        }
        
        // Sort faces by Z-depth (painter's algorithm)
        transformedFaces.sortBy { it.second }
        
        // Draw faces from back to front
        for ((faceIndices, _) in transformedFaces) {
            val v1 = getRotatedVertex(faceIndices[0], rx, ry, rz, size)
            val v2 = getRotatedVertex(faceIndices[1], rx, ry, rz, size)
            val v3 = getRotatedVertex(faceIndices[2], rx, ry, rz, size)
            
            // Calculate face normal for lighting
            val lighting = calculateLighting(v1, v2, v3)
            
            // Draw the face
            val path = Path()
            path.moveTo(v1[0], v1[1])
            path.lineTo(v2[0], v2[1])
            path.lineTo(v3[0], v3[1])
            path.close()
            
            // Apply lighting to create 3D effect
            val brightness = (200 + lighting * 55).toInt().coerceIn(150, 255)
            paint.color = Color.rgb(brightness, brightness, brightness)
            canvas.drawPath(path, paint)
            
            // Draw edges
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = Color.rgb(100, 100, 100)
            canvas.drawPath(path, paint)
            paint.style = Paint.Style.FILL
        }
        
        // Draw the dice value if not rolling
        if (!isRolling) {
            textPaint.textSize = size * 0.8f
            textPaint.color = Color.rgb(180, 0, 0)
            textPaint.setShadowLayer(4f, 2f, 2f, Color.BLACK)
            
            val text = diceValue.toString()
            val textBounds = Rect()
            textPaint.getTextBounds(text, 0, text.length, textBounds)
            
            canvas.drawText(
                text,
                0f,
                textBounds.height() / 2f,
                textPaint
            )
        }
        
        canvas.restore()
    }
    
    private fun getRotatedVertex(index: Int, rx: Double, ry: Double, rz: Double, size: Float): FloatArray {
        var x = vertices[index * 3] * size
        var y = vertices[index * 3 + 1] * size
        var z = vertices[index * 3 + 2] * size
        
        // Rotate around X axis
        var newY = y * cos(rx) - z * sin(rx)
        var newZ = y * sin(rx) + z * cos(rx)
        y = newY.toFloat()
        z = newZ.toFloat()
        
        // Rotate around Y axis
        var newX = x * cos(ry) + z * sin(ry)
        newZ = -x * sin(ry) + z * cos(ry)
        x = newX.toFloat()
        z = newZ.toFloat()
        
        // Rotate around Z axis
        newX = x * cos(rz) - y * sin(rz)
        newY = x * sin(rz) + y * cos(rz)
        x = newX.toFloat()
        y = newY.toFloat()
        
        // Apply perspective
        val perspective = 500f / (500f + z)
        x *= perspective
        y *= perspective
        
        return floatArrayOf(x, y, z)
    }
    
    private fun calculateLighting(v1: FloatArray, v2: FloatArray, v3: FloatArray): Float {
        // Calculate surface normal
        val dx1 = v2[0] - v1[0]
        val dy1 = v2[1] - v1[1]
        val dz1 = v2[2] - v1[2]
        
        val dx2 = v3[0] - v1[0]
        val dy2 = v3[1] - v1[1]
        val dz2 = v3[2] - v1[2]
        
        // Cross product
        val nx = dy1 * dz2 - dz1 * dy2
        val ny = dz1 * dx2 - dx1 * dz2
        val nz = dx1 * dy2 - dy1 * dx2
        
        // Normalize
        val length = sqrt(nx * nx + ny * ny + nz * nz)
        if (length == 0f) return 0f
        
        val normalizedZ = nz / length
        
        // Light direction (from top-front)
        return (normalizedZ * 0.5f + 0.5f)
    }
    
    fun setValue(value: Int) {
        diceValue = value
        setDiceRotationForValue(value)
        invalidate()
    }
}
