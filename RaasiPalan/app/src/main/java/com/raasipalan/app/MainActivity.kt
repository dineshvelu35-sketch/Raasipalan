package com.raasipalan.app

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

class Store(c: Context) {
    private val p = c.getSharedPreferences("raasi", Context.MODE_PRIVATE)
    var lang: Int get() = p.getInt("lang", 1); set(v) { p.edit().putInt("lang", v).apply() }
    var theme: Int get() = p.getInt("theme", 0); set(v) { p.edit().putInt("theme", v).apply() }
    /** The user's own raasi (from the birth chart), or -1. Highlighted on the home screen. */
    var myRaasi: Int get() = p.getInt("myRaasi", -1); set(v) { p.edit().putInt("myRaasi", v).apply() }

    // state/district/town only remember what the birthplace pickers were set to, so returning to the
    // screen shows the same picks; the lat/lon/tz fields below remain the one source of truth the
    // calculation actually reads, so an old install with no saved state/district still works unchanged.
    class Birth(
        val dob: LocalDate, val hh: Int, val mm: Int, val city: String, val lat: String, val lon: String, val tz: String,
        val abroad: Boolean = false, val state: String = "", val district: String = "", val town: String = ""
    )
    var birth: Birth?
        get() = if (!p.contains("dob")) null else Birth(
            LocalDate.ofEpochDay(p.getLong("dob", 0)), p.getInt("hh", 6), p.getInt("mm", 0),
            p.getString("city", "") ?: "", p.getString("lat", "") ?: "", p.getString("lon", "") ?: "", p.getString("tzs", "") ?: "",
            p.getBoolean("abroad", false), p.getString("state", "") ?: "", p.getString("district", "") ?: "", p.getString("town", "") ?: ""
        )
        set(b) {
            if (b == null) return
            p.edit().putLong("dob", b.dob.toEpochDay()).putInt("hh", b.hh).putInt("mm", b.mm).putString("city", b.city)
                .putString("lat", b.lat).putString("lon", b.lon).putString("tzs", b.tz)
                .putBoolean("abroad", b.abroad).putString("state", b.state).putString("district", b.district).putString("town", b.town)
                .apply()
        }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        setContent { App(store) }
    }
}

// Temple-maroon + turmeric-gold palette (anchored to Sivakasi calendar / Gita Press booklet covers),
// replacing the earlier generic Material purple+orange pair. Every "on*" colour below is picked by
// hand for contrast against the surface it sits on -- the previous version left those to the
// default lightColorScheme()/darkColorScheme() tone ramp, which doesn't know about a custom
// surfaceVariant and was the cause of low-contrast / near-invisible text in a few places.
//
// secondaryContainer/onSecondaryContainer are set explicitly too: FilterChip's selected state and
// NavigationBarItem's selection indicator both read those two roles directly, and leaving them
// unset keeps Compose's stock baseline lavender/purple there (the exact generic-Material look this
// palette replaces) even after every other role is themed. Measured against WCAG contrast ratios;
// outline and the light-mode secondary (used for the on-screen star rating) were nudged a shade
// darker after that check -- 2.3:1 and 3.2:1 respectively, both now above 4.5:1.
private val LightScheme = lightColorScheme(
    primary = Color(0xFF7A1F2B), onPrimary = Color(0xFFFFFBF2),
    secondary = Color(0xFF8F6607), onSecondary = Color(0xFFFFFBF2),
    secondaryContainer = Color(0xFFF3E0A8), onSecondaryContainer = Color(0xFF2A1810),
    background = Color(0xFFFFFBF2), onBackground = Color(0xFF2A1810),
    surface = Color(0xFFFFFBF2), onSurface = Color(0xFF2A1810),
    surfaceVariant = Color(0xFFF3E6CF), onSurfaceVariant = Color(0xFF4A3B2E),
    error = Color(0xFFB3261E), onError = Color(0xFFFFFBF2),
    outline = Color(0xFF6B5B4A)
)
private val DarkScheme = darkColorScheme(
    primary = Color(0xFFE2B457), onPrimary = Color(0xFF2A1810),
    secondary = Color(0xFFD9A99A), onSecondary = Color(0xFF2A1810),
    secondaryContainer = Color(0xFF4A3B1A), onSecondaryContainer = Color(0xFFF1E7D8),
    background = Color(0xFF1A1410), onBackground = Color(0xFFF1E7D8),
    surface = Color(0xFF1A1410), onSurface = Color(0xFFF1E7D8),
    surfaceVariant = Color(0xFF332722), onSurfaceVariant = Color(0xFFD8C8B4),
    error = Color(0xFFFFB4A9), onError = Color(0xFF2A1810),
    outline = Color(0xFFA89880)
)

