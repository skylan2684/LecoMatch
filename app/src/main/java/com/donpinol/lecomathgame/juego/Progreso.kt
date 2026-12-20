package com.donpinol.lecomathgame.juego

import org.json.JSONObject

/**
 * Avance del jugador. Se guarda con el mismo formato JSON que usaba la versión HTML
 * ({"max":5,"stars":{"1":3},"rec":{"1":1200}}), así el avance viejo se lee igual.
 */
data class Progreso(
    val max: Int = 1,
    val estrellas: Map<Int, Int> = emptyMap(),
    val records: Map<Int, Int> = emptyMap(),
) {
    fun aJson(): String {
        val o = JSONObject()
        o.put("max", max)
        o.put("stars", JSONObject().apply { estrellas.toSortedMap().forEach { (k, v) -> put(k.toString(), v) } })
        o.put("rec", JSONObject().apply { records.toSortedMap().forEach { (k, v) -> put(k.toString(), v) } })
        return o.toString()
    }

    /** Junta dos avances quedándose con lo mejor de cada uno. */
    fun unir(otro: Progreso) = Progreso(
        max = maxOf(max, otro.max),
        estrellas = (estrellas.keys + otro.estrellas.keys).associateWith { maxOf(estrellas[it] ?: 0, otro.estrellas[it] ?: 0) },
        records = (records.keys + otro.records.keys).associateWith { maxOf(records[it] ?: 0, otro.records[it] ?: 0) },
    )

    companion object {
        /** Lee el JSON; si está dañado o vacío devuelve null. Descarta valores fuera de rango. */
        fun deJson(s: String?): Progreso? {
            if (s.isNullOrBlank()) return null
            return try {
                val o = JSONObject(s)
                val max = o.optDouble("max", Double.NaN)
                if (max.isNaN() || max < 1) return null
                fun mapa(nombre: String, tope: Int): Map<Int, Int> {
                    val m = o.optJSONObject(nombre) ?: return emptyMap()
                    val out = sortedMapOf<Int, Int>()
                    m.keys().forEach { k ->
                        val n = k.toIntOrNull() ?: return@forEach
                        val v = m.optDouble(k, Double.NaN)
                        if (n in 1..JORNADAS && !v.isNaN() && v > 0) out[n] = minOf(v.toInt(), tope)
                    }
                    return out
                }
                Progreso(
                    max = max.toInt().coerceIn(1, JORNADAS),
                    estrellas = mapa("stars", 3),
                    records = mapa("rec", Int.MAX_VALUE),
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}
