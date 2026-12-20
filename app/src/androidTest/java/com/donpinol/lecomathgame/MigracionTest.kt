package com.donpinol.lecomathgame

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.webkit.WebViewAssetLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Escribe el avance como lo guardaba la versión HTML (localStorage en https://appassets.androidplatform.net)
 * y comprueba que la versión Kotlin lo lee y lo guarda en su almacén.
 */
@RunWith(AndroidJUnit4::class)
class MigracionTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext
    // Referencia fuerte: si el WebView de la prueba queda suelto, el recolector puede borrarlo antes de que cargue.
    private var web: WebView? = null

    @org.junit.After
    fun limpiar() { inst.runOnMainSync { web?.destroy(); web = null } }

    @SuppressLint("SetJavaScriptEnabled")
    private fun escribirComoLaVersionVieja(js: String) {
        val hecho = CountDownLatch(1)
        inst.runOnMainSync {
            val loader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(ctx)).build()
            web?.destroy()
            val w = WebView(ctx)
            web = w
            w.settings.javaScriptEnabled = true
            w.settings.domStorageEnabled = true
            w.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                    loader.shouldInterceptRequest(request.url)
                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(js) { hecho.countDown() }
                }
            }
            w.loadUrl("https://appassets.androidplatform.net/assets/migrar.html")
        }
        assertTrue("no se pudo escribir el localStorage", hecho.await(60, TimeUnit.SECONDS))
    }

    private fun migrar() {
        val listo = CountDownLatch(1)
        inst.runOnMainSync {
            assertTrue(Migracion.hacePalta(ctx, Almacen(ctx)))
            Migracion.ejecutar(ctx) { _, _ -> listo.countDown() }
        }
        assertTrue("la migración no terminó", listo.await(60, TimeUnit.SECONDS))
    }

    @Test
    fun pasaElAvanceYElSonidoDeLaVersionHtml() {
        Almacen(ctx).borrarTodo()
        escribirComoLaVersionVieja(
            "localStorage.setItem('lecomatch.prog', JSON.stringify({max:7,stars:{1:3,2:2,6:1},rec:{1:980,2:1450}}));" +
                "localStorage.setItem('lecomatch.mute','1'); 'ok'"
        )
        migrar()
        val a = Almacen(ctx)
        assertTrue(a.migrado)
        assertEquals(7, a.progreso.max)
        assertEquals(3, a.progreso.estrellas[1])
        assertEquals(1, a.progreso.estrellas[6])
        assertEquals(1450, a.progreso.records[2])
        assertTrue(a.silencio)
        // Ya migrado: no se vuelve a hacer.
        inst.runOnMainSync { assertEquals(false, Migracion.hacePalta(ctx, Almacen(ctx))) }
    }

    @Test
    fun sinAvanceViejoQuedaEnCero() {
        Almacen(ctx).borrarTodo()
        escribirComoLaVersionVieja("localStorage.clear(); 'ok'")
        migrar()
        val a = Almacen(ctx)
        assertTrue(a.migrado)
        assertEquals(1, a.progreso.max)
        assertEquals(false, a.silencio)
    }
}
