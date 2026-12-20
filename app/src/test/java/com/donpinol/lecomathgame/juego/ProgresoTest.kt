package com.donpinol.lecomathgame.juego

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgresoTest {
    @Test
    fun leeElFormatoDeLaVersionHtml() {
        // Así lo guardaba JSON.stringify en la versión 1.0.1
        val p = Progreso.deJson("""{"max":7,"stars":{"1":3,"2":2,"6":1},"rec":{"1":980,"2":1450}}""")!!
        assertEquals(7, p.max)
        assertEquals(mapOf(1 to 3, 2 to 2, 6 to 1), p.estrellas)
        assertEquals(mapOf(1 to 980, 2 to 1450), p.records)
    }

    @Test
    fun idaYVuelta() {
        val p = Progreso(12, mapOf(1 to 3, 11 to 2), mapOf(1 to 500))
        assertEquals(p, Progreso.deJson(p.aJson()))
    }

    @Test
    fun descartaDatosRaros() {
        assertNull(Progreso.deJson(null))
        assertNull(Progreso.deJson(""))
        assertNull(Progreso.deJson("no es json"))
        assertNull(Progreso.deJson("""{"max":0}"""))
        val p = Progreso.deJson("""{"max":500,"stars":{"1":9,"x":2,"101":3},"rec":{}}""")!!
        assertEquals(100, p.max)
        assertEquals(mapOf(1 to 3), p.estrellas)
    }

    @Test
    fun unirSeQuedaConLoMejor() {
        val a = Progreso(5, mapOf(1 to 3, 2 to 1), mapOf(1 to 100))
        val b = Progreso(3, mapOf(2 to 2), mapOf(1 to 300, 2 to 50))
        assertEquals(Progreso(5, mapOf(1 to 3, 2 to 2), mapOf(1 to 300, 2 to 50)), a.unir(b))
    }
}
