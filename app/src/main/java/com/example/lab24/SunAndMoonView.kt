package com.example.lab24

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class SunAndMoonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : SurfaceView(context, attrs, defStyleAttr), SurfaceHolder.Callback {

    private var drawingThread: DrawingThread? = null

    init {
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        drawingThread = DrawingThread(holder).apply {
            isRunning = true
            start()
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {

    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        var retry = true
        drawingThread?.isRunning = false
        while (retry) {
            try {
                drawingThread?.join()
                retry = false
            } catch (e: InterruptedException) {
            }
        }
    }

    private inner class DrawingThread(private val surfaceHolder: SurfaceHolder) : Thread() {

        var isRunning = false
        private var lastFrameTime = System.nanoTime()

        private val sunPath = createSunPath()
        private val moonPath = createMoonPath()
        private val transformationMatrix = Matrix()

        private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.YELLOW
            style = Paint.Style.FILL
        }

        private val sunOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(200, 150, 0)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        private val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.LTGRAY
            style = Paint.Style.FILL
        }

        private val moonOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GRAY
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        private var angle = 0.0

        override fun run() {
            while (isRunning) {
                val canvas = surfaceHolder.lockCanvas() ?: continue

                val currentTime = System.nanoTime()
                val deltaTime = (currentTime - lastFrameTime) / 1_000_000_000.0 // Дельта времени в секундах
                lastFrameTime = currentTime

                updateState(deltaTime)

                try {
                    synchronized(surfaceHolder) {
                        draw(canvas)
                    }
                } finally {
                    surfaceHolder.unlockCanvasAndPost(canvas)
                }
            }
        }

        private fun updateState(deltaTime: Double) {
            angle = (angle + ANIMATION_SPEED * deltaTime) % 360
        }

        private fun draw(canvas: Canvas) {
            canvas.drawColor(getBackgroundColor(angle))
            drawAnimatedSun(canvas, angle)
            drawAnimatedMoon(canvas, angle)
        }

        private fun drawAnimatedSun(canvas: Canvas, angle: Double) {
            val orbitCenterX = canvas.width / 2f
            val orbitCenterY = canvas.height * 0.9f
            val orbitRadius = canvas.width * 0.6f

            val orbitAngleRad = Math.toRadians(angle)
            val sunX = orbitCenterX + orbitRadius * cos(orbitAngleRad).toFloat()
            val sunY = orbitCenterY + orbitRadius * sin(orbitAngleRad).toFloat()

            val transformedPath = Path()
            transformationMatrix.apply {
                reset()
                postRotate(angle.toFloat(), 0f, 0f)
                postTranslate(sunX, sunY)
            }
            sunPath.transform(transformationMatrix, transformedPath)

            canvas.drawPath(transformedPath, sunPaint)
            canvas.drawPath(transformedPath, sunOutlinePaint)
        }

        private fun drawAnimatedMoon(canvas: Canvas, angle: Double) {
            val orbitCenterX = canvas.width / 2f
            val orbitCenterY = canvas.height * 0.9f
            val orbitRadius = canvas.width * 0.6f

            val orbitAngleRad = Math.toRadians((angle + 180) % 360)
            val moonX = orbitCenterX + orbitRadius * cos(orbitAngleRad).toFloat()
            val moonY = orbitCenterY + orbitRadius * sin(orbitAngleRad).toFloat()

            val transformedPath = Path()
            transformationMatrix.apply {
                reset()
                val centerDirection = atan2(
                    (orbitCenterY - moonY).toDouble(),
                    (orbitCenterX - moonX).toDouble()
                )
                val rotationAngle = Math.toDegrees(centerDirection).toFloat() - 90f
                postRotate(rotationAngle, 0f, 0f)
                postTranslate(moonX, moonY)
            }
            moonPath.transform(transformationMatrix, transformedPath)

            canvas.drawPath(transformedPath, moonPaint)
            canvas.drawPath(transformedPath, moonOutlinePaint)
        }

        private fun getBackgroundColor(angle: Double): Int {
            return when (angle) {
                in 90.0..180.0 -> {
                    val fraction = ((angle - 90) / 90.0).toFloat()
                    interpolateColor(NIGHT_COLOR, DAY_COLOR, fraction)
                }
                in 180.0..270.0 -> DAY_COLOR
                in 270.0..360.0 -> {
                    val fraction = ((angle - 270) / 90.0).toFloat()
                    interpolateColor(DAY_COLOR, SUNSET_COLOR, fraction)
                }
                else -> { // 0..90
                    val fraction = (angle / 90.0).toFloat()
                    interpolateColor(SUNSET_COLOR, NIGHT_COLOR, fraction)
                }
            }
        }
    }

    companion object {
        private const val ANIMATION_SPEED = 40.0

        private const val SUN_RADIUS = 80f
        private const val RAY_LENGTH = 40f
        private const val RAY_COUNT = 12
        private const val MOON_RADIUS = 80f

        private val NIGHT_COLOR = Color.BLACK
        private val DAY_COLOR = Color.rgb(135, 206, 235)
        private val SUNSET_COLOR = Color.rgb(231, 167, 17)
    }

    private fun createSunPath(): Path {
        return Path().apply {
            addCircle(0f, 0f, SUN_RADIUS, Path.Direction.CW)
            for (i in 0 until RAY_COUNT) {
                val angle = PI * 2 * i / RAY_COUNT
                val startX = SUN_RADIUS * cos(angle).toFloat()
                val startY = SUN_RADIUS * sin(angle).toFloat()
                val endX = (SUN_RADIUS + RAY_LENGTH) * cos(angle).toFloat()
                val endY = (SUN_RADIUS + RAY_LENGTH) * sin(angle).toFloat()
                moveTo(startX, startY)
                lineTo(endX, endY)
            }
        }
    }

    private fun createMoonPath(): Path {
        return Path().apply {
            addCircle(0f, 0f, MOON_RADIUS, Path.Direction.CW)
            val cutoutRadius = MOON_RADIUS * 0.8f
            val cutoutPath = Path().apply {
                addCircle(MOON_RADIUS * 0.6f, 0f, cutoutRadius, Path.Direction.CW)
            }
            op(cutoutPath, Path.Op.DIFFERENCE)
        }
    }

    private fun interpolateColor(startColor: Int, endColor: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        val startA = Color.alpha(startColor)
        val startR = Color.red(startColor)
        val startG = Color.green(startColor)
        val startB = Color.blue(startColor)

        val endA = Color.alpha(endColor)
        val endR = Color.red(endColor)
        val endG = Color.green(endColor)
        val endB = Color.blue(endColor)

        val a = (startA + (endA - startA) * f).toInt()
        val r = (startR + (endR - startR) * f).toInt()
        val g = (startG + (endG - startG) * f).toInt()
        val b = (startB + (endB - startB) * f).toInt()

        return Color.argb(a, r, g, b)
    }
}