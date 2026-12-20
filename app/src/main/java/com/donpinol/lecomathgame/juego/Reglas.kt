package com.donpinol.lecomathgame.juego

import kotlin.math.max
import kotlin.random.Random

/*
 * Reglas del juego, sin nada de Android: se pueden probar en la computadora.
 * Son las mismas de la versión 1.0.1 (HTML), pasadas tal cual a Kotlin.
 */

const val N = 8                 // tablero de 8 x 8
const val TIPOS = 6
const val ZANCUDO = 5
const val JORNADAS = 100

val NOMBRES = listOf("Camionetas", "Máquinas", "Cronómetros", "Nubes", "Bidones", "Zancudos")

data class ConfigJornada(val movimientos: Int, val meta: Int, val tipo: Int, val piezas: List<Int>)

fun configJornada(n: Int): ConfigJornada {
    val mv = 22 + n / 10
    val ratio = .45 + .9 * (n - 1) / 99.0
    val pool = if (n <= 15) listOf(0, 1, 2, 3, 5) else listOf(0, 1, 2, 3, 4, 5)
    var tipo = ZANCUDO
    var mult = 1.0
    if (n >= 6 && n % 3 == 0) {
        tipo = listOf(0, 1, 2, 3, 4)[n % 5]; mult = .85
    }
    if (tipo !in pool) tipo = ZANCUDO
    return ConfigJornada(mv, max(8, Math.round(mv * ratio * mult).toInt()), tipo, pool)
}

/** Estrellas según los movimientos que sobraron: 30 % o más = 3, 10 % o más = 2, si no 1. */
fun estrellas(sobrantes: Int, total: Int): Int {
    val left = max(sobrantes, 0).toDouble() / total
    return if (left >= .3) 3 else if (left >= .1) 2 else 1
}

/** Una pieza del tablero. x, y y s son para la animación (posición dibujada y tamaño). */
class Pieza(var t: Int, var x: Float, var y: Float) {
    var sp = false   // pieza especial (halo dorado): explota alrededor al usarla
    var s = 1f
}

typealias Celda = Pair<Int, Int> // (fila, columna)

data class Limpieza(val quitar: Set<Int>, val especiales: Set<Int>, val explotadas: Set<Int>)

fun clave(r: Int, c: Int) = r * N + c

class Tablero(private val rnd: Random = Random.Default) {
    val g: Array<Array<Pieza?>> = Array(N) { arrayOfNulls<Pieza>(N) }

    operator fun get(r: Int, c: Int) = g[r][c]

    /** Líneas de 3 o más iguales, horizontales y verticales. */
    fun lineas(): List<List<Celda>> {
        val out = mutableListOf<List<Celda>>()
        for (r in 0 until N) {
            var c = 0
            while (c < N) {
                val p = g[r][c]
                if (p == null) { c++; continue }
                var e = c + 1
                while (e < N && g[r][e]?.t == p.t) e++
                if (e - c >= 3) out.add((c until e).map { r to it })
                c = e
            }
        }
        for (c in 0 until N) {
            var r = 0
            while (r < N) {
                val p = g[r][c]
                if (p == null) { r++; continue }
                var e = r + 1
                while (e < N && g[e][c]?.t == p.t) e++
                if (e - r >= 3) out.add((r until e).map { it to c })
                r = e
            }
        }
        return out
    }

    fun intercambiar(a: Celda, b: Celda) {
        val t = g[a.first][a.second]
        g[a.first][a.second] = g[b.first][b.second]
        g[b.first][b.second] = t
    }

    fun hayJugada(): Boolean {
        for (r in 0 until N) for (c in 0 until N) {
            for ((dr, dc) in listOf(0 to 1, 1 to 0)) {
                val r2 = r + dr
                val c2 = c + dc
                if (r2 >= N || c2 >= N) continue
                intercambiar(r to c, r2 to c2)
                val ok = lineas().isNotEmpty()
                intercambiar(r to c, r2 to c2)
                if (ok) return true
            }
        }
        return false
    }

