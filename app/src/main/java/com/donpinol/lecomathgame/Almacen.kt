package com.donpinol.lecomathgame

import android.content.Context
import com.donpinol.lecomathgame.juego.Progreso

/** Lo que el juego guarda en el teléfono: avance, sonido y si ya se pasó el avance de la versión HTML. */
class Almacen(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("lecomathgame", Context.MODE_PRIVATE)

    var progreso: Progreso
        get() = Progreso.deJson(prefs.getString("prog", null)) ?: Progreso()
        set(v) { prefs.edit().putString("prog", v.aJson()).apply() }

    val tieneProgreso: Boolean get() = prefs.contains("prog")

    var silencio: Boolean
        get() = prefs.getBoolean("mute", false)
        set(v) { prefs.edit().putBoolean("mute", v).apply() }

    var migrado: Boolean
        get() = prefs.getBoolean("migrado", false)
        set(v) { prefs.edit().putBoolean("migrado", v).apply() }

    var intentosMigracion: Int
        get() = prefs.getInt("intentosMigracion", 0)
        set(v) { prefs.edit().putInt("intentosMigracion", v).apply() }

    /** Solo para pruebas. */
    fun borrarTodo() { prefs.edit().clear().commit() }
}
