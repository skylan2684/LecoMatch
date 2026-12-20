package com.donpinol.lecomathgame.ui

import android.graphics.Typeface as AndroidTypeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Typeface
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.donpinol.lecomathgame.Dibujo
import com.donpinol.lecomathgame.Juego
import com.donpinol.lecomathgame.Pantalla
import com.donpinol.lecomathgame.juego.JORNADAS
import com.donpinol.lecomathgame.juego.N
import com.donpinol.lecomathgame.juego.NOMBRES
import kotlin.math.min
import kotlin.math.sin

// Bitácora de campo nocturna: azul marino de la LECO, verde cronómetro como acento.
val Fondo = Color(0xFF0A1730)
val Panel = Color(0xFF112245)
val Linea = Color(0xFF24407A)
val Tinta = Color(0xFFF1F5FF)
val Apagado = Color(0xFF9DB1D8)
val Verde = Color(0xFF34C46E)
val Ambar = Color(0xFFF5B83D)
private val ColorVelo = Color(0xEB070F22)

val Condensada = FontFamily(Typeface(AndroidTypeface.create("sans-serif-condensed", AndroidTypeface.BOLD)))

private fun disp(size: TextUnit, color: Color = Tinta, spacing: Double = .05) = TextStyle(
    fontFamily = Condensada, fontWeight = FontWeight.ExtraBold, fontSize = size, color = color,
    letterSpacing = (size.value * spacing).sp,
)

private fun cuerpo(size: TextUnit, color: Color = Apagado, weight: FontWeight = FontWeight.Medium) =
    TextStyle(fontSize = size, color = color, fontWeight = weight)

@Composable
fun PantallaJuego(juego: Juego) {
    val compacto = LocalConfiguration.current.screenHeightDp < 640
    LaunchedEffect(Unit) {
        var antes = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { t ->
                val dt = if (antes == 0L) 0f else (t - antes) / 1e9f
                antes = t
                juego.avanzar(dt)
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Fondo).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxHeight().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Encabezado(juego, compacto)
            Marcador(juego, compacto)
            Meta(juego, compacto)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val lado = min(maxWidth.value, maxHeight.value).coerceAtLeast(200f).dp
                Box(
                    Modifier.size(lado).clip(RoundedCornerShape(16.dp)).background(Panel)
                        .border(1.dp, Linea, RoundedCornerShape(16.dp))
                ) {
                    TableroVista(juego)
                    Capas(juego)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText("Desliza una pieza o toca dos vecinas.", style = cuerpo(12.sp))
                BasicText("DONPINOL", style = disp(14.sp, spacing = .1))
            }
        }
    }
}

@Composable
private fun Encabezado(juego: Juego, compacto: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        BasicText(
            buildAnnotatedString {
                append("LECO "); withStyle(SpanStyle(color = Verde)) { append("MATH") }; append(" GAME")
            },
            style = disp(if (compacto) 26.sp else 34.sp, spacing = .04).copy(lineHeight = if (compacto) 26.sp else 34.sp),
            modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)
        )
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicText(
                "JORNADA ${juego.jornada} · ${if (juego.jornada % 2 == 1) "NOCHE" else "MAÑANA"}",
                style = disp(18.sp, Apagado, .06).copy(fontWeight = FontWeight.Bold),
                maxLines = 1, softWrap = false
            )
            val texto = "Sonido: " + if (juego.silencio) "no" else "sí"
            BasicText(
                texto,
                style = cuerpo(13.sp, weight = FontWeight.SemiBold),
                modifier = Modifier.clip(RoundedCornerShape(99.dp)).border(1.dp, Linea, RoundedCornerShape(99.dp))
                    .clickable(role = Role.Switch) { juego.alternarSonido() }
                    .semantics { contentDescription = texto }
                    .padding(horizontal = 12.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun Marcador(juego: Juego, compacto: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val m = maxOf(juego.movimientos, 0)
        Dato("Movimientos", m.toString(), if (juego.movimientos <= 5) Ambar else Tinta, compacto, Modifier.weight(1f))
        Dato("Puntos", juego.puntos.toString(), Tinta, compacto, Modifier.weight(1f))
        Dato("Récord", juego.record.toString(), Tinta, compacto, Modifier.weight(1f))
    }
}

@Composable
private fun Dato(nombre: String, valor: String, color: Color, compacto: Boolean, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Panel).border(1.dp, Linea, RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 6.dp)
    ) {
        BasicText(nombre.uppercase(), style = cuerpo(11.sp, weight = FontWeight.SemiBold).copy(letterSpacing = 1.1.sp), maxLines = 1)
        BasicText(valor, style = disp(if (compacto) 22.sp else 28.sp, color, 0.0), maxLines = 1)
    }
}