    /** Tablero nuevo sin líneas hechas y con al menos una jugada. Las piezas empiezan arriba y caen. */
    fun llenar(pool: List<Int>) {
        do {
            for (r in 0 until N) for (c in 0 until N) {
                var t: Int
                do {
                    t = pool[rnd.nextInt(pool.size)]
                } while ((c >= 2 && g[r][c - 1]!!.t == t && g[r][c - 2]!!.t == t) ||
                    (r >= 2 && g[r - 1][c]!!.t == t && g[r - 2][c]!!.t == t))
                g[r][c] = Pieza(t, c.toFloat(), (r - N - 1).toFloat())
            }
        } while (!hayJugada())
    }

    /** Revuelve las piezas hasta que no haya líneas hechas y sí haya jugada (máx. 60 intentos). */
    fun revolver() {
        for (i in 0 until 60) {
            val all = mutableListOf<Pieza?>()
            g.forEach { row -> row.forEach { all.add(it) } }
            for (k in all.size - 1 downTo 1) {
                val j = rnd.nextInt(k + 1)
                val tmp = all[k]; all[k] = all[j]; all[j] = tmp
            }
            var k = 0
            for (r in 0 until N) for (c in 0 until N) g[r][c] = all[k++]
            if (lineas().isEmpty() && hayJugada()) break
        }
    }

    /**
     * Qué se quita en un paso de la cascada.
     * Con 4 o más en línea queda una pieza especial (la que se movió, si está en la línea; si no, la del medio).
     * Una especial que se quita explota y se lleva las 8 vecinas (y en cadena, si alguna es especial).
     */
    fun calcularLimpieza(lineas: List<List<Celda>>, movidas: List<Celda>?): Limpieza {
        val quitar = LinkedHashSet<Int>()
        val quedan = LinkedHashSet<Int>()
        lineas.forEach { run -> run.forEach { (r, c) -> quitar.add(clave(r, c)) } }
        lineas.forEach { run ->
            if (run.size < 4) return@forEach
            var pick = run[run.size / 2]
            if (movidas != null) for (s in movidas) {
                if (run.any { it == s }) { pick = s; break }
            }
            quedan.add(clave(pick.first, pick.second))
        }
        quitar.removeAll(quedan)
        val explotadas = LinkedHashSet<Int>()
        var cambio = true
        while (cambio) {
            cambio = false
            for (k in quitar.toList()) {
                val r = k / N
                val c = k % N
                val p = g[r][c]
                if (p != null && p.sp && k !in explotadas) {
                    explotadas.add(k)
                    for (dr in -1..1) for (dc in -1..1) {
                        val r2 = r + dr
                        val c2 = c + dc
                        if (r2 < 0 || c2 < 0 || r2 >= N || c2 >= N) continue
                        val kk = clave(r2, c2)
                        if (kk !in quitar && kk !in quedan && g[r2][c2] != null) { quitar.add(kk); cambio = true }
                    }
                }
            }
        }
        return Limpieza(quitar, quedan, explotadas)
    }

    /** Puntos de un paso: 10 por pieza y 20 extra por explosión, multiplicado por el número de combo. */
    fun puntos(l: Limpieza, combo: Int) = (l.quitar.size * 10 + l.explotadas.size * 20) * combo

    /** Las piezas caen y se rellenan los huecos desde arriba. */
    fun caer(pool: List<Int>) {
        for (c in 0 until N) {
            var w = N - 1
            for (r in N - 1 downTo 0) if (g[r][c] != null) {
                if (w != r) { g[w][c] = g[r][c]; g[r][c] = null }
                w--
            }
            var k = 0
            for (r in w downTo 0) g[r][c] = Pieza(pool[rnd.nextInt(pool.size)], c.toFloat(), (-(++k)).toFloat())
        }
    }
}
