package com.donpinol.lecomathgame

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.max

/** Dibujo de las piezas: los mismos íconos de la versión HTML, en coordenadas de -1 a 1. */
object Dibujo {
    val COLORES = longArrayOf(0xFF2F6FDB, 0xFFE8791A, 0xFF23A05C, 0xFF2189AD, 0xFFD03F37, 0xFF6A4AA5)
    private val BLANCO = Color.White
    private val ORO = Color(0xFFFFD45A)

    fun pieza(d: DrawScope, t: Int, cx: Float, cy: Float, size: Float, sp: Boolean, alpha: Float, pulso: Float) {
        if (size <= 0f || alpha <= 0f) return
        d.piezaDentro(t, cx, cy, size, sp, alpha, pulso)
    }

    private fun DrawScope.piezaDentro(t: Int, cx: Float, cy: Float, size: Float, sp: Boolean, alpha: Float, pulso: Float) {
        val h = size / 2
        val r = size * .22f
        val col = Color(COLORES[t])
        translate(cx, cy) {
            if (sp) {
                // halo dorado
                for (i in 3 downTo 1) {
                    val e = size * .06f * i
                    drawRoundRect(ORO.copy(alpha = .12f * alpha), Offset(-h - e, -h - e), Size(size + 2 * e, size + 2 * e), CornerRadius(r + e))
                }
            }
            drawRoundRect(col, Offset(-h, -h), Size(size, size), CornerRadius(r), alpha = alpha)
            drawRoundRect(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = .22f), .55f to Color.Transparent, 1f to Color.Black.copy(alpha = .18f),
                    startY = -h, endY = h
                ),
                Offset(-h, -h), Size(size, size), CornerRadius(r), alpha = alpha
            )
            val k = size * .36f
            scale(k, k, pivot = Offset.Zero) { icono(this, t, col, alpha) }
            if (sp) {
                val w = max(2.5f, size * .07f)
                drawRoundRect(
                    ORO, Offset(-h + 1.5f, -h + 1.5f), Size(size - 3, size - 3), CornerRadius(r),
                    style = Stroke(w), alpha = alpha * pulso
                )
            }
        }
    }

    private fun DrawScope.c(x: Float, y: Float, rad: Float, color: Color, a: Float) = drawCircle(color, rad, Offset(x, y), alpha = a)
    private fun DrawScope.linea(x1: Float, y1: Float, x2: Float, y2: Float, w: Float, color: Color, a: Float) =
        drawLine(color, Offset(x1, y1), Offset(x2, y2), w, StrokeCap.Round, alpha = a)
    private fun DrawScope.rect(x: Float, y: Float, w: Float, hh: Float, color: Color, a: Float) = drawRect(color, Offset(x, y), Size(w, hh), alpha = a)
    private fun DrawScope.rrect(x: Float, y: Float, w: Float, hh: Float, rad: Float, color: Color, a: Float) =
        drawRoundRect(color, Offset(x, y), Size(w, hh), CornerRadius(rad), alpha = a)

    private fun poligono(vararg p: Float) = Path().apply {
        moveTo(p[0], p[1]); var i = 2
        while (i < p.size) { lineTo(p[i], p[i + 1]); i += 2 }
        close()
    }

    private val CAMIONETA = poligono(-1f, .5f, -1f, -.2f, .05f, -.2f, .05f, -.55f, .6f, -.55f, 1f, -.02f, 1f, .5f)
    private val PARABRISAS = poligono(.2f, -.42f, .52f, -.42f, .8f, -.08f, .2f, -.08f)
    private val GOTA = Path().apply {
        moveTo(0f, -.05f); cubicTo(.36f, .28f, .36f, .6f, 0f, .6f); cubicTo(-.36f, .6f, -.36f, .28f, 0f, -.05f); close()
    }
    private val ASA = Path().apply { moveTo(-.4f, -.42f); lineTo(-.4f, -.8f); lineTo(-.02f, -.8f); lineTo(-.02f, -.42f) }
    private val blanco85 = Color.White.copy(alpha = .85f)
    private val blanco50 = Color.White.copy(alpha = .5f)
    private val lila = Color(0xFFF3EDFF)

    private fun icono(d: DrawScope, t: Int, col: Color, a: Float) = with(d) {
        when (t) {
            0 -> { // camioneta con la máquina en la tina
                drawPath(CAMIONETA, BLANCO, alpha = a)
                drawPath(PARABRISAS, col, alpha = a)
                rrect(-.88f, -.6f, .72f, .4f, .08f, Color(0xFF16294D), a)
                c(-.5f, .55f, .28f, Color(0xFF0D1A33), a); c(.55f, .55f, .28f, Color(0xFF0D1A33), a)
                c(-.5f, .55f, .1f, BLANCO, a); c(.55f, .55f, .1f, BLANCO, a)
            }
            1 -> { // máquina LECO
                rrect(-.85f, -.3f, 1.2f, .85f, .2f, BLANCO, a)
                rect(-.85f, .02f, 1.2f, .16f, col, a)
                linea(.3f, -.05f, .74f, -.45f, .26f, BLANCO, a)
                c(.95f, -.05f, .1f, blanco85, a); c(.88f, .2f, .08f, blanco85, a); c(.98f, .38f, .06f, blanco85, a)
                c(-.55f, .72f, .15f, BLANCO, a); c(.05f, .72f, .15f, BLANCO, a)
            }
            2 -> { // cronómetro
                drawCircle(BLANCO, .68f, Offset(0f, .12f), style = Stroke(.17f), alpha = a)
                rect(-.17f, -.86f, .34f, .2f, BLANCO, a)
                rect(-.06f, -.7f, .12f, .15f, BLANCO, a)
                linea(0f, .12f, .32f, -.2f, .13f, BLANCO, a)
                c(0f, .12f, .1f, BLANCO, a)
                linea(0f, -.42f, 0f, -.34f, .08f, BLANCO, a); linea(.54f, .12f, .46f, .12f, .08f, BLANCO, a)
                linea(0f, .66f, 0f, .58f, .08f, BLANCO, a); linea(-.54f, .12f, -.46f, .12f, .08f, BLANCO, a)
            }
            3 -> { // nube de fumigación
                c(-.5f, .08f, .42f, BLANCO, a); c(-.05f, -.24f, .52f, BLANCO, a); c(.5f, .1f, .4f, BLANCO, a)
                rect(-.5f, .08f, 1f, .42f, BLANCO, a)
                c(-.45f, .78f, .08f, blanco85, a); c(-.05f, .86f, .07f, blanco85, a)
                c(.38f, .76f, .08f, blanco85, a); c(.7f, .86f, .06f, blanco85, a)
            }
            4 -> { // bidón de gasolina
                rrect(-.65f, -.42f, 1.3f, 1.15f, .16f, BLANCO, a)
                rect(.22f, -.82f, .32f, .42f, BLANCO, a)
                drawPath(ASA, BLANCO, style = Stroke(.15f, cap = StrokeCap.Round, join = StrokeJoin.Round), alpha = a)
                drawPath(GOTA, col, alpha = a)
            }
            else -> { // zancudo
                rotateRad(-.6f, Offset(-.52f, -.2f)) { drawOval(blanco50, Offset(-1.07f, -.4f), Size(1.1f, .4f), alpha = a) }
                rotateRad(.6f, Offset(.52f, -.2f)) { drawOval(blanco50, Offset(-.03f, -.4f), Size(1.1f, .4f), alpha = a) }
                for (s in listOf(-1f, 1f)) for (i in 0..2) linea(s * .1f, .02f + i * .22f, s * .62f, .2f + i * .3f, .07f, lila, a)
                linea(0f, -.52f, 0f, -.9f, .06f, lila, a)
                drawOval(lila, Offset(-.21f, .22f - .52f), Size(.42f, 1.04f), alpha = a)
                c(0f, -.4f, .18f, lila, a)
                for (y in listOf(.1f, .32f, .52f)) drawLine(col, Offset(-.2f, y), Offset(.2f, y), .07f, StrokeCap.Round, alpha = a)
            }
        }
    }
}
