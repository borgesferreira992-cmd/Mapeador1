package com.mapeador.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import kotlin.math.abs

class TouchService : AccessibilityService() {

    companion object {
        var instance: TouchService? = null
    }

    private var wm: WindowManager? = null
    private var gatilho: TextView? = null
    private var alvo: TextView? = null
    private var alvoParams: WindowManager.LayoutParams? = null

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

    fun alternar() {
        if (alvo == null) mostrar() else esconder()
    }

    private fun mostrar() {
        val m = resources.displayMetrics
        val (viewAlvo, paramsAlvo) = criarBolinha(
            "◎", Color.parseColor("#E53935"),
            m.widthPixels / 2, m.heightPixels / 2, null
        )
        val (viewGatilho, _) = criarBolinha(
            "▶", Color.parseColor("#1E88E5"),
            40, m.heightPixels / 2, { disparar() }
        )
        alvo = viewAlvo
        alvoParams = paramsAlvo
        gatilho = viewGatilho
    }

    private fun esconder() {
        try {
            alvo?.let { wm?.removeView(it) }
            gatilho?.let { wm?.removeView(it) }
        } catch (e: Exception) {
        }
        alvo = null
        gatilho = null
        alvoParams = null
    }

    private fun criarBolinha(
        texto: String,
        cor: Int,
        x: Int,
        y: Int,
        aoTocar: (() -> Unit)?
    ): Pair<TextView, WindowManager.LayoutParams> {
        val tamanho = (64 * resources.displayMetrics.density).toInt()

        val view = TextView(this).apply {
            text = texto
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
            alpha = 0.85f
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(cor)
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
                    if (!moveu) aoTocar?.invoke()
                    true
                }
                else -> false
            }
        }

        wm?.addView(view, params)
        return Pair(view, params)
    }

    private fun disparar() {
        val a = alvo ?: return
        val ap = alvoParams ?: return

        val pos = IntArray(2)
        a.getLocationOnScreen(pos)
        val cx = pos[0] + a.width / 2f
        val cy = pos[1] + a.height / 2f

        // deixa o alvo "transparente" ao toque pra o toque passar por ele
        ap.flags = ap.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        wm?.updateViewLayout(a, ap)

        Handler(Looper.getMainLooper()).postDelayed({
            val ok = dispatchGesture(
                gestoDeToque(cx, cy),
                object : GestureResultCallback() {
                    override fun onCompleted(g: GestureDescription?) {
                        restaurarAlvo()
                    }

                    override fun onCancelled(g: GestureDescription?) {
                        restaurarAlvo()
                    }
                },
                null
            )
            if (!ok) restaurarAlvo()
        }, 80)
    }

    private fun restaurarAlvo() {
        try {
            val a = alvo ?: return
            val ap = alvoParams ?: return
            ap.flags = ap.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            wm?.updateViewLayout(a, ap)
        } catch (e: Exception) {
        }
    }

    private fun gestoDeToque(x: Float, y: Float): GestureDescription {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 50)
        return GestureDescription.Builder().addStroke(stroke).build()
    }

    fun tap(x: Float, y: Float) {
        dispatchGesture(gestoDeToque(x, y), null, null)
    }
}package com.mapeador.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class TouchService : AccessibilityService() {

    companion object {
        var instance: TouchService? = null
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 50)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }
}
