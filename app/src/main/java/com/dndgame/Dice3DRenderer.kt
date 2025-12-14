package com.dndgame

import android.content.Context
import android.graphics.*
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

class Dice3DRenderer(private val context: Context) : GLSurfaceView.Renderer {
    
    private var dice: OBJModel? = null
    private val mvpMatrix = FloatArray(16)
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    
    private var rotationX = 0f
    private var rotationY = 0f
    private var rotationZ = 0f
    private var startRotationX = 0f
    private var startRotationY = 0f
    private var startRotationZ = 0f
    private var targetRotationX = 0f
    private var targetRotationY = 0f
    private var targetRotationZ = 0f
    private var isTransitioning = false
    private var transitionSpeed = 0.25f  // Faster - 25% per frame
    private var positionY = 0f
    private var isRolling = false
    private var startingNumber = 1
    private var finalRolledNumber = 20
    private var rollTime = 0f
    
    private var onRollComplete: ((Int) -> Unit)? = null
    
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        
        dice = OBJModel(context)
    }
    
    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, 45f, ratio, 0.1f, 100f)
    }
    
    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        
        if (isRolling) {
            updateRoll()
        } else if (isTransitioning) {
            updateTransition()
        }
        
        // Camera - top-down view
        Matrix.setLookAtM(viewMatrix, 0,
            0f, 3f, 0f,  // Camera above looking down
            0f, 0f, 0f,  // Looking at center
            0f, 0f, -1f) // Up vector points backward (so we look down)
        
        // Model matrix - this model is 100 units tall!
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, positionY, 0f)
        Matrix.rotateM(modelMatrix, 0, rotationX, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, rotationY, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rotationZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, 0.008f, 0.008f, 0.008f)  // Normal size
        
        // Combine
        val temp = FloatArray(16)
        Matrix.multiplyMM(temp, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, temp, 0)
        
        dice?.draw(mvpMatrix, modelMatrix)
    }
    
    private fun updateRoll() {
        rollTime += 0.016f
        
        val duration = 1.2f
        val progress = (rollTime / duration).coerceIn(0f, 1f)
        
        if (progress < 1f) {
            // Interpolate from start to target, adding extra spins for effect
            val eased = progress * progress * (3f - 2f * progress)  // Smooth easing
            
            rotationX = startRotationX + (targetRotationX - startRotationX + 720f) * eased  // +2 full rotations
            rotationY = startRotationY + (targetRotationY - startRotationY + 720f) * eased
            rotationZ = startRotationZ + (targetRotationZ - startRotationZ + 720f) * eased
        } else {
            // Finished - lock to exact target
            rotationX = targetRotationX
            rotationY = targetRotationY
            rotationZ = targetRotationZ
            isRolling = false
            
            val callback = onRollComplete
            onRollComplete = null
            callback?.let {
                android.os.Handler(android.os.Looper.getMainLooper()).post { it(finalRolledNumber) }
            }
        }
    }
    
    private fun updateTransition() {
        // Smooth interpolation to target rotation - take SHORTEST path
        // Normalize angles to find shortest distance
        val deltaX = shortestAngle(rotationX, targetRotationX)
        val deltaY = shortestAngle(rotationY, targetRotationY)
        val deltaZ = shortestAngle(rotationZ, targetRotationZ)
        
        rotationX += deltaX * transitionSpeed
        rotationY += deltaY * transitionSpeed
        rotationZ += deltaZ * transitionSpeed
        
        // Stop when close enough
        if (kotlin.math.abs(deltaX) < 0.5f && kotlin.math.abs(deltaY) < 0.5f && kotlin.math.abs(deltaZ) < 0.5f) {
            rotationX = targetRotationX
            rotationY = targetRotationY
            rotationZ = targetRotationZ
            isTransitioning = false
            android.util.Log.d("Dice3D", "Transition complete")
        }
    }
    
    private fun shortestAngle(current: Float, target: Float): Float {
        // Find LONGEST rotation distance for visual effect
        var delta = target - current
        
        // Normalize to -180 to 180 range
        while (delta > 180f) delta -= 360f
        while (delta < -180f) delta += 360f
        
        // Take the LONG way - add 360 to make it spin more
        if (delta > 0) {
            delta -= 360f  // Go the long way counterclockwise
        } else {
            delta += 360f  // Go the long way clockwise
        }
        
        return delta
    }
    
    private fun setTargetRotation(number: Int) {
        // Calibrated rotations from user testing
        when (number) {
            1 -> { targetRotationX = 72.52f; targetRotationY = 196.20f; targetRotationZ = 334.35f }
            2 -> { targetRotationX = 106.93f; targetRotationY = -1.70f; targetRotationZ = 98.98f }
            3 -> { targetRotationX = 297.01f; targetRotationY = 84.08f; targetRotationZ = 205.69f }
            4 -> { targetRotationX = 34.36f; targetRotationY = 233.81f; targetRotationZ = 66.83f }
            5 -> { targetRotationX = 324.01f; targetRotationY = 354.50f; targetRotationZ = 250.05f }
            6 -> { targetRotationX = 39.64f; targetRotationY = -8.79f; targetRotationZ = 354.95f }
            7 -> { targetRotationX = 34.68f; targetRotationY = 13.09f; targetRotationZ = 72.31f }
            8 -> { targetRotationX = 325.33f; targetRotationY = 300.26f; targetRotationZ = 181.09f }
            9 -> { targetRotationX = 111.53f; targetRotationY = 302.62f; targetRotationZ = 100.29f }
            10 -> { targetRotationX = 139.61f; targetRotationY = -9.20f; targetRotationZ = 335.69f }
            11 -> { targetRotationX = 51.09f; targetRotationY = 225.85f; targetRotationZ = 21.47f }
            12 -> { targetRotationX = 32.52f; targetRotationY = 87.78f; targetRotationZ = 62.16f }
            13 -> { targetRotationX = 66.17f; targetRotationY = 96.73f; targetRotationZ = 207.62f }
            14 -> { targetRotationX = 98.31f; targetRotationY = 131.79f; targetRotationZ = 79.35f }
            15 -> { targetRotationX = 249.23f; targetRotationY = 272.66f; targetRotationZ = 210.08f }
            16 -> { targetRotationX = 213.81f; targetRotationY = -6.89f; targetRotationZ = 263.03f }
            17 -> { targetRotationX = 135.66f; targetRotationY = 37.78f; targetRotationZ = 108.66f }
            18 -> { targetRotationX = 75.24f; targetRotationY = 200.90f; targetRotationZ = 164.44f }
            19 -> { targetRotationX = 100.42f; targetRotationY = 13.06f; targetRotationZ = 336.87f }
            20 -> { targetRotationX = 337.14f; targetRotationY = 222.62f; targetRotationZ = 10.33f }
        }
        android.util.Log.d("Dice3D", "Target set for number $number")
    }
    
    fun testShowNumber(number: Int) {
        // For test mode - immediately show number without roll
        setTargetRotation(number)
        isTransitioning = true
        isRolling = false
    }
    
    fun startRoll(value: Int, onComplete: (Int) -> Unit) {
        // Generate the actual roll result (1-20)
        finalRolledNumber = (1..20).random()
        
        // Generate a different random starting position
        do {
            startingNumber = (1..20).random()
        } while (startingNumber == finalRolledNumber)
        
        onRollComplete = onComplete
        
        // Get starting rotation
        val (sx, sy, sz) = getRotationForNumber(startingNumber)
        startRotationX = sx
        startRotationY = sy
        startRotationZ = sz
        
        // Set dice to start position immediately
        rotationX = startRotationX
        rotationY = startRotationY
        rotationZ = startRotationZ
        
        // Get target rotation
        val (tx, ty, tz) = getRotationForNumber(finalRolledNumber)
        targetRotationX = tx
        targetRotationY = ty
        targetRotationZ = tz
        
        isRolling = true
        isTransitioning = false
        rollTime = 0f
        
        android.util.Log.d("Dice3D", "Rolling from $startingNumber to $finalRolledNumber")
    }
    
    private fun getRotationForNumber(number: Int): Triple<Float, Float, Float> {
        return when (number) {
            1 -> Triple(72.52f, 196.20f, 334.35f)
            2 -> Triple(106.93f, -1.70f, 98.98f)
            3 -> Triple(297.01f, 84.08f, 205.69f)
            4 -> Triple(34.36f, 233.81f, 66.83f)
            5 -> Triple(324.01f, 354.50f, 250.05f)
            6 -> Triple(39.64f, -8.79f, 354.95f)
            7 -> Triple(34.68f, 13.09f, 72.31f)
            8 -> Triple(325.33f, 300.26f, 181.09f)
            9 -> Triple(111.53f, 302.62f, 100.29f)
            10 -> Triple(139.61f, -9.20f, 335.69f)
            11 -> Triple(51.09f, 225.85f, 21.47f)
            12 -> Triple(32.52f, 87.78f, 62.16f)
            13 -> Triple(66.17f, 96.73f, 207.62f)
            14 -> Triple(98.31f, 131.79f, 79.35f)
            15 -> Triple(249.23f, 272.66f, 210.08f)
            16 -> Triple(213.81f, -6.89f, 263.03f)
            17 -> Triple(135.66f, 37.78f, 108.66f)
            18 -> Triple(75.24f, 200.90f, 164.44f)
            19 -> Triple(100.42f, 13.06f, 336.87f)
            20 -> Triple(337.14f, 222.62f, 10.33f)
            else -> Triple(0f, 0f, 0f)
        }
    }
    
    fun adjustRotation(deltaX: Float, deltaY: Float, deltaZ: Float) {
        rotationX = (rotationX + deltaX) % 360f
        rotationY = (rotationY + deltaY) % 360f
        rotationZ = (rotationZ + deltaZ) % 360f
    }
    
    fun getCurrentRotation(): Triple<Float, Float, Float> {
        return Triple(rotationX, rotationY, rotationZ)
    }
    
    private class OBJModel(private val context: Context) {
        
        private val vertexShaderCode = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            uniform vec3 uLightPos;
            attribute vec4 vPosition;
            attribute vec3 vNormal;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            varying float vLighting;
            
            void main() {
                gl_Position = uMVPMatrix * vPosition;
                vTexCoord = aTexCoord;
                
                vec3 fragPos = vec3(uModelMatrix * vPosition);
                vec3 normal = normalize(mat3(uModelMatrix) * vNormal);
                vec3 lightDir = normalize(uLightPos - fragPos);
                
                float diff = max(dot(normal, lightDir), 0.0);
                vLighting = 0.4 + diff * 0.6;
            }
        """
        
        private val fragmentShaderCode = """
            precision mediump float;
            uniform sampler2D uTexture;
            varying vec2 vTexCoord;
            varying float vLighting;
            
            void main() {
                vec4 texColor = texture2D(uTexture, vTexCoord);
                vec3 litColor = texColor.rgb * vLighting;
                gl_FragColor = vec4(litColor, texColor.a);
            }
        """
        
        private var vertexBuffer: FloatBuffer? = null
        private var normalBuffer: FloatBuffer? = null
        private var texBuffer: FloatBuffer? = null
        private val program: Int
        private val texture: Int
        private var vertexCount = 0
        
        init {
            loadOBJ()
            program = createProgram(vertexShaderCode, fragmentShaderCode)
            texture = createTexture()
        }
        
        private fun loadOBJ() {
            android.util.Log.d("Dice3D", "Starting OBJ load...")
            val vertices = mutableListOf<Float>()
            val normals = mutableListOf<Float>()
            val texCoords = mutableListOf<Float>()
            
            val tempVertices = mutableListOf<FloatArray>()
            val tempNormals = mutableListOf<FloatArray>()
            val tempTexCoords = mutableListOf<FloatArray>()
            
            try {
                val reader = BufferedReader(InputStreamReader(context.assets.open("d20.obj")))
                var line: String?
                var lineCount = 0
                
                while (reader.readLine().also { line = it } != null) {
                    lineCount++
                    val parts = line!!.trim().split("\\s+".toRegex())
                    
                    when (parts[0]) {
                        "v" -> {
                            tempVertices.add(floatArrayOf(
                                parts[1].toFloat(),
                                parts[2].toFloat(),
                                parts[3].toFloat()
                            ))
                        }
                        "vt" -> {
                            tempTexCoords.add(floatArrayOf(
                                parts[1].toFloat(),
                                if (parts.size > 2) parts[2].toFloat() else 0f
                            ))
                        }
                        "vn" -> {
                            tempNormals.add(floatArrayOf(
                                parts[1].toFloat(),
                                parts[2].toFloat(),
                                parts[3].toFloat()
                            ))
                        }
                        "f" -> {
                            // Parse face: f v/vt/vn v/vt/vn v/vt/vn
                            for (i in 1..3) {
                                val indices = parts[i].split("/")
                                val vIdx = indices[0].toInt() - 1
                                val vtIdx = if (indices.size > 1 && indices[1].isNotEmpty()) indices[1].toInt() - 1 else -1
                                val vnIdx = if (indices.size > 2 && indices[2].isNotEmpty()) indices[2].toInt() - 1 else -1
                                
                                // Add vertex
                                val v = tempVertices[vIdx]
                                vertices.add(v[0])
                                vertices.add(v[1])
                                vertices.add(v[2])
                                
                                // Add texture coord from file
                                if (vtIdx >= 0 && vtIdx < tempTexCoords.size) {
                                    val vt = tempTexCoords[vtIdx]
                                    texCoords.add(vt[0])
                                    texCoords.add(vt[1])
                                } else {
                                    // Default if missing
                                    texCoords.add(0.5f)
                                    texCoords.add(0.5f)
                                }
                                
                                // Add normal
                                if (vnIdx >= 0 && vnIdx < tempNormals.size) {
                                    val vn = tempNormals[vnIdx]
                                    normals.add(vn[0])
                                    normals.add(vn[1])
                                    normals.add(vn[2])
                                } else {
                                    normals.add(0f)
                                    normals.add(1f)
                                    normals.add(0f)
                                }
                            }
                        }
                    }
                }
                reader.close()
                android.util.Log.d("Dice3D", "OBJ loaded! Lines: $lineCount, Vertices: ${tempVertices.size}, TexCoords: ${tempTexCoords.size}, Normals: ${tempNormals.size}, Final triangles: ${vertices.size/3}, Generated UVs: ${texCoords.size/2}")
                android.util.Log.d("Dice3D", "First vertex: ${if (tempVertices.isNotEmpty()) tempVertices[0].contentToString() else "NONE"}")
                android.util.Log.d("Dice3D", "Vertex count: $vertexCount")
            } catch (e: Exception) {
                android.util.Log.e("Dice3D", "Failed to load OBJ: ${e.message}")
                e.printStackTrace()
            }
            
            vertexCount = vertices.size / 3
            
            vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4).run {
                order(ByteOrder.nativeOrder())
                asFloatBuffer().apply {
                    put(vertices.toFloatArray())
                    position(0)
                }
            }
            
            normalBuffer = ByteBuffer.allocateDirect(normals.size * 4).run {
                order(ByteOrder.nativeOrder())
                asFloatBuffer().apply {
                    put(normals.toFloatArray())
                    position(0)
                }
            }
            
            texBuffer = ByteBuffer.allocateDirect(texCoords.size * 4).run {
                order(ByteOrder.nativeOrder())
                asFloatBuffer().apply {
                    put(texCoords.toFloatArray())
                    position(0)
                }
            }
        }
        
        private fun createProgram(vs: String, fs: String): Int {
            val vShader = GLES20.glCreateShader(GLES20.GL_VERTEX_SHADER)
            GLES20.glShaderSource(vShader, vs)
            GLES20.glCompileShader(vShader)
            
            val fShader = GLES20.glCreateShader(GLES20.GL_FRAGMENT_SHADER)
            GLES20.glShaderSource(fShader, fs)
            GLES20.glCompileShader(fShader)
            
            return GLES20.glCreateProgram().also {
                GLES20.glAttachShader(it, vShader)
                GLES20.glAttachShader(it, fShader)
                GLES20.glLinkProgram(it)
            }
        }
        
        private fun createTexture(): Int {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            
            // Load YOUR actual texture
            val bitmap = try {
                android.util.Log.d("Dice3D", "Loading dice_color.png texture...")
                val inputStream = context.assets.open("dice_color.png")
                BitmapFactory.decodeStream(inputStream).also {
                    inputStream.close()
                    android.util.Log.d("Dice3D", "Texture loaded! Size: ${it.width}x${it.height}")
                }
            } catch (e: Exception) {
                android.util.Log.e("Dice3D", "Failed to load texture: ${e.message}")
                e.printStackTrace()
                // Fallback to generated texture if file not found
                createDiceTexture()
            }
            
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
            
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            
            bitmap.recycle()
            
            return ids[0]
        }
        
        private fun createDiceTexture(): Bitmap {
            val size = 1024
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            
            // Pearlescent white gradient
            val gradient = RadialGradient(
                size / 2f, size / 2f, size * 0.7f,
                intArrayOf(
                    Color.rgb(255, 255, 255),
                    Color.rgb(248, 248, 252),
                    Color.rgb(240, 240, 248),
                    Color.rgb(230, 230, 245)
                ),
                floatArrayOf(0f, 0.3f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
            
            canvas.drawPaint(Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = gradient })
            
            // Subtle marble effect
            val random = java.util.Random(456)
            val marble = Paint(Paint.ANTI_ALIAS_FLAG)
            for (i in 0..60) {
                marble.color = Color.argb(
                    random.nextInt(12) + 6,
                    225 + random.nextInt(20),
                    228 + random.nextInt(20),
                    238 + random.nextInt(12)
                )
                canvas.drawCircle(
                    random.nextFloat() * size,
                    random.nextFloat() * size,
                    random.nextFloat() * 10 + 3,
                    marble
                )
            }
            
            val textSize = size * 0.35f
            val text = "20"
            val yPos = size / 2f + textSize * 0.32f
            
            // Shadow
            canvas.drawText(text, size / 2f + 5f, yPos + 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                color = Color.argb(100, 0, 0, 0)
                maskFilter = BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL)
            })
            
            // Outline
            canvas.drawText(text, size / 2f, yPos, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                color = Color.rgb(120, 0, 0)
                style = Paint.Style.STROKE
                strokeWidth = 8f
            })
            
            // Main text with gradient
            canvas.drawText(text, size / 2f, yPos, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                shader = LinearGradient(
                    0f, size / 2f - textSize / 2f,
                    0f, size / 2f + textSize / 2f,
                    Color.rgb(200, 10, 10),
                    Color.rgb(140, 0, 0),
                    Shader.TileMode.CLAMP
                )
            })
            
            return bmp
        }
        
        fun draw(mvpMatrix: FloatArray, modelMatrix: FloatArray) {
            GLES20.glUseProgram(program)
            
            val pos = GLES20.glGetAttribLocation(program, "vPosition")
            GLES20.glEnableVertexAttribArray(pos)
            GLES20.glVertexAttribPointer(pos, 3, GLES20.GL_FLOAT, false, 12, vertexBuffer)
            
            val norm = GLES20.glGetAttribLocation(program, "vNormal")
            GLES20.glEnableVertexAttribArray(norm)
            GLES20.glVertexAttribPointer(norm, 3, GLES20.GL_FLOAT, false, 12, normalBuffer)
            
            val tex = GLES20.glGetAttribLocation(program, "aTexCoord")
            GLES20.glEnableVertexAttribArray(tex)
            GLES20.glVertexAttribPointer(tex, 2, GLES20.GL_FLOAT, false, 8, texBuffer)
            
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uMVPMatrix"), 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uModelMatrix"), 1, false, modelMatrix, 0)
            GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uLightPos"), 100f, 150f, 200f)
            
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uTexture"), 0)
            
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
            
            GLES20.glDisableVertexAttribArray(pos)
            GLES20.glDisableVertexAttribArray(norm)
            GLES20.glDisableVertexAttribArray(tex)
        }
    }
}