val DisplayFont = FontFamily.Serif

@Composable
fun App(store: Store) {
    var lang by remember { mutableIntStateOf(store.lang) }
    var theme by remember { mutableIntStateOf(store.theme) }
    val dark = when (theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val scheme = if (dark) DarkScheme else LightScheme
    val type = Typography(
        titleLarge = Typography().titleLarge.copy(fontFamily = DisplayFont, fontWeight = FontWeight.Bold),
        titleMedium = Typography().titleMedium.copy(fontFamily = DisplayFont, fontWeight = FontWeight.Bold),
        headlineSmall = Typography().headlineSmall.copy(fontFamily = DisplayFont, fontWeight = FontWeight.Bold)
    )
    MaterialTheme(colorScheme = scheme, typography = type) {
        Surface(Modifier.fillMaxSize()) {
            Root(store, lang, theme, { lang = it; store.lang = it }, { theme = it; store.theme = it })
        }
    }
}

/** Replaces the old emoji tab icons (banned as a UI-icon default) with small custom-drawn marks
 *  that echo the app's own chakra motif instead of a generic icon font. */
@Composable
fun NavGlyph(kind: Int, tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val s = size.minDimension
        when (kind) {
            0 -> { // Home: roof + door
                val sw = s * 0.09f
                drawLine(tint, Offset(s * 0.1f, s * 0.5f), Offset(s * 0.5f, s * 0.12f), sw, StrokeCap.Round)
                drawLine(tint, Offset(s * 0.5f, s * 0.12f), Offset(s * 0.9f, s * 0.5f), sw, StrokeCap.Round)
                drawRect(tint, topLeft = Offset(s * 0.22f, s * 0.48f), size = Size(s * 0.56f, s * 0.4f), style = Stroke(sw))
                drawRect(tint, topLeft = Offset(s * 0.43f, s * 0.64f), size = Size(s * 0.14f, s * 0.24f))
            }
            1 -> { // Jaathagam: small chakra echoing the launcher mark
                val c = Offset(s / 2, s / 2); val rOut = s * 0.44f; val rIn = s * 0.16f
                drawCircle(tint, rOut, c, style = Stroke(s * 0.07f))
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45 - 90).toDouble())
                    drawLine(
                        tint,
                        Offset(c.x + rIn * cos(a).toFloat(), c.y + rIn * sin(a).toFloat()),
                        Offset(c.x + rOut * 0.8f * cos(a).toFloat(), c.y + rOut * 0.8f * sin(a).toFloat()),
                        s * 0.065f, StrokeCap.Round
                    )
                }
                drawCircle(tint, s * 0.07f, c)
            }
            else -> { // Settings: dial with ticks
                val c = Offset(s / 2, s / 2); val r = s * 0.34f
                drawCircle(tint, r, c, style = Stroke(s * 0.08f))
                for (i in 0 until 6) {
                    val a = Math.toRadians((i * 60).toDouble())
                    drawLine(
                        tint,
                        Offset(c.x + (r + s * 0.08f) * cos(a).toFloat(), c.y + (r + s * 0.08f) * sin(a).toFloat()),
                        Offset(c.x + (r + s * 0.2f) * cos(a).toFloat(), c.y + (r + s * 0.2f) * sin(a).toFloat()),
                        s * 0.06f, StrokeCap.Round
                    )
                }
                drawCircle(tint, s * 0.09f, c)
            }
        }
    }
}

