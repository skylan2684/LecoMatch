package com.donpinol.lecomathgame

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.donpinol.lecomathgame.juego.Progreso
import org.json.JSONArray
import java.io.File

/**
 * Pasa el avance de la versión anterior (HTML dentro de un WebView) a la versión Kotlin.
 *
 * La versión 1.0.x guardaba el avance en el localStorage del WebView, en la dirección interna
 * https://appassets.androidplatform.net. Ese almacenamiento solo se puede leer desde la misma
 * dirección, así que se abre un WebView invisible con una página mínima (assets/migrar.html)
 * y se leen las claves 'lecomatch.prog' y 'lecomatch.mute'. Se hace una sola vez.
 */
object Migracion {
    private const val URL = "https://appassets.androidplatform.net/assets/migrar.html"
    private const val JS = "JSON.stringify([localStorage.getItem('lecomatch.prog'), localStorage.getItem('lecomatch.mute')])"

    /** true si hay que intentar leer el avance viejo. */
    fun hacePalta(context: Context, almacen: Almacen): Boolean {
        if (almacen.migrado) return false
        val hayWebView = File(context.applicationInfo.dataDir, "app_webview").isDirectory
        if (!hayWebView || almacen.intentosMigracion >= 3) {
            almacen.migrado = true
            return false
        }
        return true
    }

    /** Debe llamarse en el hilo principal. Llama a [listo] una sola vez (también si falla o tarda). */
    @SuppressLint("SetJavaScriptEnabled")
    fun ejecutar(context: Context, listo: (Progreso?, Boolean?) -> Unit) {
        val almacen = Almacen(context)
        almacen.intentosMigracion = almacen.intentosMigracion + 1
        val main = Handler(Looper.getMainLooper())
        var terminado = false
        var web: WebView? = null

        fun fin(prog: Progreso?, mute: Boolean?, ok: Boolean) {
            if (terminado) return
            terminado = true
            if (ok) {
                if (prog != null) {
                    almacen.progreso = if (almacen.tieneProgreso) almacen.progreso.unir(prog) else prog
                }
                if (mute != null) almacen.silencio = mute
                almacen.migrado = true
            }
            main.post { web?.destroy(); web = null }
            listo(prog, mute)
        }

        try {
            val loader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                .build()
            val w = WebView(context.applicationContext)
            web = w
            w.settings.javaScriptEnabled = true
            w.settings.domStorageEnabled = true
            w.settings.allowFileAccess = false
            w.settings.allowContentAccess = false
            w.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                    loader.shouldInterceptRequest(request.url)

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true

                override fun onPageFinished(view: WebView, url: String) {
                    if (terminado) return
                    view.evaluateJavascript(JS) { res ->
                        try {
                            // res es el JSON de un texto: primero se desarma el texto y después la lista.
                            val txt = JSONArray("[$res]").getString(0)
                            val arr = JSONArray(txt)
                            val prog = if (arr.isNull(0)) null else Progreso.deJson(arr.getString(0))
                            val mute = if (arr.isNull(1)) null else arr.getString(1) == "1"
                            fin(prog, mute, true)
                        } catch (e: Exception) {
                            fin(null, null, false)
                        }
                    }
                }
            }
            w.loadUrl(URL)
            main.postDelayed({ fin(null, null, false) }, 8000)
        } catch (e: Throwable) {
            fin(null, null, false)
        }
    }
}
