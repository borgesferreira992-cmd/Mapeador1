package com.mapeador.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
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

        layout.addView(titulo)

        layout.addView(botao("1. Ativar acessibilidade") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })

        layout.addView(botao("2. Mostrar/ocultar alvos") {
            comServico { it.alternar() }
        })

        layout.addView(botao("3. Adicionar alvo") {
            comServico { it.adicionarAlvo() }
        })

        layout.addView(botao("4. Remover último alvo") {
            comServico { it.removerUltimo() }
        })

        setContentView(layout)
    }

    private fun botao(texto: String, acao: () -> Unit): Button {
        return Button(this).apply {
            text = texto
            setOnClickListener { acao() }
        }
    }

    private fun comServico(acao: (TouchService) -> Unit) {
        val servico = TouchService.instance
        if (servico == null) {
            Toast.makeText(
                this,
                "Ative a acessibilidade primeiro",
                Toast.LENGTH_LONG
            ).show()
        } else {
            acao(servico)
        }
    }
}
