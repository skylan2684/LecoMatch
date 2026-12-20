package com.donpinol.lecomathgame

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import com.donpinol.lecomathgame.juego.Celda
import com.donpinol.lecomathgame.juego.JORNADAS
import com.donpinol.lecomathgame.juego.N
import com.donpinol.lecomathgame.juego.NOMBRES
import com.donpinol.lecomathgame.juego.Pieza
import com.donpinol.lecomathgame.juego.Progreso
import com.donpinol.lecomathgame.juego.Tablero
import com.donpinol.lecomathgame.juego.ZANCUDO
import com.donpinol.lecomathgame.juego.configJornada
import com.donpinol.lecomathgame.juego.estrellas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

enum class Pantalla { MENU, ELEGIR, JUGANDO, GANO, PERDIO }

/** Pieza que se va (se achica y se desvanece). */
class Efecto(val t: Int, val x: Float, val y: Float, val sp: Boolean) { var vida = 0f }

/** Chispa de colores. Coordenadas en píxeles del tablero. */
class Chispa(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Int) { var vida = 1f }

/** Texto flotante (+puntos, combo, "Jornada N"). Coordenadas en fracción del tablero (0..1). */
class Aviso(val texto: String, val x: Float, var y: Float, val color: Long) { var vida = 1f }

/** Datos de la pantalla de fin de jornada. */
data class Resultado(val estrellas: Int, val sobrantes: Int, val bonus: Int, val puntos: Int, val viernes: Boolean, val ultima: Boolean, val faltan: Int)

/**
 * El juego en marcha: estado, animaciones y jugadas. Es la misma lógica de la versión HTML.
 * Necesita un CoroutineScope con reloj de cuadros (rememberCoroutineScope de Compose).
 */
class Juego(private val scope: CoroutineScope, private val almacen: Almacen, private val sonido: Sonido) {
    val tablero = Tablero()
    private val rnd = Random.Default

    var pantalla by mutableStateOf(Pantalla.MENU)
    var listo by mutableStateOf(false)          // false mientras se lee el avance de la versión anterior
    var progreso by mutableStateOf(almacen.progreso)
    var silencio by mutableStateOf(almacen.silencio)
    var jornada by mutableIntStateOf(1)
    var movimientos by mutableIntStateOf(0)
    var movimientosTotal by mutableIntStateOf(20)
    var puntos by mutableIntStateOf(0)
    var meta by mutableIntStateOf(0)
    var logrado by mutableIntStateOf(0)
    var tipoMeta by mutableIntStateOf(ZANCUDO)
    var resultado by mutableStateOf<Resultado?>(null)
    /** Cambia en cada cuadro para que el tablero se vuelva a dibujar. */
    var cuadro by mutableLongStateOf(0L)

    var sel: Celda? = null
    val efectos = mutableListOf<Efecto>()
    val chispas = mutableListOf<Chispa>()
    val avisos = mutableListOf<Aviso>()

    private var pool = listOf(0, 1, 2, 3, 4, 5)
    private var ocupado = true
    private var jugada: Job? = null
    private var tam = 400f // lado del tablero en píxeles
    private val celda get() = tam / N
    private var abajo: Pair<Celda, Offset>? = null

    init {
        sonido.silencio = silencio
        jornada = progreso.max
        cargarConfig(jornada)
        tablero.llenar(pool)
    }

    val nombreMeta get() = NOMBRES[tipoMeta] + if (tipoMeta == ZANCUDO) " eliminados" else " juntadas"
    val record get() = max(puntos, progreso.records[jornada] ?: 0)

    fun avanceCargado(p: Progreso, mute: Boolean) {
        progreso = p
        silencio = mute
        sonido.silencio = mute
        if (pantalla == Pantalla.MENU) {
            jornada = p.max
            cargarConfig(jornada)
        }
        listo = true
    }

    fun alternarSonido() {
        silencio = !silencio
        sonido.silencio = silencio
        almacen.silencio = silencio
        sonido.seleccionar()
    }

    fun seleccionarSonido() = sonido.seleccionar()

    fun tamTablero(px: Float) { if (px > 0) tam = px }

    private fun cargarConfig(n: Int) {
        val cfg = configJornada(n)
        movimientos = cfg.movimientos
        movimientosTotal = cfg.movimientos
        meta = cfg.meta
        tipoMeta = cfg.tipo
        pool = cfg.piezas
    }

