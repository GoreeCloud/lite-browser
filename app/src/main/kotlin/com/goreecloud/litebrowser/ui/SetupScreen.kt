package com.goreecloud.litebrowser.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goreecloud.litebrowser.LiteBrowserApp
import com.goreecloud.litebrowser.MainActivity
import com.goreecloud.litebrowser.core.Isolation
import com.goreecloud.litebrowser.data.Guide
import com.goreecloud.litebrowser.data.IconStore
import com.goreecloud.litebrowser.data.Shortcuts
import com.goreecloud.ui.material3.*

/** The first-run guide: a welcome and three short steps that end with a real app. Everything in it can be skipped. */
@Composable
fun SetupScreen(host: LiteBrowserApp, activity: MainActivity, snack: SnackbarHostState) {
    val guide = host.guide; val place = guide.setup; val step = place.substringBefore('|'); val kept = place.substringAfter('|', "")
    val site = rememberSiteLookup(if (step == "site") kept else "")
    var signingIn by remember { mutableStateOf(false) }
    var isolation by remember { mutableStateOf(Isolation.OWN) }; var space by remember { mutableStateOf("") }
    val done = { guide.at(Guide.DONE) }
    val night = isNight(); val art = artColors()
    val app = if (step == "ready") host.library.find(kept) else null
    LaunchedEffect(step, night) { activity.matchSystemBars(night || step.isEmpty()) }
    DisposableEffect(night) { onDispose { activity.matchSystemBars(night) } }

    when {
        step.isEmpty() -> Welcome(art, { guide.at("site|") }, done, rememberRestore(host, snack) { done() })
        step == "ready" && app != null -> {
            BackHandler(onBack = done)
            val face = remember(app.id, host.icons.revision) { IconStore.face(host.icons.tile(app)).asImageBitmap() }
            Page(3, art, done, { window(66f, 112f, 186f, 190f, art.back, art.dot); window(112f, 134f, 216f, 220f, art.front, art.dot, 34f, art.band); face(face, 172f, 172f, 96f) }, {
                Heading("${app.name} is ready", "It opens in its own window from now on.")
                Spacer(Modifier.height(18.dp))
                if (app.blockTrackers) Fact(Glyphs.Shield, "Trackers are blocked from the start")
                Fact(Glyphs.Lock, "Camera, microphone and location only after you say yes")
                Fact(Glyphs.Home, "Your apps and sign-ins stay on this phone")
            }) {
                GoreeExpressiveButton("Open ${app.name}", { done(); activity.startActivity(Shortcuts.intent(activity, app.id)) }, Modifier.fillMaxWidth())
                GoreeExpressiveButton("Go to my library", done, Modifier.fillMaxWidth(), GoreeButtonVariant.Quiet)
            }
        }
        signingIn && site.preview != null -> {
            BackHandler { signingIn = false }
            Page(2, art, { signingIn = false }, {
                window(34f, 120f, 152f, 150f, art.back, art.dot, 28f); lines(Drawn.Key, 78f, 168f, 66f, if (night) Color(0xFFFFD9C4) else art.onBand, 2f)
                window(204f, 120f, 152f, 150f, art.front, art.dot, 28f); lines(Drawn.Key, 248f, 168f, 66f, if (night) Color(0xFF2A1005) else art.dot, 2f)
            }, {
                Heading("Who shares its sign-in?", "You can change this later for every app.")
                Spacer(Modifier.height(8.dp))
                IsolationPicker(isolation, space, emptyList(), { isolation = it }, { space = it }, shared = false)
            }) {
                GoreeExpressiveButton("Continue", { guide.at("ready|" + site.create(host, isolation, space).id) }, Modifier.fillMaxWidth(), enabled = isolation != Isolation.SPACE || space.isNotBlank())
            }
        }
        else -> {
            BackHandler { guide.at("") }
            val p = site.preview; val face = remember(p, site.name) { p?.let { IconStore.face(IconStore.render(it.icon, site.name, it.accent)).asImageBitmap() } }
            Page(1, art, { guide.at("") }, {
                window(44f, 118f, 190f, 190f, art.back, art.dot); window(132f, 128f, 226f, 200f, art.front, art.dot, 30f, art.band)
                drawRoundRect(if (night) art.mid.copy(alpha = .35f) else art.band, Offset(152f, 166f), Size(186f, 28f), CornerRadius(14f))
                if (face != null) face(face, 209f, 208f, 72f) else drawRoundRect(if (night) art.onBand.copy(alpha = .9f).compositeOver(art.front) else Color(0xFFD98A66), Offset(211f, 208f), Size(68f, 68f), CornerRadius(20f), Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f))))
            }, {
                Heading("Which site first?", "A website, or a server in your home. Lite Browser finds its name and icon.")
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(site.address, { site.type(it) }, Modifier.fillMaxWidth(), label = { Text("Address") }, placeholder = { Text("example.com or 192.168.1.20:8096") }, isError = site.error != null,
                    supportingText = site.error?.let { { Row { Glyph(Glyphs.Warning, size = 18.dp); Spacer(Modifier.width(8.dp)); Text(it) } } }, singleLine = true, shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { site.look() }))
                if (p != null && face != null) Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.Image(face, null, Modifier.size(60.dp)); Spacer(Modifier.width(16.dp))
                    Column { Text(site.name, style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(3.dp)); ConnectionNote(p) }
                }
            }) {
                GoreeExpressiveButton(if (site.error != null) "Try again" else "Continue", { if (p == null) site.look() else { guide.at("site|" + site.address.trim()); signingIn = true } }, Modifier.fillMaxWidth(), enabled = site.address.isNotBlank(), busyLabel = "Reading the site".takeIf { site.busy })
                GoreeExpressiveButton("Do this later", done, Modifier.fillMaxWidth(), GoreeButtonVariant.Quiet)
            }
        }
    }
}

