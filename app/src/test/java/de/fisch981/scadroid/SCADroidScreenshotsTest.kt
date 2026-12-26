package de.fisch981.scadroid

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.fisch981.scadroid.engine.TriangleMesh
import de.fisch981.scadroid.engine.Vector3
import de.fisch981.scadroid.model.CustomizerParam
import de.fisch981.scadroid.model.RenderState
import de.fisch981.scadroid.ui.SCADroidContent
import de.fisch981.scadroid.ui.editor.EditorSymbolToolbar
import de.fisch981.scadroid.ui.i18n.AppLanguage
import de.fisch981.scadroid.ui.i18n.LanguageManager
import de.fisch981.scadroid.ui.i18n.LocalStrings
import de.fisch981.scadroid.ui.motion.LocalStaticSnapshotMode
import de.fisch981.scadroid.ui.theme.DarkBackground
import de.fisch981.scadroid.ui.theme.SCADroidTheme
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

class SCADroidScreenshotsTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6,
        theme = "android:Theme.Material.NoActionBar"
    )

    private fun assumeRecording() {
        val isRecording = System.getProperty("paparazzi.test.record") == "true"
        Assume.assumeTrue("Run via :app:recordPaparazziDebug to regenerate screenshots", isRecording)
    }

    private val sampleCode = """
        // Parametrisches Elektronik-Gehäuse
        breite = 60; // [30:120]
        tiefe = 40; // [20:100]
        hoehe = 22; // [10:60]
        wand = 2.4; // [1.2:0.2:5]
        radius = 4; // [1:12]
        lueftung = true;

        ${'$'}fn = 48;

        module gehaeuse() {
            difference() {
                linear_extrude(height = hoehe)
                    offset(r = radius)
                        square([breite, tiefe], center = true);
                translate([0, 0, wand])
                    linear_extrude(height = hoehe)
                        offset(r = max(0.5, radius - wand))
                            square([breite - 2*wand, tiefe - 2*wand], center = true);
                if (lueftung) {
                    for (x = [-18:6:18])
                        translate([x, 0, hoehe/2])
                            cube([2.2, tiefe + 10, hoehe * 0.45], center = true);
                }
            }
        }

        color("#E5A93C") gehaeuse();
    """.trimIndent()

    private val sampleParams = listOf(
        CustomizerParam.NumberParam(
            name = "breite",
            label = "Breite (mm)",
            value = 60.0,
            min = 30.0,
            max = 120.0,
            step = 1.0
        ),
        CustomizerParam.NumberParam(
            name = "tiefe",
            label = "Tiefe (mm)",
            value = 40.0,
            min = 20.0,
            max = 100.0,
            step = 1.0
        ),
        CustomizerParam.NumberParam(
            name = "hoehe",
            label = "Höhe (mm)",
            value = 22.0,
            min = 10.0,
            max = 60.0,
            step = 1.0
        ),
        CustomizerParam.NumberParam(
            name = "wand",
            label = "Wandstärke (mm)",
            value = 2.4,
            min = 1.2,
            max = 5.0,
            step = 0.2
        ),
        CustomizerParam.BooleanParam(
            name = "lueftung",
            label = "Lüftungsschlitze",
            value = true
        )
    )

    private val sampleLogs = """
        [INFO] OpenSCAD WASM Engine bereit (Manifold CSG Backend)
        [INFO] Parse Datei: gehaeuse.scad (29 Zeilen)
        [INFO] Customizer-Parameter erkannt: 5
        [INFO] Starte Geometrie-Berechnung (--backend=Manifold)...
        [CSG]  linear_extrude(height = 22.0) -> 392 Dreiecke
        [CSG]  offset(r = 4.0) -> 96 Konturpunkte
        [CSG]  difference() mit 7 Lüftungsschlitzen angewendet
        [INFO] Manifold-Prüfung: Wasserdicht (2-manifold) ✓
        [INFO] Geometrie-Export: Binäres STL (142.8 KB)
        [INFO] Dreiecke: 2.856 | Vertices: 1.430
        [INFO] Abmessungen: 68 x 48 x 22 mm
        [OK]   Render abgeschlossen in 184 ms
    """.trimIndent()

    private val sampleMesh = TriangleMesh(
        vertexBuffer = FloatBuffer.allocate(1),
        normalBuffer = FloatBuffer.allocate(1),
        colorBuffer = FloatBuffer.allocate(1),
        vertexCount = 1430,
        triangleCount = 2856,
        minBound = Vector3(-34f, -24f, 0f),
        maxBound = Vector3(34f, 24f, 22f)
    )

    private fun renderAppSnapshot(
        selectedTab: Int,
        menuExpanded: Boolean = false
    ) {
        val strings = LanguageManager.resolveStrings(AppLanguage.GERMAN)
        paparazzi.snapshot {
            SCADroidTheme {
                CompositionLocalProvider(
                    LocalStrings provides strings,
                    LocalStaticSnapshotMode provides true
                ) {
                    val snackbarHostState = remember { SnackbarHostState() }
                    SCADroidContent(
                        code = sampleCode,
                        currentFileName = "gehaeuse.scad",
                        renderState = RenderState.Ready(
                            verticesCount = 1430,
                            trianglesCount = 2856,
                            evaluationTimeMs = 184L,
                            isFullRender = true
                        ),
                        currentMesh = sampleMesh,
                        customizerParams = sampleParams,
                        logOutput = sampleLogs,
                        versionName = BuildConfig.VERSION_NAME,
                        versionCode = BuildConfig.VERSION_CODE.toLong(),
                        selectedTab = selectedTab,
                        onSelectTab = {},
                        menuExpanded = menuExpanded,
                        onMenuExpandedChange = {},
                        snackbarHostState = snackbarHostState,
                        onRender = {},
                        onSave = {},
                        onSaveAs = {},
                        onOpenFile = {},
                        onExportStl = {},
                        onNewModelClick = {},
                        onResetSampleClick = {},
                        onClearLogs = {},
                        onLanguageClick = {},
                        onCodeChange = {},
                        onParameterChanged = {},
                        codeEditorContent = { mod ->
                            Column(
                                modifier = mod
                                    .fillMaxSize()
                                    .background(DarkBackground)
                            ) {
                                EditorSymbolToolbar(
                                    canUndo = true,
                                    canRedo = false,
                                    showAutoDropdown = false,
                                    onShowAutoDropdownChange = {}
                                )
                                StaticDarculaCodePreview(
                                    code = sampleCode,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }
                        },
                        viewportGlContent = {
                            StaticViewportPreview()
                        }
                    )
                }
            }
        }
    }

    @Test
    fun screenshot_01_code_editor() {
        assumeRecording()
        renderAppSnapshot(selectedTab = 0)
    }

    @Test
    fun screenshot_02_3d_viewport() {
        assumeRecording()
        renderAppSnapshot(selectedTab = 1)
    }

    @Test
    fun screenshot_03_parameters() {
        assumeRecording()
        renderAppSnapshot(selectedTab = 2)
    }

    @Test
    fun screenshot_04_console() {
        assumeRecording()
        renderAppSnapshot(selectedTab = 3)
    }

    @Test
    fun screenshot_05_menu() {
        assumeRecording()
        renderAppSnapshot(selectedTab = 0, menuExpanded = true)
    }
}

