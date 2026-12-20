package com.donpinol.lecomatch

// La actividad conserva el nombre de la versión anterior (com.donpinol.lecomatch.MainActivity)
// para que el ícono que ya está en la pantalla de inicio siga funcionando después de actualizar.

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.donpinol.lecomathgame.Almacen
import com.donpinol.lecomathgame.Juego
import com.donpinol.lecomathgame.Migracion
import com.donpinol.lecomathgame.Pantalla
import com.donpinol.lecomathgame.Sonido
import com.donpinol.lecomathgame.ui.PantallaJuego
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val fondo = Color.parseColor("#0A1730")
        enableEdgeToEdge(SystemBarStyle.dark(fondo), SystemBarStyle.dark(fondo))
        super.onCreate(savedInstanceState)
        val almacen = Almacen(this)
        val sonido = Sonido(this)

        setContent {
            val scope = rememberCoroutineScope()
            val juego = remember { Juego(scope, almacen, sonido) }

            LaunchedEffect(Unit) {
                withContext(Dispatchers.Default) { runCatching { sonido.preparar() } }
            }
            LaunchedEffect(Unit) {
                if (Migracion.hacePalta(this@MainActivity, almacen)) {
                    Migracion.ejecutar(this@MainActivity) { _, _ ->
                        juego.avanceCargado(almacen.progreso, almacen.silencio)
                    }
                } else {
                    juego.avanceCargado(almacen.progreso, almacen.silencio)
                }
            }
            DisposableEffect(Unit) { onDispose { sonido.liberar() } }

            BackHandler(enabled = juego.pantalla != Pantalla.MENU) { juego.atras() }
            PantallaJuego(juego)
        }
    }
}
