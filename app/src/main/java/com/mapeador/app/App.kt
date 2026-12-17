package com.mapeador.app

import android.app.Application
import android.content.Context
import java.io.PrintWriter
import java.io.StringWriter

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val padrao = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val sw = StringWriter()
                e.printStackTrace(PrintWriter(sw))
                getSharedPreferences("erros", Context.MODE_PRIVATE)
                    .edit()
                    .putString("ultimo", sw.toString())
                    .commit()
            } catch (x: Exception) {
            }
            padrao?.uncaughtException(t, e)
        }
    }
}
