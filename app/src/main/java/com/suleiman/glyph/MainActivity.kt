package com.suleiman.glyph

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Violet = Color(0xFFB58CFF)
private val Bg = Color(0xFF090611)
private val Panel = Color(0xFF171126)
private val Muted = Color(0xFFB9AECF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GlyphApp() }
    }
}

@Composable private fun GlyphApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Studio") }
    var font by remember { mutableStateOf(GlyphPrefs.get(context, "font_style", "DISPLAY")) }
    var size by remember { mutableFloatStateOf(GlyphPrefs.getInt(context, "clock_size", 104).toFloat()) }
    var placement by remember { mutableStateOf(GlyphPrefs.get(context, "placement", "CENTER")) }
    var showDate by remember { mutableStateOf(GlyphPrefs.getBoolean(context, "show_date", true)) }
    var showSeconds by remember { mutableStateOf(GlyphPrefs.getBoolean(context, "show_seconds", false)) }
    var is24 by remember { mutableStateOf(GlyphPrefs.getBoolean(context, "24_hour", false)) }
    var showSignature by remember { mutableStateOf(GlyphPrefs.getBoolean(context, "show_signature", false)) }
    var glowEnabled by remember { mutableStateOf(GlyphPrefs.getBoolean(context, "glow_enabled", true)) }
    var selectedColor by remember { mutableIntStateOf(GlyphPrefs.getInt(context, "clock_color", AndroidColor.rgb(202,168,255))) }
    var showFonts by remember { mutableStateOf(false) }
    var clockNow by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) { while (true) { clockNow = LocalDateTime.now(); delay(1_000) } }
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            try { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            GlyphPrefs.put(context, "wallpaper_uri", it.toString())
        }
    }
    fun persist() {
        GlyphPrefs.put(context, "font_style", font)
        GlyphPrefs.put(context, "clock_size", size.toInt())
        GlyphPrefs.put(context, "placement", placement)
        GlyphPrefs.put(context, "show_date", showDate)
        GlyphPrefs.put(context, "show_seconds", showSeconds)
        GlyphPrefs.put(context, "24_hour", is24)
        GlyphPrefs.put(context, "show_signature", showSignature)
        GlyphPrefs.put(context, "clock_color", selectedColor)
        GlyphPrefs.put(context, "glow_enabled", glowEnabled)
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Violet, background = Bg, surface = Panel, onSurface = Color.White)) {
        Column(Modifier.fillMaxSize().background(Bg)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("GLYPH", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                    Text("TIME, SHAPED BY YOU", color = Violet, fontSize = 9.sp, letterSpacing = 2.sp)
                }
                Box(Modifier.size(42.dp).background(Panel, CircleShape), contentAlignment = Alignment.Center) {
                    Text("✦", color = Violet, fontSize = 22.sp)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Studio", "Presets", "Profiles").forEach { label ->
                    Box(Modifier.weight(1f).background(if (tab == label) Violet.copy(alpha = .18f) else Panel, RoundedCornerShape(14.dp))
                        .clickable { tab = label }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = if (tab == label) Violet else Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            when (tab) {
                "Studio" -> LazyColumn(Modifier.weight(1f).padding(horizontal = 18.dp), contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item { PreviewCard(font, size, placement, selectedColor, showDate, is24, showSeconds, clockNow, glowEnabled) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ActionButton("Choose wallpaper", Modifier.weight(1f)) { wallpaperPicker.launch(arrayOf("image/*")) }
                            ActionButton("Apply clock", Modifier.weight(1f), true) {
                                persist()
                                try {
                                    context.startActivity(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                                        .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, GlyphWallpaperService::class.java)))
                                } catch (_: Exception) { }
                            }
                        }
                    }
                    item { Section("TYPOGRAPHY") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Font family", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(fontLabel(font), color = Muted, fontSize = 12.sp)
                            }
                            Text("Browse 40+", color = Violet, modifier = Modifier.clickable { showFonts = true })
                        }
                    } }
                    item { Section("CLOCK SIZE") {
                        Text("${size.toInt()} dp", color = Violet, fontSize = 13.sp)
                        Slider(value = size, onValueChange = { size = it }, valueRange = 54f..164f)
                    } }
                    item { Section("PLACEMENT") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("TOP", "CENTER", "BOTTOM").forEach { p ->
                                Choice(p.lowercase().replaceFirstChar { it.uppercase() }, placement == p, Modifier.weight(1f)) { placement = p }
                            }
                        }
                    } }
                    item { Section("DISPLAY") {
                        ToggleLine("Show date", showDate) { showDate = it }
                        ToggleLine("Show seconds", showSeconds) { showSeconds = it }
                        ToggleLine("24-hour clock", is24) { is24 = it }
                        ToggleLine("GLYPH signature", showSignature) { showSignature = it }
                        ToggleLine("Violet glow", glowEnabled) { glowEnabled = it }
                    } }
                    item { Section("COLOUR") {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(0xFFCAA8FF, 0xFFFFFFFF, 0xFFB6F3E2, 0xFFFFC6E7, 0xFF9DC7FF, 0xFFFFD58A, 0xFFB5FF9C).forEach { c ->
                                Box(Modifier.size(34.dp).background(Color(c), CircleShape)
                                    .border(if (selectedColor == c.toInt()) 3.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { selectedColor = c.toInt() })
                            }
                        }
                    } }
                    item { Section("WALLPAPER INTELLIGENCE") {
                        Text("GLYPH samples the selected image beneath each character and subtly adjusts each glyph's width and height for a wallpaper-aware finish.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                        Text(if (GlyphPrefs.get(context, "wallpaper_uri", "").isNotBlank()) "Custom wallpaper selected" else "Choose an image to create a custom clock scene", color = Violet, fontSize = 11.sp)
                    } }
                    item { ActionButton("Save changes", Modifier.fillMaxWidth(), true) { persist() } }
                    item { Text("GLYPH © 2026  •  Crafted by suleiman_cr7", color = Muted.copy(alpha = .65f), fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(12.dp), textAlign = TextAlign.Center) }
                }
                "Presets" -> LazyColumn(Modifier.weight(1f).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(presetNames) { p ->
                        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).clickable {
                            font = p.second; selectedColor = p.third; persist()
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.first, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("${fontLabel(p.second)} • adaptive type", color = Muted, fontSize = 12.sp)
                            }
                            Text("Aa  12:45", color = Color(p.third), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                else -> Column(Modifier.weight(1f).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Section("YOUR GLYPH PROFILES") {
                        Text("Save your current clock personality locally.", color = Muted, fontSize = 13.sp)
                        ActionButton("Save current as profile", Modifier.fillMaxWidth(), true) {
                            persist(); GlyphPrefs.put(context, "profile_saved", true)
                        }
                        Text(if (GlyphPrefs.getBoolean(context, "profile_saved", false)) "✓ Current studio settings saved locally" else "No saved profiles yet", color = Violet, fontSize = 12.sp)
                    }
                }
            }
        }
        if (showFonts) Dialog(onDismissRequest = { showFonts = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = Panel, modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp)) {
                Column(Modifier.padding(20.dp)) {
                    Text("TYPE LIBRARY", color = Violet, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Choose a typographic voice", color = Color.White, fontSize = 18.sp)
                    LazyColumn(Modifier.weight(1f, false)) {
                        items(fontOptions) { f ->
                            Row(Modifier.fillMaxWidth().clickable { font = f.second; showFonts = false }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text(f.first, color = Color.White); Text(f.second, color = Muted, fontSize = 11.sp) }
                                Text("12:45", color = Violet, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun PreviewCard(font: String, size: Float, placement: String, color: Int, date: Boolean, is24: Boolean, seconds: Boolean, now: LocalDateTime, glow: Boolean) {
    val hour = now.format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", Locale.getDefault())) +
        if (seconds) now.format(DateTimeFormatter.ofPattern(":ss")) else ""
    val dateText = now.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())).uppercase(Locale.getDefault())
    Column(Modifier.fillMaxWidth().height(260.dp).background(Color(0xFF151027), RoundedCornerShape(26.dp))
        .border(1.dp, Color(0xFF6843A4).copy(alpha = .5f), RoundedCornerShape(26.dp)).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("LIVE PREVIEW", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(if (placement == "TOP") 5.dp else 20.dp))
        if (date) Text(dateText, color = Color(0xFFD7C4F5), fontSize = 13.sp, letterSpacing = 1.sp)
        Text(hour, color = Color(color), fontSize = (size * .48f).coerceIn(28f, 70f).sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
        Text("${fontLabel(font)}  •  ${placement.lowercase(Locale.getDefault())}", color = Muted, fontSize = 10.sp)
        Text(if (glow) "✦  VIOLET GLOW ON" else "✦  GLOW OFF", color = Violet.copy(alpha = .7f), fontSize = 9.sp)
    }
}

@Composable private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = Muted, fontSize = 9.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
        content()
    }
}
@Composable private fun ActionButton(text: String, modifier: Modifier = Modifier, primary: Boolean = false, onClick: () -> Unit) {
    Box(modifier.height(48.dp).background(if (primary) Violet else Panel, RoundedCornerShape(15.dp))
        .border(1.dp, if (primary) Violet else Violet.copy(alpha = .3f), RoundedCornerShape(15.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, color = if (primary) Bg else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
@Composable private fun Choice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.background(if (selected) Violet.copy(alpha = .2f) else Bg, RoundedCornerShape(12.dp))
        .border(1.dp, if (selected) Violet else Color.Transparent, RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (selected) Violet else Muted, fontSize = 12.sp)
    }
}
@Composable private fun ToggleLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
        Switch(checked, onCheckedChange = onChange)
    }
}

private val fontOptions = listOf(
    "Display Bold" to "DISPLAY", "Editorial Serif" to "SERIF", "Technical Mono" to "MONO",
    "Air Light" to "LIGHT", "Ultra Thin" to "THIN", "Soft Rounded" to "ROUNDED",
    "Condensed Impact" to "CONDENSED", "Heavy Black" to "BLACK", "Italic Motion" to "ITALIC"
) + listOf("Neo Grotesk", "Geometric", "Humanist", "Classic Sans", "Modern Serif", "Slab Serif", "Elegant Thin", "Wide Display", "Compact", "Minimal", "Futurist", "Soft", "Sharp", "Tall", "Poster", "Editorial", "Digital", "Terminal", "Rounded Light", "Bold Italic", "Narrow Bold", "Classic Mono", "Neo Serif", "Grotesk Heavy", "Airy", "Extended", "Signature", "Retro", "Avant Garde", "Clean", "Sculpted")
    .mapIndexed { i, n -> n to listOf("DISPLAY", "SERIF", "MONO", "LIGHT", "THIN", "ROUNDED", "CONDENSED", "BLACK", "ITALIC")[i % 9] }
private val presetNames = listOf(
    "Moonlit" to "DISPLAY", "Afterglow" to "LIGHT", "Nocturne" to "SERIF", "Orbit" to "MONO", "Velvet" to "THIN",
    "Eclipse" to "BLACK", "Daydream" to "ROUNDED", "Voltage" to "CONDENSED", "Stardust" to "ITALIC", "Lavender Haze" to "SERIF",
    "Midnight Run" to "DISPLAY", "Soft Focus" to "LIGHT", "Analog" to "MONO", "Aurora" to "THIN", "Neon Bloom" to "BLACK",
    "Celestial" to "ROUNDED", "Monolith" to "CONDENSED", "Dreamscape" to "ITALIC", "Obsidian" to "SERIF", "Lunar" to "DISPLAY",
    "Velour" to "LIGHT", "Prism" to "MONO", "After Hours" to "BLACK", "Silhouette" to "THIN", "Supernova" to "ROUNDED"
).mapIndexed { i, p -> Triple(p.first, p.second, listOf(0xFFCAA8FF, 0xFFFFFFFF, 0xFFB6F3E2, 0xFFFFC6E7, 0xFF9DC7FF, 0xFFFFD58A, 0xFFB5FF9C)[i % 7].toInt()) }
private fun fontLabel(key: String) = fontOptions.firstOrNull { it.second == key }?.first ?: key
