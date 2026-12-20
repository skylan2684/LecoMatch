package com.donpinol.lecomathgame

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sonidos sintetizados, sin archivos de audio: los mismos tonos de la versión HTML (Web Audio),
 * calculados una vez al abrir el juego, guardados como WAV en la caché y tocados con SoundPool.
 */
class Sonido(context: Context) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()
    private val ids = ConcurrentHashMap<String, Int>()
    private val dir = File(context.cacheDir, "sfx-v1")

    @Volatile
    var silencio = false

    /** Genera y carga los sonidos (llamar fuera del hilo principal). */
    fun preparar() {
        dir.mkdirs()
        Sintetizador.TODOS.forEach { (nombre, gen) ->
            val f = File(dir, "$nombre.wav")
            if (!f.exists() || f.length() < 100) {
                val tmp = File(dir, "$nombre.tmp")
                escribirWav(tmp, gen())
                tmp.renameTo(f)
            }
            val id = pool.load(f.absolutePath, 1)
            ids[nombre] = id
        }
    }

    fun tocar(nombre: String) {
        if (silencio) return
        val id = ids[nombre] ?: return
        pool.play(id, 1f, 1f, 1, 0, 1f)
    }

    fun seleccionar() = tocar("select")
    fun cambiar() = tocar("swap")
    fun mal() = tocar("bad")
    fun combinar(combo: Int) = tocar("match" + combo.coerceIn(1, 5))
    fun zancudo() = tocar("bug")
    fun especial() = tocar("special")
    fun explosion() = tocar("boom")
    fun ganar() = tocar("win")
    fun perder() = tocar("lose")
    fun revolver() = tocar("shuffle")

    fun liberar() = pool.release()

    private fun escribirWav(f: File, pcm: FloatArray) {
        val sr = Sintetizador.SR
        val data = ByteBuffer.allocate(pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { data.putShort((it.coerceIn(-1f, 1f) * 32000).toInt().toShort()) }
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()); h.putInt(36 + pcm.size * 2); h.put("WAVE".toByteArray())
        h.put("fmt ".toByteArray()); h.putInt(16); h.putShort(1); h.putShort(1)
        h.putInt(sr); h.putInt(sr * 2); h.putShort(2); h.putShort(16)
        h.put("data".toByteArray()); h.putInt(pcm.size * 2)
        FileOutputStream(f).use { it.write(h.array()); it.write(data.array()) }
    }
}

/** Réplica de tone() y noise() de la versión HTML. */
object Sintetizador {
    const val SR = 44100
    private val PENT = doubleArrayOf(261.6, 293.7, 329.6, 392.0, 440.0, 523.3, 587.3, 659.3, 784.0, 880.0)

    private class Mezcla(seg: Double) {
        val buf = FloatArray((seg * SR).toInt() + 1)

        fun tono(freq: Double, dur: Double, tipo: String = "sine", vol: Double = .12, delay: Double = 0.0, slide: Double = 0.0) {
            val f1 = maxOf(30.0, freq + slide)
            val i0 = (delay * SR).toInt()
            val n = ((dur + .03) * SR).toInt()
            var fase = 0.0
            for (i in 0 until n) {
                val idx = i0 + i
                if (idx >= buf.size) break
                val t = i.toDouble() / SR
                val f = if (slide != 0.0) (if (t < dur) freq * (f1 / freq).pow(t / dur) else f1) else freq
                val dt = f / SR
                fase += dt
                if (fase >= 1) fase -= 1
                val g = when {
                    t < .012 -> .0001 * (vol / .0001).pow(t / .012)
                    t < dur -> vol * (.0001 / vol).pow((t - .012) / (dur - .012))
                    else -> .0
                }
                buf[idx] += (onda(tipo, fase, dt) * g).toFloat()
            }
        }

        fun ruido(dur: Double, vol: Double = .2, delay: Double = 0.0, corte: Double = 1000.0, rnd: Random) {
            val len = (SR * dur).toInt()
            val i0 = (delay * SR).toInt()
            // filtro pasa bajos (biquad RBJ), como el BiquadFilter 'lowpass' de Web Audio
            val w0 = 2 * PI * corte / SR
            val q = .707
            val alpha = sin(w0) / (2 * q)
            val cw = cos(w0)
            val a0 = 1 + alpha
            val b0 = (1 - cw) / 2 / a0
            val b1 = (1 - cw) / a0
            val b2 = (1 - cw) / 2 / a0
            val a1 = -2 * cw / a0
            val a2 = (1 - alpha) / a0
            var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0
            for (i in 0 until len) {
                val idx = i0 + i
                if (idx >= buf.size) break
                val x = (rnd.nextDouble() * 2 - 1) * (1 - i.toDouble() / len)
                val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
                x2 = x1; x1 = x; y2 = y1; y1 = y
                buf[idx] += (y * vol).toFloat()
            }
        }

        private fun blep(t: Double, dt: Double): Double = when {
            t < dt -> { val x = t / dt; x + x - x * x - 1 }
            t > 1 - dt -> { val x = (t - 1) / dt; x * x + x + x + 1 }
            else -> 0.0
        }

        private fun onda(tipo: String, p: Double, dt: Double): Double = when (tipo) {
            "triangle" -> 1 - 4 * abs(p - .5)
            "square" -> (if (p < .5) 1.0 else -1.0) + blep(p, dt) - blep((p + .5) % 1.0, dt)
            "sawtooth" -> (2 * p - 1) - blep(p, dt)
            else -> sin(2 * PI * p)
        }
    }

    private fun gen(seg: Double, f: Mezcla.() -> Unit): () -> FloatArray = { Mezcla(seg).apply(f).buf }

    val TODOS: List<Pair<String, () -> FloatArray>> = buildList {
        add("select" to gen(.15) { tono(660.0, .07, "triangle", .1) })
        add("swap" to gen(.15) { tono(330.0, .09, "triangle", .1, 0.0, 140.0) })
        add("bad" to gen(.4) {
            tono(170.0, .16, "sawtooth", .08, 0.0, -70.0); tono(150.0, .16, "sawtooth", .08, .14, -60.0)
        })
        for (chain in 1..5) {
            val i = minOf(chain - 1, 4)
            add("match$chain" to gen(.42) {
                tono(PENT[i], .12, "triangle", .15); tono(PENT[i + 2], .14, "triangle", .13, .07)
                tono(PENT[i + 4], .2, "triangle", .12, .14)
            })
        }
        add("bug" to gen(.15) {
            tono(1100.0, .09, "square", .05, 0.0, -700.0); ruido(.08, .12, 0.0, 3000.0, Random(1))
        })
        add("special" to gen(.42) { for (i in 0..3) tono(PENT[5 + i], .16, "sine", .12, i * .06) })
        add("boom" to gen(.45) { ruido(.4, .35, 0.0, 600.0, Random(2)); tono(110.0, .35, "sine", .3, 0.0, -70.0) })
        add("win" to gen(.8) { listOf(0, 2, 4, 5, 7, 9).forEachIndexed { k, n -> tono(PENT[n], .24, "triangle", .16, k * .1) } })
        add("lose" to gen(.85) { listOf(392.0, 330.0, 262.0, 196.0).forEachIndexed { k, f -> tono(f, .28, "sawtooth", .07, k * .17) } })
        add("shuffle" to gen(.47) { ruido(.45, .14, 0.0, 2200.0, Random(3)) })
    }
}