@Composable
private fun StaticDarculaCodePreview(
    code: String,
    modifier: Modifier = Modifier
) {
    val lines = code.lines()
    Row(
        modifier = modifier
            .background(Color(0xFF14161A))
            .padding(top = 8.dp)
    ) {
        // Pinned line numbers gutter
        Column(
            modifier = Modifier
                .width(42.dp)
                .fillMaxHeight()
                .background(Color(0xFF181B20))
                .padding(end = 8.dp)
        ) {
            lines.forEachIndexed { idx, _ ->
                Text(
                    text = "${idx + 1}".padStart(2, ' '),
                    color = Color(0xFF5C6370),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            lines.forEach { line ->
                Text(
                    text = highlightOpenScadLine(line),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    softWrap = false
                )
            }
        }
    }
}

private fun highlightOpenScadLine(line: String): AnnotatedString = buildAnnotatedString {
    val commentIdx = line.indexOf("//")
    val codePart = if (commentIdx >= 0) line.substring(0, commentIdx) else line
    val commentPart = if (commentIdx >= 0) line.substring(commentIdx) else ""

    val keywords = setOf(
        "module", "difference", "union", "translate", "rotate", "linear_extrude",
        "offset", "square", "cube", "cylinder", "sphere", "if", "for", "color", "max"
    )

    val tokenRegex = Regex("""("[^"]*")|(\$[a-zA-Z_]\w*)|([a-zA-Z_]\w*)|(\d+(?:\.\d+)?)|([^a-zA-Z0-9_"$]+)""")
    for (match in tokenRegex.findAll(codePart)) {
        val token = match.value
        val color = when {
            token.startsWith("\"") -> Color(0xFF98C379)
            token.startsWith("$") -> Color(0xFFE06C75)
            token in keywords -> Color(0xFF61AFEF)
            token.firstOrNull()?.isDigit() == true -> Color(0xFFD19A66)
            token in setOf("true", "false") -> Color(0xFFC678DD)
            else -> Color(0xFFDCDFE4)
        }
        withStyle(SpanStyle(color = color)) {
            append(token)
        }
    }
    if (commentPart.isNotEmpty()) {
        withStyle(SpanStyle(color = Color(0xFF6A9955))) {
            append(commentPart)
        }
    }
}

@Composable
private fun StaticViewportPreview() {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101216))
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.56f
        val unit = size.minDimension * 0.0085f

        fun iso(x: Float, y: Float, z: Float): Offset {
            val angle = Math.toRadians(30.0)
            val px = (x - y) * cos(angle).toFloat() * unit + cx
            val py = (x + y) * sin(angle).toFloat() * unit - z * unit + cy
            return Offset(px, py)
        }

        // Isometric CAD grid
        val gridColor = Color(0xFF232730)
        for (i in -60..60 step 15) {
            drawLine(gridColor, iso(i.toFloat(), -60f, 0f), iso(i.toFloat(), 60f, 0f), strokeWidth = 1.5f)
            drawLine(gridColor, iso(-60f, i.toFloat(), 0f), iso(60f, i.toFloat(), 0f), strokeWidth = 1.5f)
        }

        // Coordinate axes
        drawLine(Color(0xFFE06C75), iso(0f, 0f, 0f), iso(48f, 0f, 0f), strokeWidth = 3f)
        drawLine(Color(0xFF98C379), iso(0f, 0f, 0f), iso(0f, 48f, 0f), strokeWidth = 3f)
        drawLine(Color(0xFF61AFEF), iso(0f, 0f, 0f), iso(0f, 0f, 42f), strokeWidth = 3f)

        // Outer box of sample OpenSCAD enclosure (60 x 40 x 22)
        val hx = 30f
        val hy = 20f
        val h = 22f
        val w = 3.2f

        val p000 = iso(-hx, -hy, 0f)
        val p100 = iso(hx, -hy, 0f)
        val p110 = iso(hx, hy, 0f)
        val p010 = iso(-hx, hy, 0f)

        val p001 = iso(-hx, -hy, h)
        val p101 = iso(hx, -hy, h)
        val p111 = iso(hx, hy, h)
        val p011 = iso(-hx, hy, h)

        val leftFace = Path().apply {
            moveTo(p010.x, p010.y)
            lineTo(p110.x, p110.y)
            lineTo(p111.x, p111.y)
            lineTo(p011.x, p011.y)
            close()
        }
        val rightFace = Path().apply {
            moveTo(p100.x, p100.y)
            lineTo(p110.x, p110.y)
            lineTo(p111.x, p111.y)
            lineTo(p101.x, p101.y)
            close()
        }
        val topFace = Path().apply {
            moveTo(p001.x, p001.y)
            lineTo(p101.x, p101.y)
            lineTo(p111.x, p111.y)
            lineTo(p011.x, p011.y)
            close()
        }
        val innerTop = Path().apply {
            moveTo(iso(-hx + w, -hy + w, h).x, iso(-hx + w, -hy + w, h).y)
            lineTo(iso(hx - w, -hy + w, h).x, iso(hx - w, -hy + w, h).y)
            lineTo(iso(hx - w, hy - w, h).x, iso(hx - w, hy - w, h).y)
            lineTo(iso(-hx + w, hy - w, h).x, iso(-hx + w, hy - w, h).y)
            close()
        }

        drawPath(leftFace, Color(0xFFB58024))
        drawPath(rightFace, Color(0xFFCC9330))
        drawPath(topFace, Color(0xFFE8B44B))
        drawPath(innerTop, Color(0xFF7B5719))

        // Inner floor hint
        val innerFloor = Path().apply {
            moveTo(iso(-hx + w, -hy + w, h - 10f).x, iso(-hx + w, -hy + w, h - 10f).y)
            lineTo(iso(hx - w, -hy + w, h - 10f).x, iso(hx - w, -hy + w, h - 10f).y)
            lineTo(iso(hx - w, hy - w, h - 10f).x, iso(hx - w, hy - w, h - 10f).y)
            lineTo(iso(-hx + w, hy - w, h - 10f).x, iso(-hx + w, hy - w, h - 10f).y)
            close()
        }
        drawPath(innerFloor, Color(0xFF5A3F10))

        // Crisp edges
        val edgeColor = Color(0xFF1A140A)
        drawPath(leftFace, edgeColor, style = Stroke(width = 2f))
        drawPath(rightFace, edgeColor, style = Stroke(width = 2f))
        drawPath(topFace, edgeColor, style = Stroke(width = 2f))
        drawPath(innerTop, edgeColor, style = Stroke(width = 1.6f))
        // Suppress unused warnings
        p000
    }
}