@Composable
fun Root(store: Store, lang: Int, theme: Int, onLang: (Int) -> Unit, onTheme: (Int) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var myRaasi by remember { mutableIntStateOf(store.myRaasi) }
    Scaffold(
        bottomBar = {
            // Extra 10dp above the system/gesture nav bar on top of the normal inset, as asked for,
            // so the row never sits flush against a 3-button bar or a gesture handle on any device.
            NavigationBar(windowInsets = NavigationBarDefaults.windowInsets.add(WindowInsets(bottom = 10.dp))) {
                listOf("home", "jaathagam", "settings").forEachIndexed { i, k ->
                    val selected = tab == i
                    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    NavigationBarItem(
                        selected = selected, onClick = { tab = i },
                        icon = { Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { NavGlyph(i, tint) } },
                        label = { Text(L.t(k, lang), maxLines = 1, fontSize = 12.sp) }
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> HomeScreen(lang, myRaasi)
                1 -> JaathagamScreen(lang, store) { myRaasi = it; store.myRaasi = it }
                else -> SettingsScreen(lang, theme, onLang, onTheme)
            }
        }
    }
}

fun pickDate(ctx: Context, init: LocalDate, min: LocalDate, max: LocalDate, onPick: (LocalDate) -> Unit) {
    val d = DatePickerDialog(ctx, { _, y, m, dd -> onPick(LocalDate.of(y, m + 1, dd)) }, init.year, init.monthValue - 1, init.dayOfMonth)
    d.datePicker.minDate = min.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    d.datePicker.maxDate = max.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    d.show()
}

@Composable
fun Stars(n: Int) = Text("★".repeat(n) + "☆".repeat(5 - n), color = MaterialTheme.colorScheme.secondary, fontSize = 14.sp)

/** Turns a reading's arguments into text for the chosen language. */
fun argText(a: Gochara.Arg, lang: Int): String = when (a) {
    is Gochara.Arg.P -> L.PLANET[lang][a.p]
    is Gochara.Arg.S -> L.RAASI[lang][a.s]
    is Gochara.Arg.D -> a.d.format(DateTimeFormatter.ofPattern("d MMM", L.LOCALES[lang]))
    is Gochara.Arg.T -> a.hhmm
    is Gochara.Arg.N -> a.n.toString()
    is Gochara.Arg.Txt -> a.t
}
fun alertText(a: Gochara.Alert, lang: Int) = Texts.fill(a.key, lang, a.args.map { argText(it, lang) })
fun lineText(l: Gochara.Line, lang: Int) = Texts.fill(l.key, lang, l.args.map { it.toString() })

private val SHARE_CATS = listOf("general", "career", "finance", "love", "health")

fun buildShareSections(lang: Int, p: Gochara.Reading): List<Pair<String, List<String>>> =
    SHARE_CATS.mapIndexed { i, k -> L.t(k, lang) to p.lines[i].map { lineText(it, lang) } }

/** Plain-text version of a reading, for "Share as text". */
fun buildShareText(lang: Int, p: Gochara.Reading, title: String): String {
    val r = p.raasi
    val sb = StringBuilder()
    sb.append(L.t("app", lang)).append(" — ").append(L.GLYPH[r]).append(" ").append(L.RAASI[lang][r]).append('\n')
    sb.append(title).append('\n')
    sb.append("★".repeat(p.stars)).append("☆".repeat(5 - p.stars)).append("\n\n")
    if (p.alerts.isNotEmpty()) {
        p.alerts.forEach { sb.append("⚠ ").append(alertText(it, lang)).append('\n') }
        sb.append('\n')
    }
    buildShareSections(lang, p).forEach { (label, lines) ->
        sb.append(label).append(":\n")
        lines.forEach { sb.append("• ").append(it).append('\n') }
        sb.append('\n')
    }
    val lp = p.luckyPlanet
    sb.append(L.t("luckyNum", lang)).append(": ").append(Gochara.LUCKY_NUM[lp] ?: 1)
    sb.append("   ").append(L.t("luckyCol", lang)).append(": ").append(L.COLOUR[lang][Gochara.LUCKY_COL[lp] ?: 0]).append("\n\n")
    sb.append(L.t("note", lang))
    return sb.toString()
}

/** Image-card version of the same reading, for "Share as image"; sizing happens inside ShareCard. */
fun buildShareBitmap(ctx: Context, lang: Int, p: Gochara.Reading, title: String): android.graphics.Bitmap {
    val r = p.raasi; val lp = p.luckyPlanet
    return ShareCard.render(
        ctx,
        raasiLabel = L.RAASI[lang][r], glyph = L.GLYPH[r], dateLabel = title,
        stars = "★".repeat(p.stars) + "☆".repeat(5 - p.stars),
        alerts = p.alerts.map { alertText(it, lang) },
        sections = buildShareSections(lang, p),
        luckyNumLabel = L.t("luckyNum", lang), luckyNum = (Gochara.LUCKY_NUM[lp] ?: 1).toString(),
        luckyColLabel = L.t("luckyCol", lang), luckyCol = L.COLOUR[lang][Gochara.LUCKY_COL[lp] ?: 0],
        footer = L.t("app", lang)
    )
}

@Composable
fun HomeScreen(lang: Int, myRaasi: Int) {
    val ctx = LocalContext.current
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 today, 1 tomorrow, 2 next month, 3 picked date
    var custom by rememberSaveable { mutableStateOf(Gochara.clamp(LocalDate.now())) }
    var sel by rememberSaveable { mutableStateOf<Int?>(null) }
    // Keep "today" correct if the app stays open past midnight
    val now by produceState(LocalDate.now()) { while (true) { delay(60_000); value = LocalDate.now() } }
    val date: LocalDate? = when (mode) { 0 -> Gochara.clamp(now); 1 -> Gochara.clamp(now.plusDays(1)); 3 -> custom; else -> null }
    val ym: YearMonth? = if (mode == 2) Gochara.clampYm(YearMonth.from(now).plusMonths(1)) else null
    val key = date?.toString() ?: ym.toString()
    val rows by produceState(emptyList<Gochara.Reading>(), key) {
        value = emptyList()
        value = withContext(Dispatchers.Default) {
            if (ym != null) Gochara.monthly(ym, Gochara.tzHours(ym.atDay(15))) else Gochara.daily(date!!, Gochara.tzHours(date))
        }
    }
    val sky by produceState<Pair<Int, Int>?>(null, key) {
        value = if (date == null) null else withContext(Dispatchers.Default) {
            val m = Astro.moon(Astro.jdLocal(date, 6.0, Gochara.tzHours(date))); Pair(Astro.sign(m), Astro.nakshatra(m))
        }
    }
    val loc = L.LOCALES[lang]
    val title = if (ym != null) ym.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", loc)) else date!!.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", loc))
    BackHandler(enabled = sel != null) { sel = null }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text(L.t("app", lang), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = mode == 0, onClick = { mode = 0; sel = null }, label = { Text(L.t("today", lang), maxLines = 1) }, modifier = Modifier.weight(1f))
            FilterChip(selected = mode == 1, onClick = { mode = 1; sel = null }, label = { Text(L.t("tomorrow", lang), maxLines = 1) }, modifier = Modifier.weight(1f))
            FilterChip(selected = mode == 2, onClick = { mode = 2; sel = null }, label = { Text(L.t("nextMonth", lang), maxLines = 1) }, modifier = Modifier.weight(1.3f))
            OutlinedButton(onClick = {
                pickDate(ctx, custom, Gochara.START, Gochara.END) { custom = it; mode = 3; sel = null }
            }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("📅") }
        }
        Spacer(Modifier.height(8.dp))
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        sky?.let { (s, n) -> Text(L.f("skyToday", lang, L.RAASI[lang][s], L.NAK[lang][n]), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (myRaasi in 0..11) {
            Spacer(Modifier.height(4.dp))
            Text(
                L.t("yourRaasi", lang) + ":  " + L.GLYPH[myRaasi] + " " + L.RAASI[lang][myRaasi],
                fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(8.dp))
        val s = sel
        if (s != null && rows.size == 12) {
            Detail(lang, rows[s], title, ym != null) { sel = null }
        } else {
            // Boxes show only the raasi name and its zodiac glyph; every prediction, alert and the
            // star rating live in Detail once a box is tapped, per the simplified home-screen spec.
            LazyVerticalGrid(GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(12) { r ->
                    val mine = r == myRaasi
                    Card(
                        Modifier.fillMaxWidth().aspectRatio(1.7f).clickable { sel = r }
                            .then(if (mine) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)) else Modifier),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            Modifier.fillMaxSize().padding(12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(L.GLYPH[r], fontSize = 46.sp, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                L.RAASI[lang][r], fontWeight = FontWeight.Bold, fontFamily = DisplayFont,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 21.sp, textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Detail(lang: Int, p: Gochara.Reading, title: String, monthly: Boolean, onBack: () -> Unit) {
    val r = p.raasi
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onBack) { Text("← " + L.t("back", lang)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L.GLYPH[r], fontSize = 48.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(L.RAASI[lang][r], fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFont)
                Text(title, fontSize = 13.sp)
                Stars(p.stars)
                val signOfKey = (r + p.keyHouse - 1) % 12
                Text(L.f(if (monthly) "whyMonth" else "whyDay", lang, L.RAASI[lang][signOfKey], p.keyHouse), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { ShareCard.shareText(ctx, buildShareText(lang, p, title), L.t("shareVia", lang)) },
                modifier = Modifier.weight(1f)
            ) { Text(L.t("shareText", lang), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            Button(
                onClick = { ShareCard.shareImage(ctx, buildShareBitmap(ctx, lang, p, title), L.t("shareVia", lang)) },
                modifier = Modifier.weight(1f)
            ) { Text(L.t("shareImage", lang), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        if (p.alerts.isNotEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(L.t("alerts", lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    p.alerts.forEach { a ->
                        Text((if (a.warn) "⚠️ " else "• ") + alertText(a, lang), fontSize = 14.sp,
                            color = if (a.warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        SHARE_CATS.forEachIndexed { i, k ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp)) {
                    Text(L.t(k, lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    p.lines[i].forEachIndexed { j, l ->
                        Text(lineText(l, lang), fontSize = if (j == 0) 15.sp else 13.sp,
                            color = if (j == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                        if (j < p.lines[i].size - 1) Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
        val lp = p.luckyPlanet
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(L.t("luckyNum", lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text((Gochara.LUCKY_NUM[lp] ?: 1).toString(), fontSize = 22.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(L.t("luckyCol", lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        val col = Gochara.LUCKY_COL[lp] ?: 0
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(18.dp).clip(CircleShape).background(Color(L.SWATCH[col])).border(1.dp, Color.Gray, CircleShape))
                            Spacer(Modifier.width(6.dp))
                            Text(L.COLOUR[lang][col])
                        }
                    }
                }
                Text(L.f("luckyWhy", lang, L.PLANET[lang][lp]), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(L.t("note", lang), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
    }
}

fun deg(x: Double): String {
    val inSign = x % 30.0
    val d = inSign.toInt(); val m = ((inSign - d) * 60).toInt()
    return "$d°${m.toString().padStart(2, '0')}′"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchableField(label: String, query: String, onQueryChange: (String) -> Unit, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(query, options) {
        if (query.isBlank()) options.take(60) else options.filter { it.contains(query, ignoreCase = true) }.take(60)
    }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = query, onValueChange = { onQueryChange(it); expanded = true },
            label = { Text(label, maxLines = 1) }, singleLine = true,
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        if (filtered.isNotEmpty()) {
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                filtered.forEach { opt -> DropdownMenuItem(text = { Text(opt) }, onClick = { onSelect(opt); expanded = false }) }
            }
        }
    }
}

@Composable
fun JaathagamScreen(lang: Int, store: Store, onMyRaasi: (Int) -> Unit) {
    val ctx = LocalContext.current
    val saved = remember { store.birth }
    val defaultState = remember { Places.INDIA.first { it.name == "Tamil Nadu" } }
    val defaultDistrict = remember { defaultState.districts.first { it.name == "Chennai" } }
    var dobDay by rememberSaveable { mutableLongStateOf((saved?.dob ?: LocalDate.of(2000, 1, 1)).toEpochDay()) }
    val dob = LocalDate.ofEpochDay(dobDay)
    var hh by rememberSaveable { mutableIntStateOf(saved?.hh ?: 6) }
    var mm by rememberSaveable { mutableIntStateOf(saved?.mm ?: 0) }
    var abroad by rememberSaveable { mutableStateOf(saved?.abroad ?: false) }
    var stateQuery by rememberSaveable { mutableStateOf(saved?.state?.takeIf { it.isNotBlank() } ?: defaultState.name) }
    var districtQuery by rememberSaveable { mutableStateOf(saved?.district?.takeIf { it.isNotBlank() } ?: defaultDistrict.name) }
    var town by rememberSaveable { mutableStateOf(saved?.town ?: "") }
    var abroadQuery by rememberSaveable { mutableStateOf(if (saved != null && saved.abroad) saved.city else Places.ABROAD[0].name) }
    var cityName by rememberSaveable { mutableStateOf(saved?.city ?: (defaultDistrict.name + ", " + defaultState.name)) }
    var latS by rememberSaveable { mutableStateOf(saved?.lat ?: defaultDistrict.lat.toString()) }
    var lonS by rememberSaveable { mutableStateOf(saved?.lon ?: defaultDistrict.lon.toString()) }
    var tzS by rememberSaveable { mutableStateOf(saved?.tz ?: Places.INDIA_TZ.toString()) }
    var calcKey by rememberSaveable { mutableIntStateOf(if (saved != null) 1 else 0) }
    val res = remember(calcKey) {
        if (calcKey == 0) null else {
            val la = latS.toDoubleOrNull(); val lo = lonS.toDoubleOrNull(); val tz = tzS.toDoubleOrNull()
            if (la == null || lo == null || tz == null) null else Astro.compute(dob, hh + mm / 60.0, tz, la, lo)
        }
    }
    val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", L.LOCALES[lang])

    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(L.t("jaathagam", lang), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        OutlinedButton(onClick = { pickDate(ctx, dob, LocalDate.of(1900, 1, 1), LocalDate.now()) { dobDay = it.toEpochDay() } }, modifier = Modifier.fillMaxWidth()) {
            Text(L.t("dob", lang) + ":  " + dob.format(fmt))
        }
        OutlinedButton(onClick = { TimePickerDialog(ctx, { _, h, m -> hh = h; mm = m }, hh, mm, false).show() }, modifier = Modifier.fillMaxWidth()) {
            Text(L.t("tob", lang) + ":  %02d:%02d".format(hh, mm))
        }
        Text(L.t("country", lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = !abroad, onClick = { abroad = false }, label = { Text(L.t("india", lang)) }, modifier = Modifier.weight(1f))
            FilterChip(selected = abroad, onClick = { abroad = true }, label = { Text(L.t("abroad", lang)) }, modifier = Modifier.weight(1f))
        }
        if (!abroad) {
            val stateObj = Places.INDIA.firstOrNull { it.name == stateQuery }
            SearchableField(L.t("state", lang), stateQuery, { stateQuery = it }, Places.INDIA.map { it.name }) { picked ->
                stateQuery = picked; districtQuery = ""
            }
            SearchableField(L.t("district", lang), districtQuery, { districtQuery = it }, stateObj?.districts?.map { it.name } ?: emptyList()) { picked ->
                districtQuery = picked
                val dist = stateObj?.districts?.firstOrNull { it.name == picked }
                if (dist != null && stateObj != null) {
                    cityName = dist.name + ", " + stateObj.name
                    latS = dist.lat.toString(); lonS = dist.lon.toString(); tzS = Places.INDIA_TZ.toString()
                }
            }
            OutlinedTextField(town, { town = it }, label = { Text(L.t("town", lang), maxLines = 1) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        } else {
            SearchableField(L.t("city", lang), abroadQuery, { abroadQuery = it }, Places.ABROAD.map { it.name }) { picked ->
                abroadQuery = picked
                val place = Places.ABROAD.firstOrNull { it.name == picked }
                if (place != null) { cityName = place.name; latS = place.lat.toString(); lonS = place.lon.toString(); tzS = place.tz.toString() }
            }
        }
        Text(
            L.t("selected", lang) + ":  " + cityName + (if (!abroad && town.isNotBlank()) " ($town)" else ""),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(latS, { latS = it }, label = { Text(L.t("lat", lang), maxLines = 1) }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(lonS, { lonS = it }, label = { Text(L.t("lon", lang), maxLines = 1) }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(tzS, { tzS = it }, label = { Text(L.t("tz", lang), maxLines = 1) }, singleLine = true, modifier = Modifier.weight(0.7f))
        }
        Button(onClick = {
            if (latS.toDoubleOrNull() != null && lonS.toDoubleOrNull() != null && tzS.toDoubleOrNull() != null) {
                store.birth = Store.Birth(
                    dob, hh, mm, cityName, latS, lonS, tzS,
                    abroad, if (abroad) "" else stateQuery, if (abroad) "" else districtQuery, if (abroad) "" else town
                )
                calcKey++
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(L.t("calc", lang)) }

        val j = res
        if (j != null) {
            val moonR = Astro.sign(j.pl[Astro.MOON]); val ascR = Astro.sign(j.asc)
            LaunchedEffect(moonR) { onMyRaasi(moonR) }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(L.t("raasi", lang) + ": " + L.GLYPH[moonR] + " " + L.RAASI[lang][moonR], fontWeight = FontWeight.Bold)
                    Text(L.t("nak", lang) + ": " + L.NAK[lang][j.nak] + " (" + L.t("pada", lang) + " " + j.pada + ")", fontWeight = FontWeight.Bold)
                    Text(L.t("lagnam", lang) + ": " + L.GLYPH[ascR] + " " + L.RAASI[lang][ascR] + "  " + deg(j.asc), fontWeight = FontWeight.Bold)
                }
            }
            SharePdfButton(j, store, lang)
            Text(L.t("chart", lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            SouthChart(j, lang)
            Text(L.f("retroNote", lang, L.RETRO[lang]), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(L.t("planets", lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            for (i in 0..8) {
                val r = Astro.sign(j.pl[i])
                val n = Astro.nakshatra(j.pl[i])
                val retro = if (j.retro[i] && i != Astro.RAHU && i != Astro.KETU) " " + L.RETRO[lang] else ""
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(L.PLANET[lang][i] + retro, Modifier.weight(1.3f))
                    Text(L.RAASI[lang][r] + " " + deg(j.pl[i]), Modifier.weight(1.6f), fontSize = 13.sp)
                    Text(L.NAK[lang][n], Modifier.weight(1.4f), fontSize = 13.sp, textAlign = TextAlign.End)
                }
            }
            Text(L.t("dasha", lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            val df = DateTimeFormatter.ofPattern("MMM yyyy", L.LOCALES[lang])
            val today = LocalDate.now()
            j.dasha.forEach { d ->
                val cur = !today.isBefore(d.start) && today.isBefore(d.end)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text((if (cur) "▶ " else "") + L.PLANET[lang][d.lord], fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal)
                    Text(d.start.format(df) + " – " + d.end.format(df), fontSize = 13.sp, fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal)
                }
            }
            j.dasha.firstOrNull { !today.isBefore(it.start) && today.isBefore(it.end) }?.let { d ->
                Text(L.t("bhukti", lang) + " (" + L.PLANET[lang][d.lord] + ")", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                d.bhukti.filter { it.end.isAfter(d.start) }.forEach { b ->
                    val cur = !today.isBefore(b.start) && today.isBefore(b.end)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text((if (cur) "▶ " else "   ") + L.PLANET[lang][d.lord] + " – " + L.PLANET[lang][b.lord], fontSize = 13.sp, fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal)
                        Text(maxOf(b.start, d.start).format(df) + " – " + b.end.format(df), fontSize = 13.sp, fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            Text(L.t("note", lang), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** "Share as PDF" for the calculated jaathagam. Builds the file off the main thread, then opens the share sheet. */
@Composable
fun SharePdfButton(j: Astro.Jaatha, store: Store, lang: Int) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    Button(
        onClick = {
            val birth = store.birth
            if (birth == null) {
                Toast.makeText(ctx, L.t("pdfFail", lang), Toast.LENGTH_SHORT).show()
                return@Button
            }
            busy = true
            scope.launch {
                val file = withContext(Dispatchers.Default) {
                    runCatching { JaathagamPdf.write(ctx.applicationContext, j, birth, lang) }.getOrNull()
                }
                busy = false
                if (file == null) {
                    Toast.makeText(ctx, L.t("pdfFail", lang), Toast.LENGTH_SHORT).show()
                } else {
                    try {
                        JaathagamPdf.share(ctx, file, L.t("shareVia", lang))
                    } catch (e: Exception) {
                        Toast.makeText(ctx, L.t("noApp", lang), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        },
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = LocalContentColor.current)
        else PdfGlyph(LocalContentColor.current)
        Spacer(Modifier.width(10.dp))
        Text(L.t("sharePdf", lang))
    }
}

/** Small hand-drawn document mark (page with a folded corner and two text lines), no icon font. */
@Composable
fun PdfGlyph(tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val s = size.minDimension; val sw = s * 0.09f
        val l = s * 0.18f; val r = s * 0.82f; val t = s * 0.06f; val b = s * 0.94f; val f = s * 0.26f
        drawLine(tint, Offset(l, t), Offset(r - f, t), sw, StrokeCap.Round)
        drawLine(tint, Offset(r - f, t), Offset(r, t + f), sw, StrokeCap.Round)
        drawLine(tint, Offset(r, t + f), Offset(r, b), sw, StrokeCap.Round)
        drawLine(tint, Offset(r, b), Offset(l, b), sw, StrokeCap.Round)
        drawLine(tint, Offset(l, b), Offset(l, t), sw, StrokeCap.Round)
        drawLine(tint, Offset(r - f, t), Offset(r - f, t + f), sw, StrokeCap.Round)
        drawLine(tint, Offset(r - f, t + f), Offset(r, t + f), sw, StrokeCap.Round)
        drawLine(tint, Offset(s * 0.32f, s * 0.56f), Offset(s * 0.68f, s * 0.56f), sw, StrokeCap.Round)
        drawLine(tint, Offset(s * 0.32f, s * 0.74f), Offset(s * 0.6f, s * 0.74f), sw, StrokeCap.Round)
    }
}

@Composable
fun SouthChart(j: Astro.Jaatha, lang: Int) {
    val grid = arrayOf(intArrayOf(11, 0, 1, 2), intArrayOf(10, -1, -1, 3), intArrayOf(9, -1, -1, 4), intArrayOf(8, 7, 6, 5))
    val line = MaterialTheme.colorScheme.outline
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val s = maxWidth / 4
        for (row in 0..3) for (col in 0..3) {
            val rs = grid[row][col]
            if (rs >= 0) {
                val items = (0..8).filter { Astro.sign(j.pl[it]) == rs }
                    .map { L.ABBR[lang][it] + if (j.retro[it] && it != Astro.RAHU && it != Astro.KETU) "ᴿ" else "" }.toMutableList()
                if (Astro.sign(j.asc) == rs) items.add(0, L.LAGNA_ABBR[lang])
                Box(Modifier.offset(s * col, s * row).size(s).border(1.dp, line).padding(3.dp)) {
                    Text(L.GLYPH[rs], fontSize = 10.sp, color = line)
                    Text(items.joinToString(" "), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center), textAlign = TextAlign.Center)
                }
            }
        }
        Box(Modifier.offset(s, s).size(s * 2).border(1.dp, line), contentAlignment = Alignment.Center) {
            Text(L.t("chart", lang), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun SettingsScreen(lang: Int, theme: Int, onLang: (Int) -> Unit, onTheme: (Int) -> Unit) {
    var showPolicy by rememberSaveable { mutableStateOf(false) }
    if (showPolicy) {
        PrivacyScreen(lang) { showPolicy = false }
        return
    }
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(L.t("settings", lang), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text(L.t("lang", lang), fontWeight = FontWeight.Bold)
        L.ORDER.forEach { i ->
            Row(Modifier.fillMaxWidth().clickable { onLang(i) }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = lang == i, onClick = { onLang(i) })
                Text(L.NAMES[i], fontSize = 17.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(L.t("theme", lang), fontWeight = FontWeight.Bold)
        listOf(0 to "system", 1 to "light", 2 to "dark").forEach { (v, k) ->
            Row(Modifier.fillMaxWidth().clickable { onTheme(v) }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = theme == v, onClick = { onTheme(v) })
                Text(L.t(k, lang), fontSize = 17.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        MoreSection(lang) { showPolicy = true }
        Spacer(Modifier.height(8.dp))
    }
}