@Composable
private fun Meta(juego: Juego, compacto: Boolean) {
    val g = min(juego.logrado, juego.meta)
    val frac by animateFloatAsState(if (juego.meta > 0) g.toFloat() / juego.meta else 0f, tween(350), label = "meta")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).border(1.dp, Linea, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val tipo = juego.tipoMeta
        Canvas(Modifier.size(if (compacto) 24.dp else 30.dp)) {
            Dibujo.pieza(this, tipo, size.width / 2, size.height / 2, size.width * 56f / 60f, false, 1f, 1f)
        }
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BasicText(juego.nombreMeta.uppercase(), style = disp(18.sp, spacing = .05).copy(fontWeight = FontWeight.Bold), maxLines = 1)
                BasicText("$g / ${juego.meta}", style = disp(18.sp, spacing = .05).copy(fontWeight = FontWeight.Bold))
            }
            Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)).background(Fondo)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(frac).clip(RoundedCornerShape(99.dp)).background(Verde))
            }
        }
    }
}

@Composable
private fun TableroVista(juego: Juego) {
    val medidor = rememberTextMeasurer()
    Canvas(
        Modifier.fillMaxSize()
            .onSizeChanged { juego.tamTablero(it.width.toFloat()) }
            .semantics { contentDescription = "Tablero" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    juego.tocar(down.position)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        juego.arrastrar(ch.position)
                        ch.consume()
                    }
                    juego.soltar()
                }
            }
    ) {
        @Suppress("UNUSED_VARIABLE") val tick = juego.cuadro // se vuelve a dibujar en cada cuadro
        val s = size.width
        val cell = s / N
        for (r in 0 until N) for (c in 0 until N) {
            drawRect(if ((r + c) % 2 == 1) Color(0xFF15294F) else Panel, Offset(c * cell, r * cell), Size(cell + .5f, cell + .5f))
        }
        val pulso = .65f + .35f * sin(System.nanoTime() / 1e6f / 180f % 6.2832f)
        val sel = juego.sel
        for (r in 0 until N) for (c in 0 until N) {
            val p = juego.tablero.g[r][c] ?: continue
            val esSel = sel != null && sel.first == r && sel.second == c
            Dibujo.pieza(this, p.t, (p.x + .5f) * cell, (p.y + .5f) * cell, cell * .86f * p.s * (if (esSel) 1.08f else 1f), p.sp, 1f, pulso)
        }
        juego.efectos.forEach { f ->
            Dibujo.pieza(this, f.t, (f.x + .5f) * cell, (f.y + .5f) * cell, cell * .86f * (1 - f.vida * .7f), f.sp, 1 - f.vida, pulso)
        }
        juego.chispas.forEach { p -> drawCircle(Color(p.color), cell * .05f, Offset(p.x, p.y), alpha = p.vida.coerceIn(0f, 1f)) }
        if (sel != null && juego.pantalla == Pantalla.JUGANDO) {
            drawRoundRect(
                Color.White, Offset(sel.second * cell + 2, sel.first * cell + 2), Size(cell - 4, cell - 4),
                CornerRadius(cell * .2f), style = Stroke(3.dp.toPx())
            )
        }
        val fs = (cell * .42f).toSp()
        juego.avisos.forEach { a ->
            val al = min(1f, a.vida * 1.6f)
            val base = TextStyle(fontFamily = Condensada, fontWeight = FontWeight.ExtraBold, fontSize = fs, textAlign = TextAlign.Center)
            val med = medidor.measure(a.texto, base)
            val tl = Offset(a.x * s - med.size.width / 2f, a.y * s - med.size.height / 2f)
            drawText(med, color = Color(0xE6081024), topLeft = tl, alpha = al, drawStyle = Stroke(4.dp.toPx()))
            drawText(med, color = Color(a.color), topLeft = tl, alpha = al)
        }
    }
}

// ---------- capas sobre el tablero (menú, jornadas, fin) ----------

@Composable
private fun Capas(juego: Juego) {
    val p = juego.pantalla
    when {
        p == Pantalla.MENU -> Velo { Menu(juego) }
        p == Pantalla.ELEGIR -> Elegir(juego)
        p == Pantalla.GANO && juego.resultado != null -> Velo { Gano(juego) }
        p == Pantalla.PERDIO && juego.resultado != null -> Velo { Perdio(juego) }
    }
}

@Composable
private fun Velo(contenido: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(ColorVelo)
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.padding(22.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) { contenido() }
    }
}

@Composable
private fun Titulo(t: String) = BasicText(t.uppercase(), style = disp(42.sp, spacing = .03).copy(textAlign = TextAlign.Center, lineHeight = 42.sp))

