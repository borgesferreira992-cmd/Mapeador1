package com.mapeador.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val erro = getSharedPreferences("erros", MODE_PRIVATE).getString("ultimo", null)
        if (erro != null) {
            mostrarErro(erro)
            return
        }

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

    private fun mostrarErro(erro: String) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 64, 32, 32)
        }

        val aviso = TextView(this).apply {
            text = "O app fechou por causa de um erro. Tire um print desta tela e mande pro Claude."
            textSize = 16f
        }

        val btn = botao("Limpar erro e continuar") {
            getSharedPreferences("erros", MODE_PRIVATE).edit().clear().apply()
            recreate()
        }

        val texto = TextView(this).apply {
            text = erro.lines().take(40).joinToString("\n")
            textSize = 11f
            setTextIsSelectable(true)
        }

        val rolagem = ScrollView(this).apply { addView(texto) }

        layout.addView(aviso)
        layout.addView(btn)
        layout.addView(rolagem)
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