@Composable
private fun Welcome(art: ArtColors, start: () -> Unit, skip: () -> Unit, restore: () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize().background(art.ground)) {
    val wide = maxWidth > maxHeight && maxWidth > 560.dp; val tall = maxHeight
    @Composable fun picture(m: Modifier) = Canvas(m.clipToBounds()) {
        val s = maxOf(size.width / 390, size.height / 620)
        withTransform({ translate(0f, minOf(size.height - 452 * s, 40 * s)); scale(s, s, Offset.Zero) }) {
            window(-38f, 74f, 214f, 176f, art.far, art.dot); tile(Drawn.News, 54f, 136f, 76f, Color(0xFFBE123C), Color.White)
            window(196f, 52f, 236f, 168f, art.mid, art.dot); tile(Drawn.Movies, 262f, 106f, 76f, Color(0xFF4338CA), Color.White)
            window(-20f, 262f, 156f, 184f, art.mid, art.dot, 30f, art.ground); tile(Drawn.Notes, 36f, 324f, 70f, Color(0xFFFCD34D), Color(0xFF3B2F05))
            window(118f, 184f, 236f, 236f, art.front, art.dot, 36f, art.ground); tile(Drawn.Photos, 186f, 250f, 104f, Color(0xFF0F766E), Color.White)
        }
    }
    @Composable fun words(m: Modifier) = Column(m.verticalScroll(rememberScrollState()).padding(horizontal = 28.dp)) {
        Text("Every site,\nits own app", color = art.ink, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = (-.8).sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading(); contentDescription = "Every site, its own app" })
        Spacer(Modifier.height(14.dp))
        Text("Give a website or your own server its own window, icon and sign-in. No account, no ads, nothing to unlock.", color = art.ink.copy(alpha = .95f), style = MaterialTheme.typography.bodyLarge)
    }
    @Composable fun actions() = Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 10.dp)) {
        Button(start, Modifier.fillMaxWidth().heightIn(min = 56.dp), colors = ButtonDefaults.buttonColors(art.front, if (art.front == Color.White) art.onBand else Color(0xFF2A1005)), shape = CircleShape) { Text("Set up in 3 short steps", style = MaterialTheme.typography.titleMedium) }
        Row(Modifier.fillMaxWidth()) {
            TextButton(restore, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Restore a backup", color = art.ink) }
            TextButton(skip, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Skip setup", color = art.ink) }
        }
    }
    if (wide) Row(Modifier.fillMaxSize()) { picture(Modifier.weight(.45f).fillMaxHeight()); Column(Modifier.weight(.55f).fillMaxHeight().safeDrawingPadding(), Arrangement.Center) { words(Modifier.weight(1f, fill = false)); actions() } }
    else Column(Modifier.fillMaxSize()) { val big = LocalDensity.current.fontScale > 1.3f; picture(Modifier.fillMaxWidth().height(tall * if (big) .3f else .55f)); words(Modifier.weight(1f).padding(top = 10.dp)); Column(Modifier.navigationBarsPadding()) { actions() } }
}

/** One step: a picture that runs into the page, the question, and its buttons. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Page(n: Int, art: ArtColors, back: () -> Unit, picture: DrawScope.() -> Unit, content: @Composable ColumnScope.() -> Unit, foot: @Composable ColumnScope.() -> Unit) = BoxWithConstraints(Modifier.fillMaxSize().background(GoreeCloudTheme.colors.canvas).imePadding()) {
    val wide = maxWidth > maxHeight && maxWidth > 560.dp; val picked = minOf(maxWidth * .75f, maxHeight * .37f); val typing = WindowInsets.isImeVisible; val big = LocalDensity.current.fontScale > 1.3f
    @Composable fun band(m: Modifier, drawn: Boolean) = Box(m.background(art.band).clipToBounds()) {
        if (drawn) Canvas(Modifier.matchParentSize()) { val s = minOf(size.width / 390, size.height / 292); withTransform({ translate((size.width - 390 * s) / 2, size.height - 292 * s); scale(s, s, Offset.Zero) }) { picture() } }
        Row(Modifier.statusBarsPadding().padding(start = 10.dp, end = 28.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(back, Modifier.size(48.dp)) { Glyph(Glyphs.Back, "Back", tint = art.onBand) }
            Row(Modifier.weight(1f).padding(horizontal = 10.dp).semantics { contentDescription = "Step $n of 3" }, Arrangement.spacedBy(6.dp)) { repeat(3) { i -> Box(Modifier.weight(1f).height(5.dp).background(if (i < n) MaterialTheme.colorScheme.primary else art.track, CircleShape)) } }
            Text("$n of 3", color = art.onBand, style = MaterialTheme.typography.labelLarge)
        }
    }
    @Composable fun page(m: Modifier) = Column(m) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 12.dp)) { content() }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 10.dp).navigationBarsPadding(), Arrangement.spacedBy(4.dp)) { foot() }
    }
    if (wide) Row(Modifier.fillMaxSize()) { band(Modifier.weight(.42f).fillMaxHeight(), !typing); page(Modifier.weight(.58f).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Top))) }
    else Column(Modifier.fillMaxSize()) { val drawn = !typing && !big; band(Modifier.fillMaxWidth().then(if (drawn) Modifier.height(picked) else Modifier), drawn); page(Modifier.weight(1f)) }
}

@Composable
private fun Heading(title: String, text: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(8.dp)); Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Fact(image: ImageVector, words: String) = Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
    Glyph(image, size = 26.dp, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(16.dp)); Text(words, style = MaterialTheme.typography.bodyLarge)
}