@Composable
private fun Parrafo(texto: androidx.compose.ui.text.AnnotatedString) =
    BasicText(texto, style = cuerpo(16.sp).copy(textAlign = TextAlign.Center, lineHeight = 22.sp), modifier = Modifier.widthIn(max = 300.dp))

private fun fuerte(vararg partes: Pair<String, Boolean>) = buildAnnotatedString {
    partes.forEach { (t, b) -> if (b) withStyle(SpanStyle(color = Tinta, fontWeight = FontWeight.SemiBold)) { append(t) } else append(t) }
}

@Composable
private fun Boton(texto: String, alterno: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val fuente = remember { MutableInteractionSource() }
    val apretado by fuente.collectIsPressedAsState()
    val forma = RoundedCornerShape(12.dp)
    BasicText(
        texto.uppercase(),
        style = disp(if (alterno) 20.sp else 24.sp, if (alterno) Tinta else Color(0xFF04210F)).copy(textAlign = TextAlign.Center),
        modifier = Modifier
            .padding(top = if (alterno) 0.dp else 6.dp)
            .scale(if (apretado) .97f else 1f)
            .alpha(if (enabled) 1f else .5f)
            .clip(forma)
            .let { if (alterno) it.border(1.dp, Linea, forma) else it.background(Verde) }
            .clickable(fuente, null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(if (alterno) PaddingValues(horizontal = 24.dp, vertical = 9.dp) else PaddingValues(horizontal = 30.dp, vertical = 12.dp))
    )
}

@Composable
private fun Menu(juego: Juego) {
    Titulo("Leco Math Game")
    Parrafo(fuerte("Junta " to false, "3 o más piezas iguales" to true, " y cumple la meta antes de que se acaben los movimientos. Son 100 jornadas." to false))
    Parrafo(fuerte("Con " to false, "4 o más" to true, " en línea, la pieza queda con halo dorado y explota alrededor al usarla." to false))
    Boton(if (juego.listo) "Iniciar jornada ${juego.progreso.max}" else "Cargando…", enabled = juego.listo) { juego.empezar(juego.progreso.max) }
    Boton("Elegir jornada", alterno = true, enabled = juego.listo) { juego.seleccionarSonido(); juego.irElegir() }
}

@Composable
private fun Elegir(juego: Juego) {
    val prog = juego.progreso
    val estado = rememberLazyGridState(initialFirstVisibleItemIndex = maxOf(0, (prog.max - 1) / 5 * 5 - 10))
    Column(
        Modifier.fillMaxSize().background(ColorVelo).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Titulo("Jornadas")
        LazyVerticalGrid(
            GridCells.Fixed(5), state = estado, modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(JORNADAS) { i ->
                val n = i + 1
                val ok = n <= prog.max
                val k = prog.estrellas[n] ?: 0
                val forma = RoundedCornerShape(10.dp)
                Column(
                    Modifier.alpha(if (ok) 1f else .35f).clip(forma).background(Panel).border(1.dp, Linea, forma)
                        .clickable(enabled = ok, role = Role.Button) { juego.empezar(n) }
                        .semantics { contentDescription = "Jornada $n" }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BasicText(n.toString(), style = disp(24.sp, spacing = 0.0))
                    BasicText(if (ok) "★".repeat(k) + "☆".repeat(3 - k) else "·", style = cuerpo(11.sp, Ambar))
                }
            }
        }
    }
}

@Composable
private fun Gano(juego: Juego) {
    val r = juego.resultado ?: return
    Titulo(if (r.ultima) "Ciclo completo" else "Jornada completada")
    BasicText("★".repeat(r.estrellas) + "☆".repeat(3 - r.estrellas), style = cuerpo(36.sp, Ambar).copy(letterSpacing = 4.sp))
    Parrafo(fuerte("Movimientos sobrantes: " to false, "${r.sobrantes}" to true, " (+${r.bonus} puntos)\nPuntos: " to false, "${r.puntos}" to true))
    if (r.viernes) Parrafo(fuerte("¡Es viernes!" to true, " La camioneta va a mantenimiento y el contador vuelve a cero." to false))
    if (!r.ultima) Boton("Siguiente jornada") { juego.empezar(juego.jornada + 1) }
    Boton("Jornadas", alterno = true) { juego.seleccionarSonido(); juego.irElegir() }
}

@Composable
private fun Perdio(juego: Juego) {
    val r = juego.resultado ?: return
    Titulo("Jornada sin cerrar")
    Parrafo(fuerte("Te faltaron " to false, "${r.faltan}" to true, " ${NOMBRES[juego.tipoMeta].lowercase()}. Revisa la zona otra vez." to false))
    Boton("Repetir jornada") { juego.empezar(juego.jornada) }
    Boton("Jornadas", alterno = true) { juego.seleccionarSonido(); juego.irElegir() }
}
