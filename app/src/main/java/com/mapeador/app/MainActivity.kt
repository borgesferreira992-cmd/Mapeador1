package com.mapeador.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        val titulo = TextView(this).apply {
            text = "Mapeador"
            textSize = 22f
        }

        val btnAtivar = Button(this).apply {
            text = "1. Ativar acessibilidade"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnFlutuante = Button(this).apply {
            text = "2. Mostrar/ocultar botões flutuantes"
            setOnClickListener {
                val servico = TouchService.instance
                if (servico == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Ative a acessibilidade primeiro",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    servico.alternar()
                }
            }
        }

        val btnTestar = Button(this).apply {
            text = "3. Testar toque (em 5 segundos)"
            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "Vá para outra tela. Toque no centro em 5s...",
                    Toast.LENGTH_LONG
                ).show()
                Handler(Looper.getMainLooper()).postDelayed({
                    val servico = TouchService.instance
                    if (servico == null) {
                        Toast.makeText(
                            this@MainActivity,
                            "Serviço não ativado",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        val m = resources.displayMetrics
                        servico.tap(m.widthPixels / 2f, m.heightPixels / 2f)
                    }
                }, 5000)
            }
        }

        layout.addView(titulo)
        layout.addView(btnAtivar)
        layout.addView(btnFlutuante)
        layout.addView(btnTestar)
        setContentView(layout)
    }
}package com.mapeador.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        val titulo = TextView(this).apply {
            text = "Mapeador - teste de toque"
            textSize = 22f
        }

        val btnAtivar = Button(this).apply {
            text = "1. Ativar acessibilidade"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnTestar = Button(this).apply {
            text = "2. Testar toque (em 5 segundos)"
            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "Vá para outra tela. Toque no centro em 5s...",
                    Toast.LENGTH_LONG
                ).show()
                Handler(Looper.getMainLooper()).postDelayed({
                    val servico = TouchService.instance
                    if (servico == null) {
                        Toast.makeText(
                            this@MainActivity,
                            "Serviço não ativado",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        val m = resources.displayMetrics
                        servico.tap(m.widthPixels / 2f, m.heightPixels / 2f)
                    }
                }, 5000)
            }
        }

        layout.addView(titulo)
        layout.addView(btnAtivar)
        layout.addView(btnTestar)
        setContentView(layout)
    }
}
