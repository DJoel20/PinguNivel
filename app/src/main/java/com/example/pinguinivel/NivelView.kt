package com.example.pinguinivel

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

class NivelView(context: Context) : View(context) {

    var hayGiroscopio = true
    var roll = 0f
        private set
    var pitch = 0f
        private set

    private var crudoRoll = 0f
    private var crudoPitch = 0f
    private var ceroRoll = 0f
    private var ceroPitch = 0f

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val boton = RectF(70f, 89f, 130f, 102f)

    // El diseño se dibuja en un lienzo virtual de 200 x 104 (horizontal)
    private var escala = 1f
    private var dx = 0f
    private var dy = 0f

    fun mostrar(r: Float, pi: Float) {
        crudoRoll = r
        crudoPitch = pi
        roll = r - ceroRoll
        pitch = pi - ceroPitch
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        escala = min(w / 200f, h / 104f)
        dx = (w - 200f * escala) / 2
        dy = (h - 104f * escala) / 2
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_UP &&
            boton.contains((e.x - dx) / escala, (e.y - dy) / escala)) {
            ceroRoll = crudoRoll
            ceroPitch = crudoPitch
            mostrar(crudoRoll, crudoPitch)
            performClick()
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onDraw(c: Canvas) {
        val nivelado = abs(roll) < 1f && abs(pitch) < 1f

        // Cielo polar (aurora verde cuando está nivelado)
        c.drawColor(if (nivelado) Color.rgb(18, 92, 94) else Color.rgb(22, 38, 76))
        c.save()
        c.translate(dx, dy)
        c.scale(escala, escala)

        // Estrellas y luna
        for (i in 0..24) circulo(c, (i * 37 % 200).toFloat(), (i * 53 % 55).toFloat(), 0.4f, Color.WHITE)
        circulo(c, 184f, 14f, 6f, Color.rgb(255, 241, 190))

        texto(c, "PingüiNivel", 100f, 12f, 10f, Color.WHITE)
        val mensaje = when {
            nivelado -> "¡Perfecto! Pingu está feliz 🐟"
            abs(roll) > 20f || abs(pitch) > 20f -> "¡Auxilio, me resbalo!"
            else -> "Ayuda a Pingu a equilibrarse"
        }
        texto(c, mensaje, 100f, 21f, 5f, Color.rgb(180, 230, 255))

        // Mar
        p.color = Color.rgb(33, 105, 160)
        c.drawRect(-200f, 68f, 400f, 300f, p)

        c.save()
        c.translate(5f, -19f)          // pingüino a la izquierda
        dibujarTempano(c, nivelado)
        c.restore()
        c.save()
        c.translate(100f, -77f)        // estanque a la derecha
        dibujarEstanque(c, nivelado)
        c.restore()

        texto(c, "X: %.1f°    Y: %.1f°".format(roll, pitch), 55f, 85f, 6f, Color.WHITE)
        p.color = Color.rgb(255, 159, 67)
        c.drawRoundRect(boton, 7f, 7f, p)
        texto(c, "🐾 Calibrar", 100f, 98f, 6f, Color.WHITE)
        if (!hayGiroscopio) texto(c, "Sin giroscopio: modo acelerómetro", 164f, 98f, 3.5f, Color.YELLOW)
        c.restore()
    }

    private fun dibujarTempano(c: Canvas, nivelado: Boolean) {
        c.save()
        c.rotate(-roll.coerceIn(-30f, 30f), 50f, 85f)

        p.color = Color.rgb(214, 243, 255)
        c.drawRoundRect(8f, 83f, 92f, 93f, 5f, 5f, p)

        // El pingüino resbala hacia el lado más bajo
        val x = 50f - roll.coerceIn(-30f, 30f) * 1.1f
        val salto = if (nivelado) abs(sin(System.currentTimeMillis() / 150.0)).toFloat() * 4f else 0f
        pinguino(c, x, 83f - salto, nivelado)
        c.restore()
        if (nivelado) postInvalidateOnAnimation()
    }

    // (x, y) es el punto donde apoya las patas
    private fun pinguino(c: Canvas, x: Float, y: Float, feliz: Boolean) {
        val negro = Color.rgb(30, 30, 45)
        val naranja = Color.rgb(255, 159, 67)
        ovalo(c, x - 6f, y - 1f, 5f, 2f, naranja)                  // patas
        ovalo(c, x + 6f, y - 1f, 5f, 2f, naranja)
        val ala = if (feliz) 10f else 0f
        ovalo(c, x - 12f, y - 14f - ala, 3f, 8f, negro)            // alas
        ovalo(c, x + 12f, y - 14f - ala, 3f, 8f, negro)
        ovalo(c, x, y - 17f, 12f, 17f, negro)                      // cuerpo
        ovalo(c, x, y - 12f, 8.5f, 11f, Color.WHITE)               // panza
        for (lado in listOf(-4f, 4f)) {
            circulo(c, x + lado, y - 25f, 3.2f, Color.WHITE)       // ojos
            circulo(c, x + lado, y - 25f, 1.6f, negro)
            circulo(c, x + lado * 1.8f, y - 20f, 1.6f, Color.rgb(255, 140, 160))
        }
        ovalo(c, x, y - 20f, 3.5f, 2f, naranja)                    // pico
    }

    // Vista superior: el pez flota hacia el lado más alto, como una burbuja
    private fun dibujarEstanque(c: Canvas, nivelado: Boolean) {
        val cx = 50f
        val cy = 135f
        circulo(c, cx, cy, 29f, Color.rgb(214, 243, 255))
        circulo(c, cx, cy, 26f, Color.rgb(70, 160, 205))
        circulo(c, cx, cy, 9f, if (nivelado) Color.rgb(90, 220, 140) else Color.rgb(110, 190, 225))

        var bx = roll * 1.2f
        var by = -pitch * 1.2f
        val d = hypot(bx, by)
        if (d > 19f) {
            bx *= 19f / d
            by *= 19f / d
        }
        val fx = cx + bx
        val fy = cy + by
        val color = Color.rgb(255, 159, 67)
        val cola = Path().apply {
            moveTo(fx + 3f, fy)
            lineTo(fx + 8f, fy - 4f)
            lineTo(fx + 8f, fy + 4f)
            close()
        }
        p.color = color
        c.drawPath(cola, p)
        ovalo(c, fx - 1f, fy, 6f, 4f, color)
        circulo(c, fx - 4f, fy - 1f, 0.9f, Color.BLACK)
    }

    private fun circulo(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        p.color = color
        c.drawCircle(x, y, r, p)
    }

    private fun ovalo(c: Canvas, x: Float, y: Float, rx: Float, ry: Float, color: Int) {
        p.color = color
        c.drawOval(x - rx, y - ry, x + rx, y + ry, p)
    }

    private fun texto(c: Canvas, t: String, x: Float, y: Float, tam: Float, color: Int) {
        p.color = color
        p.textSize = tam
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create("casual", Typeface.BOLD)
        c.drawText(t, x, y, p)
    }
}