package com.mapeador.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

class TouchService : AccessibilityService() {

    companion object {
        var instance: TouchService? = null

        private val TECLAS = listOf(
            KeyEvent.KEYCODE_F, KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_R,
            KeyEvent.KEYCODE_G, KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_T,
            KeyEvent.KEYCODE_Z, KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_C,
            KeyEvent.KEYCODE_V
        )
    }

    private class Alvo(
        val tecla: Int,
        val view: TextView,
        val params: WindowManager.LayoutParams
    )

    private var wm: WindowManager? = null
    private val alvos = mutableListOf<Alvo>()
    private var visivel = false

    override fun onServiceConnected() {
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onUnbind(intent: Intent?): Boolean {
        esconder()
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!visivel) return false
        val alvo = alvos.firstOrNull { it.tecla == event.keyCode } ?: return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            disparar(alvo)
        }
        return true
    }

    fun alternar() {
        if (visivel) esconder() else mostrar()
    }

    private fun mostrar() {
        visivel = true
        val salvos = carregar()
        if (salvos.isEmpty()) {
            val m = resources.displayMetrics
            criarAlvo(TECLAS[0], m.widthPixels / 2, m.heightPixels / 2)
        } else {
            for (s in salvos) {
                criarAlvo(s.first, s.second, s.third)
            }
        }
        salvar()
    }

    private fun esconder() {
        for (a in alvos) {
            try {
                wm?.removeView(a.view)
            } catch (e: Exception) {
            }
        }
        alvos.clear()
        visivel = false
    }

    fun adicionarAlvo() {
        if (!visivel) mostrar()
        val livre = TECLAS.firstOrNull { t -> alvos.none { it.tecla == t } }
        if (livre == null) {
            Toast.makeText(this, "Limite de alvos atingido", Toast.LENGTH_SHORT).show()
            return
        }
        val m = resources.displayMetrics
        val desloc = alvos.size * 40
        criarAlvo(livre, m.widthPixels / 2 + desloc, m.heightPixels / 2 + desloc)
        salvar()
    }

    fun removerUltimo() {
        val ultimo = alvos.lastOrNull() ?: return
        try {
            wm?.removeView(ultimo.view)
        } catch (e: Exception) {
        }
        alvos.remove(ultimo)
        salvar()
    }

    private fun salvar() {
        val texto = alvos.joinToString(";") { a ->
            "${a.tecla},${a.params.x},${a.params.y}"
        }
        getSharedPreferences("mapeador", Context.MODE_PRIVATE)
            .edit()
            .putString("alvos", texto)
            .apply()
    }

    private fun carregar(): List<Triple<Int, Int, Int>> {
        val texto = getSharedPreferences("mapeador", Context.MODE_PRIVATE)
            .getString("alvos", "") ?: ""
        val lista = mutableListOf<Triple<Int, Int, Int>>()
        for (parte in texto.split(";")) {
            val p = parte.split(",")
            if (p.size == 3) {
                val t = p[0].toIntOrNull()
                val x = p[1].toIntOrNull()
                val y = p[2].toIntOrNull()
                if (t != null && x != null && y != null && TECLAS.contains(t)) {
                    lista.add(Triple(t, x, y))
                }
            }
        }
        return lista
    }

    private fun criarAlvo(tecla: Int, x: Int, y: Int) {
        val tamanho = (64 * resources.displayMetrics.density).toInt()
        val nome = KeyEvent.keyCodeToString(tecla).removePrefix("KEYCODE_")

        val view = TextView(this).apply {
            text = nome
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
            alpha = 0.85f
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E53935"))
                setStroke(4, Color.WHITE)
            }
        }

        val params = WindowManager.LayoutParams(
            tamanho,
            tamanho,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }

        var inicioX = 0f
        var inicioY = 0f
        var paramX = 0
        var paramY = 0
        var moveu = false

        view.setOnTouchListener { v, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    inicioX = ev.rawX
                    inicioY = ev.rawY
                    paramX = params.x
                    paramY = params.y
                    moveu = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - inicioX
                    val dy = ev.rawY - inicioY
                    if (abs(dx) > 10 || abs(dy) > 10) moveu = true
                    if (moveu) {
                        params.x = paramX + dx.toInt()
                        params.y = paramY + dy.toInt()
                        wm?.updateViewLayout(v, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moveu) salvar()
                    true
                }
                else -> false
            }
        }

        wm?.addView(view, params)
        alvos.add(Alvo(tecla, view, params))
    }

    private fun disparar(a: Alvo) {
        val pos = IntArray(2)
        a.view.getLocationOnScreen(pos)
        val cx = pos[0] + a.view.width / 2f
        val cy = pos[1] + a.view.height / 2f

        // deixa a bolinha "transparente" ao toque pro toque passar por ela
        a.params.flags = a.params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        try {
            wm?.updateViewLayout(a.view, a.params)
        } catch (e: Exception) {
        }

        Handler(Looper.getMainLooper()).postDelayed({
            val path = Path().apply { moveTo(cx, cy) }
            val stroke = GestureDescription.StrokeDescription(path, 0, 50)
            val gesto = GestureDescription.Builder().addStroke(stroke).build()
            val ok = dispatchGesture(
                gesto,
                object : GestureResultCallback() {
                    override fun onCompleted(g: GestureDescription?) {
                        restaurar(a)
                    }

                    override fun onCancelled(g: GestureDescription?) {
                        restaurar(a)
                    }
                },
                null
            )
            if (!ok) restaurar(a)
        }, 80)
    }

    private fun restaurar(a: Alvo) {
        try {
            a.params.flags =
                a.params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            wm?.updateViewLayout(a.view, a.params)
        } catch (e: Exception) {
        }
    }
}
