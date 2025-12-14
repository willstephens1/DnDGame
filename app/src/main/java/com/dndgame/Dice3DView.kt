package com.dndgame

import android.content.Context
import android.opengl.GLSurfaceView
import android.util.AttributeSet

class Dice3DView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {
    
    private val renderer: Dice3DRenderer
    
    init {
        // Set OpenGL ES 2.0 context
        setEGLContextClientVersion(2)
        
        // Set transparent background
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        holder.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
        setZOrderOnTop(true)
        
        // Create and set renderer
        renderer = Dice3DRenderer(context)
        setRenderer(renderer)
        
        // Render continuously for animation
        renderMode = RENDERMODE_CONTINUOUSLY
    }
    
    fun startRoll(finalValue: Int, onComplete: (Int) -> Unit) {
        queueEvent {
            renderer.startRoll(finalValue, onComplete)
        }
    }
    
    fun stopRendering() {
        renderMode = RENDERMODE_WHEN_DIRTY
    }
    
    fun startRendering() {
        renderMode = RENDERMODE_CONTINUOUSLY
    }
    
    fun adjustRotation(deltaX: Float, deltaY: Float, deltaZ: Float) {
        queueEvent {
            renderer.adjustRotation(deltaX, deltaY, deltaZ)
        }
    }
    
    fun getCurrentRotation(): Triple<Float, Float, Float> {
        return renderer.getCurrentRotation()
    }
    
    fun testShowNumber(number: Int) {
        queueEvent {
            renderer.testShowNumber(number)
        }
    }
}
