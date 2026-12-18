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
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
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
    ) {
        var pressionado = false
        var segurando = false
        var tocando = false
        var inicio = 0L
        var cx = 0f
        var cy = 0f
        var decisao: Runnable? = null
    }

    private var wm: WindowManager? = null
    private val alvos = mutableListOf<Alvo>()
    private var visivel = false
    private val handler = Handler(Looper.getMainLooper())

    private var gestoAtivo = false
    private var geracao = 0
    private var ralo: View? = null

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
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.repeatCount == 0 && !alvo.pressionado) pressionar(alvo)
        } else if (event.action == KeyEvent.ACTION_UP) {
            soltar(alvo)
        }
        return true
    }

    fun alternar() {
        if (visivel) esconder() else mostrar()
    }

    private fun mostrar() {
        visivel = true
        criarRalo()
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
            a.decisao?.let { handler.removeCallbacks(it) }
            a.pressionado = false
            a.segurando = false
        }
        if (gestoAtivo) {
            geracao++
            liberar(geracao)
        }
        for (a in alvos) {
            try {
                wm?.removeView(a.view)
            } catch (e: Exception) {
            }
        }
        alvos.clear()
        visivel = false
        val r = ralo
        ralo = null
        if (r != null) {
            handler.postDelayed({
                try {
                    wm?.removeView(r)
                } catch (e: Exception) {
                }
            }, 400)
        }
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
        ultimo.decisao?.let { handler.removeCallbacks(it) }
        val estavaSegurando = ultimo.segurando
        ultimo.pressionado = false
        ultimo.segurando = false
        try {
            wm?.removeView(ultimo.view)
        } catch (e: Exception) {
        }
        alvos.remove(ultimo)
        if (estavaSegurando) redisparar()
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

    private fun criarRalo() {
        if (ralo != null) return
        val m = resources.displayMetrics
        val lado = (16 * m.density).toInt()
        val v = View(this)
        v.setOnTouchListener { _, _ -> true }
        val p = WindowManager.LayoutParams(
            lado,
            lado,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = m.heightPixels / 2
        }
        wm?.addView(v, p)
        ralo = v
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

    private fun definirTocavel(a: Alvo, tocavel: Boolean) {
        try {
            a.params.flags = if (tocavel) {
                a.params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            } else {
                a.params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            }
            wm?.updateViewLayout(a.view, a.params)
        } catch (e: Exception) {
        }
    }

    private fun restaurarTodos() {
        for (a in alvos) {
            if (!a.pressionado && !a.segurando && !a.tocando) {
                definirTocavel(a, true)
            }
        }
    }

    private fun pressionar(a: Alvo) {
        val pos = IntArray(2)
        a.view.getLocationOnScreen(pos)
        a.cx = pos[0] + a.view.width / 2f
        a.cy = pos[1] + a.view.height / 2f
        a.pressionado = true
        a.inicio = SystemClock.uptimeMillis()
        // deixa a bolinha "transparente" ao toque pro toque passar por ela
        definirTocavel(a, false)

        val r = Runnable {
            if (a.pressionado) {
                a.segurando = true
                redisparar()
            }
        }
        a.decisao = r
        handler.postDelayed(r, 150)
    }

    private fun soltar(a: Alvo) {
        if (!a.pressionado) return
        a.pressionado = false
        a.decisao?.let { handler.removeCallbacks(it) }
        if (a.segurando) {
            a.segurando = false
            redisparar()
        } else {
            tocar(a)
        }
    }

    private fun tocar(a: Alvo) {
        a.tocando = true
        val espera = maxOf(0L, 80L - (SystemClock.uptimeMillis() - a.inicio))
        handler.postDelayed({
            val p = Path().apply { moveTo(a.cx, a.cy) }
            val g = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(p, 0, 50))
                .build()
            geracao++
            val minha = geracao
            gestoAtivo = true
            val ok = dispatchGesture(g, criarCallback(minha, a), null)
            if (!ok) {
                a.tocando = false
                gestoAtivo = false
                restaurarTodos()
            }
        }, espera)
    }

    private fun redisparar() {
        val seguradas = alvos.filter { it.segurando }
        geracao++
        val minha = geracao
        if (seguradas.isEmpty()) {
            if (gestoAtivo) liberar(minha) else restaurarTodos()
            return
        }
        val b = GestureDescription.Builder()
        for (a in seguradas) {
            val p = Path().apply { moveTo(a.cx, a.cy) }
            b.addStroke(GestureDescription.StrokeDescription(p, 0, 30000))
        }
        gestoAtivo = true
        val ok = dispatchGesture(b.build(), criarCallback(minha, null), null)
        if (!ok) {
            gestoAtivo = false
            restaurarTodos()
        }
    }

    // cancela o toque longo tocando na janelinha invisível
    private fun liberar(id: Int) {
        val r = ralo
        if (r == null) {
            gestoAtivo = false
            return
        }
        val pos = IntArray(2)
        r.getLocationOnScreen(pos)
        val p = Path().apply {
            moveTo(pos[0] + r.width / 2f, pos[1] + r.height / 2f)
        }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, 20))
            .build()
        val ok = dispatchGesture(g, criarCallback(id, null), null)
        if (!ok) {
            gestoAtivo = false
            restaurarTodos()
        }
    }

    private fun criarCallback(id: Int, a: Alvo?): GestureResultCallback {
        return object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                a?.tocando = false
                fim(id, true)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                a?.tocando = false
                fim(id, false)
            }
        }
    }

    private fun fim(id: Int, concluido: Boolean) {
        if (id != geracao) return
        gestoAtivo = false
        restaurarTodos()
        if (concluido && alvos.any { it.segurando }) redisparar()
    }
}