    // ---------- pantallas ----------

    fun irMenu() {
        jugada?.cancel(); jugada = null
        sel = null; abajo = null
        ocupado = true
        pantalla = Pantalla.MENU
    }

    fun irElegir() {
        jugada?.cancel(); jugada = null
        sel = null; abajo = null
        ocupado = true
        pantalla = Pantalla.ELEGIR
    }

    /** Botón atrás del teléfono. Devuelve false si debe cerrar el juego. */
    fun atras(): Boolean {
        return when (pantalla) {
            Pantalla.MENU -> false
            Pantalla.JUGANDO, Pantalla.ELEGIR -> { irMenu(); true }
            Pantalla.GANO, Pantalla.PERDIO -> { irElegir(); true }
        }
    }

    fun empezar(n: Int) {
        jugada?.cancel(); jugada = null
        sonido.seleccionar()
        jornada = n
        cargarConfig(n)
        puntos = 0; logrado = 0; sel = null; abajo = null
        efectos.clear(); chispas.clear(); avisos.clear()
        resultado = null
        tablero.llenar(pool)
        pantalla = Pantalla.JUGANDO
        ocupado = true
        aviso("Jornada $n", .5f, .5f, 0xFFFFFFFF)
        jugada = scope.launch {
            asentar()
            ocupado = false
        }
    }

    // ---------- entrada ----------

    private fun celdaEn(p: Offset): Celda {
        val r = (p.y / tam * N).toInt().coerceIn(0, N - 1)
        val c = (p.x / tam * N).toInt().coerceIn(0, N - 1)
        return r to c
    }

    private fun vecinas(a: Celda, b: Celda) = abs(a.first - b.first) + abs(a.second - b.second) == 1

    fun tocar(pos: Offset) {
        if (ocupado || pantalla != Pantalla.JUGANDO) return
        val p = celdaEn(pos)
        val s = sel
        if (s == null || !vecinas(s, p)) sonido.seleccionar()
        if (s != null && vecinas(s, p)) { abajo = null; intentar(s, p); return }
        sel = if (s != null && s == p) null else p
        abajo = p to pos
    }

    fun arrastrar(pos: Offset) {
        val d = abajo ?: return
        if (ocupado || pantalla != Pantalla.JUGANDO) return
        val dx = pos.x - d.second.x
        val dy = pos.y - d.second.y
        if (max(abs(dx), abs(dy)) < celda * .35f) return
        val a = d.first
        abajo = null
        val b = if (abs(dx) > abs(dy)) a.first to a.second + sign(dx).toInt() else a.first + sign(dy).toInt() to a.second
        if (b.first < 0 || b.second < 0 || b.first >= N || b.second >= N) return
        intentar(a, b)
    }

    fun soltar() { abajo = null }

    // ---------- jugadas ----------

    private fun intentar(a: Celda, b: Celda) {
        ocupado = true
        sel = null
        jugada = scope.launch {
            tablero.intercambiar(a, b); sonido.cambiar(); asentar()
            if (tablero.lineas().isEmpty()) {
                sonido.mal(); tablero.intercambiar(a, b); asentar(); ocupado = false; return@launch
            }
            movimientos--
            resolver(listOf(a, b))
            if (!tablero.hayJugada()) revolver()
            ocupado = false
            revisarFin()
        }
    }

    private suspend fun revolver() {
        aviso("Mezclando", .5f, .5f, 0xFFFFFFFF); sonido.revolver()
        tablero.revolver()
        asentar()
        if (tablero.lineas().isNotEmpty()) resolver(null)
    }

