package com.donpinol.lecomathgame.juego

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ReglasTest {
    // Valores calculados con la función levelCfg() original de la versión HTML (movimientos, meta, tipo, piezas).
    private val referenciaHtml = "22,10,5,5;22,10,5,5;22,10,5,5;22,11,5,5;22,11,5,5;22,9,1,5;22,11,5,5;22,11,5,5;22,10,5,5;23,12,5,5;23,12,5,5;23,11,2,5;23,13,5,5;23,13,5,5;23,11,0,5;23,13,5,6;23,14,5,6;23,12,3,6;23,14,5,6;24,15,5,6;24,13,1,6;24,15,5,6;24,16,5,6;24,13,4,6;24,16,5,6;24,16,5,6;24,14,2,6;24,17,5,6;24,17,5,6;25,15,0,6;25,18,5,6;25,18,5,6;25,16,3,6;25,19,5,6;25,19,5,6;25,16,1,6;25,19,5,6;25,20,5,6;25,17,4,6;26,21,5,6;26,21,5,6;26,18,2,6;26,22,5,6;26,22,5,6;26,19,0,6;26,22,5,6;26,23,5,6;26,19,3,6;26,23,5,6;27,24,5,6;27,21,1,6;27,25,5,6;27,25,5,6;27,21,4,6;27,25,5,6;27,26,5,6;27,22,2,6;27,26,5,6;27,26,5,6;28,23,0,6;28,28,5,6;28,28,5,6;28,24,3,6;28,29,5,6;28,29,5,6;28,25,1,6;28,29,5,6;28,30,5,6;28,25,4,6;29,31,5,6;29,32,5,6;29,27,2,6;29,32,5,6;29,32,5,6;29,28,0,6;29,33,5,6;29,33,5,6;29,28,3,6;29,34,5,6;30,35,5,6;30,30,1,6;30,36,5,6;30,36,5,6;30,31,4,6;30,36,5,6;30,37,5,6;30,31,2,6;30,37,5,6;30,38,5,6;31,33,0,6;31,39,5,6;31,40,5,6;31,34,3,6;31,40,5,6;31,40,5,6;31,35,1,6;31,41,5,6;31,41,5,6;31,35,4,6;32,43,5,6"

    @Test
    fun lasCienJornadasSonIgualesALaVersionHtml() {
        val filas = referenciaHtml.split(";")
        assertEquals(100, filas.size)
        filas.forEachIndexed { i, f ->
            val (mv, meta, tipo, piezas) = f.split(",").map { it.toInt() }
            val c = configJornada(i + 1)
            assertEquals("jornada ${i + 1}", mv, c.movimientos)
            assertEquals("jornada ${i + 1}", meta, c.meta)
            assertEquals("jornada ${i + 1}", tipo, c.tipo)
            assertEquals("jornada ${i + 1}", piezas, c.piezas.size)
        }
    }

    @Test
    fun estrellasSegunMovimientosSobrantes() {
        assertEquals(3, estrellas(7, 22))  // 31 %
        assertEquals(2, estrellas(6, 22))  // 27 %
        assertEquals(2, estrellas(3, 22))  // 13,6 %
        assertEquals(1, estrellas(2, 22))  // 9 %
        assertEquals(1, estrellas(0, 22))
        assertEquals(1, estrellas(-3, 22))
    }

    /** Arma un tablero a partir de texto: una letra por pieza (0-5). */
    private fun tablero(vararg filas: String): Tablero {
        val t = Tablero(Random(7))
        filas.forEachIndexed { r, f -> f.forEachIndexed { c, ch -> t.g[r][c] = Pieza(ch.digitToInt(), c.toFloat(), r.toFloat()) } }
        return t
    }

    private val sinLineas = arrayOf(
        "01230123", "12301230", "23012301", "30123012",
        "01230123", "12301230", "23012301", "30123012",
    )

    @Test
    fun detectaLineasHorizontalesYVerticales() {
        val f = sinLineas.copyOf()
        assertTrue(tablero(*f).lineas().isEmpty())
        f[0] = "55530123"
        val t = tablero(*f)
        assertEquals(listOf(listOf(0 to 0, 0 to 1, 0 to 2)), t.lineas())
        f[0] = "40230123"; f[1] = "42301230"; f[2] = "43012301"; f[3] = "40123012"
        val t2 = tablero(*f)
        assertEquals(listOf(listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0)), t2.lineas())
    }

    @Test
    fun cuatroEnLineaDejaEspecialEnLaPiezaMovida() {
        val f = sinLineas.copyOf()
        f[0] = "55550123"
        val t = tablero(*f)
        val l = t.calcularLimpieza(t.lineas(), listOf(1 to 1, 0 to 1))
        assertEquals(setOf(clave(0, 1)), l.especiales)
        assertEquals(setOf(clave(0, 0), clave(0, 2), clave(0, 3)), l.quitar)
        // sin pieza movida, queda la del medio (índice 2)
        val l2 = t.calcularLimpieza(t.lineas(), null)
        assertEquals(setOf(clave(0, 2)), l2.especiales)
    }

    @Test
    fun especialExplotaYSeLlevaLasVecinas() {
        val f = sinLineas.copyOf()
        f[3] = "55530123"
        val t = tablero(*f)
        t.g[3][1]!!.sp = true
        val l = t.calcularLimpieza(t.lineas(), null)
        assertEquals(setOf(clave(3, 1)), l.explotadas)
        // la línea (3) + las vecinas de (3,1) que no estaban: 2,0 2,1 2,2 4,0 4,1 4,2
        assertEquals(9, l.quitar.size)
        assertEquals((9 * 10 + 1 * 20) * 2, t.puntos(l, 2))
    }

    @Test
    fun caerRellenaSinHuecos() {
        val t = tablero(*sinLineas)
        t.g[7][0] = null; t.g[3][0] = null; t.g[0][5] = null
        t.caer(listOf(0, 1, 2, 3, 5))
        for (r in 0 until N) for (c in 0 until N) assertNotNull(t.g[r][c])
        assertEquals(-2f, t.g[0][0]!!.y) // las nuevas empiezan arriba del tablero
    }

    @Test
    fun tableroNuevoSinLineasYConJugada() {
        repeat(200) { s ->
            val t = Tablero(Random(s))
            t.llenar(configJornada(1 + s % 100).piezas)
            assertTrue(t.lineas().isEmpty())
            assertTrue(t.hayJugada())
        }
    }

    @Test
    fun hayJugadaDetectaTableroBloqueado() {
        val bloqueado = tablero(
            "01230123", "23012301", "01230123", "23012301",
            "01230123", "23012301", "01230123", "23012301",
        )
        assertFalse(bloqueado.hayJugada())
    }
}
