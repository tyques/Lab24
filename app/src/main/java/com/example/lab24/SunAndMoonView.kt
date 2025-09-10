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
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class SunAndMoonView
@JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) :
    SurfaceView(context, attrs, defStyleAttr),
    SurfaceHolder.Callback {

    private var tick = 0
    private var isRunning = true
    private val sunPath = createSunPath()
    private val moonPath = createMoonPath()
    private val matrix = Matrix()


    init {
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        thread {
            while (isRunning) {
                val canvas = holder.lockCanvas()
                try {
                    canvas.drawColor(getBackgroundColor(tick))

                    drawAnimatedSun(tick, canvas)
                    drawAnimatedMoon(tick, canvas)
                    tick++

                    Thread.sleep(16)
                } finally {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {}
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        isRunning = false
    }

    private fun createSunPath(): Path {
        val path = Path()
        val sunRadius = 80f
        val rayLength = 40f
        path.addCircle(0f, 0f, sunRadius, Path.Direction.CW)

        val rayCount = 12
        for (i in 0 until rayCount) {
            val angle = PI * 2 * i / rayCount
            val startX = sunRadius * cos(angle).toFloat()
            val startY = sunRadius * sin(angle).toFloat()
            val endX = (sunRadius + rayLength) * cos(angle).toFloat()
            val endY = (sunRadius + rayLength) * sin(angle).toFloat()

            path.moveTo(startX, startY)
            path.lineTo(endX, endY)
        }

        return path
    }

    private fun createMoonPath(): Path {
        val path = Path()
        val moonRadius = 80f

        path.addCircle(0f, 0f, moonRadius, Path.Direction.CW)

        val cutoutRadius = moonRadius * 0.8f
        val cutoutPath = Path()
        cutoutPath.addCircle(moonRadius * 0.6f, 0f, cutoutRadius, Path.Direction.CW)


        path.op(cutoutPath, Path.Op.DIFFERENCE)

        return path
    }

    private fun drawAnimatedSun(tick: Int, canvas: Canvas) {
        val height = canvas.height.toFloat()
        val width = canvas.width.toFloat()

        val orbitCenterX = width / 2
        val orbitCenterY = height * 0.9f
        val orbitRadius = width * 0.6f


        val orbitAngle = (tick % 360) * 2 * PI / 360
        val sunX = orbitCenterX + orbitRadius * cos(orbitAngle).toFloat()
        val sunY = orbitCenterY + orbitRadius * sin(orbitAngle).toFloat()

            val transformedPath = Path()
            matrix.reset()
            matrix.postRotate((tick % 360).toFloat(), 0f, 0f)
            matrix.postTranslate(sunX, sunY)
            sunPath.transform(matrix, transformedPath)

            val sunPaint = Paint().apply {
                color = Color.argb(255, 255, 255, 0)
                style = Paint.Style.FILL
                isAntiAlias = true
            }

            val outlinePaint = Paint().apply {
                color = Color.argb(255, 200, 150, 0)
                style = Paint.Style.STROKE
                strokeWidth = 3f
                isAntiAlias = true
            }

            canvas.drawPath(transformedPath, sunPaint)
            canvas.drawPath(transformedPath, outlinePaint)
    }



    private fun drawAnimatedMoon(tick: Int, canvas: Canvas) {
        val height = canvas.height.toFloat()
        val width = canvas.width.toFloat()

        val orbitCenterX = width / 2
        val orbitCenterY = height * 0.9f
        val orbitRadius = width * 0.6f


        val orbitAngle = ((tick + 180) % 360) * 2 * PI / 360
        val moonX = orbitCenterX + orbitRadius * cos(orbitAngle).toFloat()
        val moonY = orbitCenterY + orbitRadius * sin(orbitAngle).toFloat()

            val transformedPath = Path()
            matrix.reset()

            val centerDirection = atan2(
                (orbitCenterY - moonY).toDouble(),
                (orbitCenterX - moonX).toDouble()
            )
            val rotationAngle = Math.toDegrees(centerDirection).toFloat() - 90f

            matrix.postRotate(rotationAngle, 0f, 0f)
            matrix.postTranslate(moonX, moonY)
            moonPath.transform(matrix, transformedPath)

            val moonPaint = Paint().apply {
                color = Color.argb(255, 220, 220, 220)
                style = Paint.Style.FILL
                isAntiAlias = true
            }

            val outlinePaint = Paint().apply {
                color = Color.argb(200, 150, 150, 150)
                style = Paint.Style.STROKE
                strokeWidth = 2f
                isAntiAlias = true
            }

            canvas.drawPath(transformedPath, moonPaint)
            canvas.drawPath(transformedPath, outlinePaint)
    }

    private fun getBackgroundColor(tick: Int): Int {
        val currentTick = tick % 360

        val nightColor = Color.BLACK
        val dayColor = Color.rgb(135, 206, 235)
        val sunsetColor = Color.rgb(231, 167, 17)




        return when (currentTick) {
            // From Midnight (tick 90) to Sunrise (tick 180) -> Black to Orange
            in 90..179 -> {
                val fraction = (currentTick - 90) / 90f
                interpolateColor(nightColor, dayColor, fraction)
            }
            // From Sunrise (tick 180) to Noon (tick 270) -> Orange to Light Blue
            in 180..269 -> {
                dayColor
            }
            // From Noon (tick 270) to Sunset (tick 359) -> Light Blue to Orange
            in 270..359 -> {
                val fraction = (currentTick - 270) / 90f
                interpolateColor(dayColor, sunsetColor, fraction)
            }
            // From Sunset (tick 0) to Midnight (tick 89) -> Orange to Black
            else -> { // covers 0..89
                val fraction = currentTick / 90f
                interpolateColor(sunsetColor, nightColor, fraction)
            }
        }
    }

    private fun interpolateColor(startColor: Int, endColor: Int, fraction: Float): Int {
        val startA = Color.alpha(startColor)
        val startR = Color.red(startColor)
        val startG = Color.green(startColor)
        val startB = Color.blue(startColor)

        val endA = Color.alpha(endColor)
        val endR = Color.red(endColor)
        val endG = Color.green(endColor)
        val endB = Color.blue(endColor)

        val a = (startA + (endA - startA) * fraction).toInt()
        val r = (startR + (endR - startR) * fraction).toInt()
        val g = (startG + (endG - startG) * fraction).toInt()
        val b = (startB + (endB - startB) * fraction).toInt()

        return Color.argb(a, r, g, b)
    }
}