    private suspend fun resolver(movidas: List<Celda>?) {
        var combo = 0
        while (true) {
            val ls = tablero.lineas()
            if (ls.isEmpty()) break
            combo++
            val l = tablero.calcularLimpieza(ls, movidas)
            var zancudos = 0
            var sx = 0f
            var sy = 0f
            l.quitar.forEach { k ->
                val r = k / N
                val c = k % N
                val p = tablero.g[r][c] ?: return@forEach
                if (p.t == tipoMeta) zancudos++
                sx += c; sy += r
                efectos.add(Efecto(p.t, p.x, p.y, p.sp))
                repeat(4) { i ->
                    val ang = rnd.nextFloat() * 6.283f
                    val v = 40f + rnd.nextFloat() * 120f
                    val esc = celda / 50f
                    chispas.add(
                        Chispa(
                            (p.x + .5f) * celda, (p.y + .5f) * celda,
                            cos(ang) * v * esc, (sin(ang) * v - 30f) * esc,
                            if (i % 2 == 1) 0xFFFFFFFF.toInt() else Dibujo.COLORES[p.t].toInt()
                        )
                    )
                }
                tablero.g[r][c] = null
            }
            l.especiales.forEach { k -> tablero.g[k / N][k % N]?.let { it.sp = true; it.s = 1.4f } }
            val gana = tablero.puntos(l, combo)
            puntos += gana
            logrado += zancudos
            val cnt = max(l.quitar.size, 1)
            aviso("+$gana", (sx / cnt + .5f) / N, (sy / cnt + .5f) / N, 0xFFFFFFFF)
            if (combo > 1) aviso("¡Combo x$combo!", .5f, .1f, 0xFFFFD45A)
            sonido.combinar(combo)
            if (zancudos > 0) sonido.zancudo()
            if (l.especiales.isNotEmpty()) sonido.especial()
            if (l.explotadas.isNotEmpty()) sonido.explosion()
            delay(210)
            tablero.caer(pool)
            asentar()
        }
    }

    private fun revisarFin() {
        if (logrado >= meta) {
            pantalla = Pantalla.GANO
            ocupado = true
            val sobr = max(movimientos, 0)
            val bonus = sobr * 20
            puntos += bonus
            val st = estrellas(sobr, movimientosTotal)
            val p = progreso
            val est = p.estrellas.toMutableMap()
            val rec = p.records.toMutableMap()
            if (st > (est[jornada] ?: 0)) est[jornada] = st
            if (puntos > (rec[jornada] ?: 0)) rec[jornada] = puntos
            val nuevoMax = if (jornada == p.max && jornada < JORNADAS) jornada + 1 else p.max
            progreso = Progreso(nuevoMax, est, rec)
            almacen.progreso = progreso
            sonido.ganar()
            val res = Resultado(st, sobr, bonus, puntos, jornada % 5 == 0, jornada >= JORNADAS, 0)
            jugada = scope.launch { delay(450); resultado = res }
        } else if (movimientos <= 0) {
            pantalla = Pantalla.PERDIO
            ocupado = true
            sonido.perder()
            val res = Resultado(0, 0, 0, puntos, false, false, meta - logrado)
            jugada = scope.launch { delay(450); resultado = res }
        }
    }

    // ---------- animación ----------

    private fun aviso(t: String, x: Float, y: Float, color: Long) { avisos.add(Aviso(t, x, y, color)) }

    private fun todoQuieto(): Boolean {
        for (r in 0 until N) for (c in 0 until N) {
            val p = tablero.g[r][c] ?: continue
            if (abs(p.x - c) > .002f || abs(p.y - r) > .002f) return false
        }
        return true
    }

    private suspend fun asentar() {
        while (!todoQuieto()) withFrameNanos { }
    }

    /** Avanza la animación dt segundos (máx. 0,05). Mismas velocidades que la versión HTML. */
    fun avanzar(dtIn: Float) {
        val dt = min(.05f, dtIn)
        for (r in 0 until N) for (c in 0 until N) {
            val p: Pieza = tablero.g[r][c] ?: continue
            val dx = c - p.x
            val dy = r - p.y
            if (abs(dx) > .002f) { val st = max(abs(dx) * dt * 14, dt * 5); p.x += sign(dx) * min(abs(dx), st) } else p.x = c.toFloat()
            if (abs(dy) > .002f) { val st = max(abs(dy) * dt * 9, dt * 10); p.y += sign(dy) * min(abs(dy), st) } else p.y = r.toFloat()
            p.s += (1 - p.s) * min(1f, dt * 9)
        }
        efectos.forEach { it.vida += dt / .2f }; efectos.removeAll { it.vida >= 1 }
        val g = 260f * celda / 50f
        chispas.forEach { it.x += it.vx * dt; it.y += it.vy * dt; it.vy += g * dt; it.vida -= dt * 2.2f }
        chispas.removeAll { it.vida <= 0 }
        avisos.forEach { it.y -= 28f / 400f * dt; it.vida -= dt * .9f }; avisos.removeAll { it.vida <= 0 }
        cuadro++
    }
}
