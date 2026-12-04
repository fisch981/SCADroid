package de.fisch981.scadroid.ui.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import java.util.Locale

enum class AppLanguage(val id: String, val titleDe: String, val titleEn: String) {
    SYSTEM("system", "System-Standard", "System Default"),
    GERMAN("de", "Deutsch", "German"),
    ENGLISH("en", "Englisch", "English")
}

data class Strings(
    val isGerman: Boolean,
    val appTitle: String,
    val render: String,
    val rendering: String,
    val menu: String,
    val newModel: String,
    val openFile: String,
    val saveCode: String,
    val saveCodeAs: String,
    val exportStl: String,
    val restoreSample: String,
    val clearConsole: String,
    val language: String,
    val languageSelectTitle: String,
    val version: String,
    val build: String,

    // Editor Toolbar
    val editorUndo: String,
    val editorRedo: String,
    val editorCommands: String,
    
    // Tabs
    val tabCode: String,
    val tab3dView: String,
    val tabParameters: String,
    val tabConsole: String,

    // Dialogs
    val newModelDialogTitle: String,
    val newModelDialogMessage: String,
    val newModelDialogConfirm: String,
    val cancel: String,

    val resetSampleDialogTitle: String,
    val resetSampleDialogMessage: String,
    val resetSampleDialogConfirm: String,

    // Viewport HUD
    val viewportHeader: String,
    val viewportEmpty: String,
    val viewportModelInfo: (triangles: Int, vertices: Int) -> String,
    val viewportDimensions: (x: Int, y: Int, z: Int) -> String,
    val viewportEvalTime: (timeMs: Long) -> String,
    val viewportError: (msg: String) -> String,
    val viewportIdle: String,
    val viewportTopButton: String,
    val viewportCenterButton: String,

    // Customizer
    val customizerNoParams: String,
    val customizerHint: String,

    // Terminal
    val terminalHeader: String,

    // Default filenames
    val defaultFileName: String,
    val newModelFileName: String,
    val sampleModelFileName: String,
    val defaultStlFileName: String,

    // Console & Status messages
    val logInitialized: String,
    val logEvaluatingInitial: String,
    val logNdkLoaded: (version: String) -> String,
    val logNdkNotice: (msg: String?) -> String,
    val logAutoSaveError: (msg: String?) -> String,
    val logProjectSaved: String,
    val statusProjectSaved: String,
    val logNewModelCreated: String,
    val statusNewModelCreated: String,
    val logSampleLoaded: String,
    val statusSampleLoaded: String,
    val logAssetStaged: (fileName: String, byteSize: Int) -> String,
    val statusAssetStaged: (fileName: String) -> String,
    val logFileLoaded: (fileName: String, charCount: Int) -> String,
    val statusFileLoaded: (fileName: String) -> String,
    val logFileOpenError: (msg: String?) -> String,
    val statusLoadError: String,
    val logFileSaved: (fileName: String) -> String,
    val statusFileSaved: (fileName: String) -> String,
    val logDirectOverwriteFailed: (msg: String?) -> String,
    val logFileSavedTo: (fileName: String) -> String,
    val logFileSaveError: (msg: String?) -> String,
    val statusSaveError: String,
    val logStlExportCancelled: String,
    val statusNoModelToExport: String,
    val logStlExported: (fileName: String, triangles: Int) -> String,
    val statusStlExported: (fileName: String) -> String,
    val logStlExportError: (msg: String?) -> String,
    val statusStlExportError: String,
    val renderEvaluatingCore: String,
    val logRenderStarting: String,
    val logRenderFinished: (triangles: Int, vertices: Int, durationMs: Long) -> String,
    val renderErrorPrefix: (msg: String?) -> String,
    val logErrorPrefix: (msg: String?) -> String,
    val logConsoleCleared: String
)

val GermanStrings = Strings(
    isGerman = true,
    appTitle = "SCADroid",
    render = "Render",
    rendering = "Berechne...",
    menu = "Menü",
    newModel = "Neues Modell",
    openFile = "Datei öffnen...",
    saveCode = "Code speichern",
    saveCodeAs = "Code speichern unter...",
    exportStl = "Als STL exportieren...",
    restoreSample = "Beispiel wiederherstellen",
    clearConsole = "Konsole leeren",
    language = "Sprache / Language",
    languageSelectTitle = "Sprache wählen / Select Language",
    version = "Version",
    build = "Build",
    editorUndo = "Rückgängig",
    editorRedo = "Wiederholen",
    editorCommands = "Befehle",

    tabCode = "Code",
    tab3dView = "3D-Ansicht",
    tabParameters = "Parameter",
    tabConsole = "Konsole",

    newModelDialogTitle = "Neues Modell erstellen?",
    newModelDialogMessage = "Möchtest du wirklich ein neues Modell erstellen? Der aktuelle Editor-Inhalt wird dabei gelöscht.",
    newModelDialogConfirm = "Inhalt löschen & Neu",
    cancel = "Abbrechen",

    resetSampleDialogTitle = "Beispiel laden?",
    resetSampleDialogMessage = "Möchtest du das OpenSCAD-Beispielmodell wiederherstellen? Nicht gespeicherte Änderungen gehen verloren.",
    resetSampleDialogConfirm = "Laden",

    viewportHeader = "3D-ANSICHT (OpenGL ES 3.0)",
    viewportEmpty = "Modell: Keine Geometrie (Leer)",
    viewportModelInfo = { tri, vert -> "Modell: $tri Dreiecke | $vert Vertices" },
    viewportDimensions = { x, y, z -> "Abmessungen: $x × $y × $z mm" },
    viewportEvalTime = { ms -> "Auswertung: $ms ms" },
    viewportError = { msg -> "Fehler: $msg" },
    viewportIdle = "Tippe oben auf Vorschau oder Render",
    viewportTopButton = "Oben",
    viewportCenterButton = "Modell zentrieren",

    customizerNoParams = "Keine Customizer-Parameter gefunden",
    customizerHint = "Definiere Variablen im SCAD-Code wie:\n\n/* [Geometrie] */\nbreite = 30; // [10:1:100]\nhoehe = 15; // [5:1:50]\nmit_bohrung = true;",

    terminalHeader = "OPENSCAD KONSOLE & COMPILER-AUSGABE",

    defaultFileName = "modell.scad",
    newModelFileName = "neues_modell.scad",
    sampleModelFileName = "beispiel_modell.scad",
    defaultStlFileName = "modell.stl",

    logInitialized = "SCADroid IDE initialisiert.",
    logEvaluatingInitial = "Berechne 3D-Initialmodell...",
    logNdkLoaded = { version -> "Native NDK-Bibliothek geladen: $version" },
    logNdkNotice = { msg -> "NDK-Hinweis: ${msg ?: ""}" },
    logAutoSaveError = { msg -> "Auto-Save Fehler: ${msg ?: ""}" },
    logProjectSaved = "Projekt erfolgreich gespeichert.",
    statusProjectSaved = "Projekt gespeichert",
    logNewModelCreated = "Neues Modell erstellt (\$fn = 32;).",
    statusNewModelCreated = "Neues Modell erstellt",
    logSampleLoaded = "Beispiel-Modell geladen.",
    statusSampleLoaded = "Beispiel geladen",
    logAssetStaged = { fileName, byteSize -> "Datei '$fileName' ($byteSize Bytes) für import()/surface() im Projektverzeichnis bereitgestellt." },
    statusAssetStaged = { fileName -> "'$fileName' bereitgestellt" },
    logFileLoaded = { fileName, charCount -> "Datei '$fileName' erfolgreich geladen ($charCount Zeichen)." },
    statusFileLoaded = { fileName -> "'$fileName' geladen" },
    logFileOpenError = { msg -> "Fehler beim Öffnen der Datei: ${msg ?: ""}" },
    statusLoadError = "Fehler beim Laden",
    logFileSaved = { fileName -> "Datei '$fileName' erfolgreich gespeichert." },
    statusFileSaved = { fileName -> "'$fileName' gespeichert" },
    logDirectOverwriteFailed = { msg -> "Direktes Überschreiben fehlgeschlagen (${msg ?: ""}). Bitte Speicherort neu wählen..." },
    logFileSavedTo = { fileName -> "Datei erfolgreich gespeichert nach '$fileName'." },
    logFileSaveError = { msg -> "Fehler beim Speichern der Datei: ${msg ?: ""}" },
    statusSaveError = "Fehler beim Speichern",
    logStlExportCancelled = "STL-Export abgebrochen: Kein 3D-Modell berechnet.",
    statusNoModelToExport = "Kein 3D-Modell zum Exportieren vorhanden",
    logStlExported = { fileName, triangles -> "STL erfolgreich exportiert nach '$fileName' ($triangles Dreiecke)." },
    statusStlExported = { fileName -> "'$fileName' erfolgreich exportiert" },
    logStlExportError = { msg -> "Fehler beim STL-Export: ${msg ?: ""}" },
    statusStlExportError = "Fehler beim STL-Export",
    renderEvaluatingCore = "Berechne 3D-Modell (OpenSCAD Core)...",
    logRenderStarting = "Starte 1:1 3D-Berechnung (OpenSCAD C++ / Manifold-Kern)...",
    logRenderFinished = { triangles, vertices, durationMs -> "Modell fertiggestellt (Offizieller OpenSCAD Kern): $triangles Dreiecke ($vertices Vertices) in $durationMs ms." },
    renderErrorPrefix = { msg -> "Fehler bei OpenSCAD-Berechnung: ${msg ?: ""}" },
    logErrorPrefix = { msg -> "FEHLER: ${msg ?: ""}" },
    logConsoleCleared = "Konsole geleert."
)

val EnglishStrings = Strings(
    isGerman = false,
    appTitle = "SCADroid",
    render = "Render",
    rendering = "Rendering...",
    menu = "Menu",
    newModel = "New Model",
    openFile = "Open File...",
    saveCode = "Save Code",
    saveCodeAs = "Save Code As...",
    exportStl = "Export as STL...",
    restoreSample = "Restore Sample",
    clearConsole = "Clear Console",
    language = "Language / Sprache",
    languageSelectTitle = "Select Language / Sprache wählen",
    version = "Version",
    build = "Build",
    editorUndo = "Undo",
    editorRedo = "Redo",
    editorCommands = "Commands",

    tabCode = "Code",
    tab3dView = "3D View",
    tabParameters = "Parameters",
    tabConsole = "Console",

    newModelDialogTitle = "Create new model?",
    newModelDialogMessage = "Do you really want to create a new model? The current editor code will be erased.",
    newModelDialogConfirm = "Erase & New",
    cancel = "Cancel",

    resetSampleDialogTitle = "Load sample model?",
    resetSampleDialogMessage = "Do you want to restore the default OpenSCAD sample? Unsaved changes will be lost.",
    resetSampleDialogConfirm = "Load",

    viewportHeader = "3D VIEWPORT (OpenGL ES 3.0)",
    viewportEmpty = "Model: No geometry (Empty)",
    viewportModelInfo = { tri, vert -> "Model: $tri Triangles | $vert Vertices" },
    viewportDimensions = { x, y, z -> "Dimensions: $x × $y × $z mm" },
    viewportEvalTime = { ms -> "Evaluation: $ms ms" },
    viewportError = { msg -> "Error: $msg" },
    viewportIdle = "Tap Render above to evaluate",
    viewportTopButton = "Top",
    viewportCenterButton = "Center Model",

    customizerNoParams = "No customizer parameters found",
    customizerHint = "Define variables in SCAD code like:\n\n/* [Geometry] */\nwidth = 30; // [10:1:100]\nheight = 15; // [5:1:50]\nwith_hole = true;",

    terminalHeader = "OPENSCAD TERMINAL & COMPILER OUTPUT",

    defaultFileName = "model.scad",
    newModelFileName = "new_model.scad",
    sampleModelFileName = "sample_model.scad",
    defaultStlFileName = "model.stl",

    logInitialized = "SCADroid IDE initialized.",
    logEvaluatingInitial = "Evaluating initial 3D model...",
    logNdkLoaded = { version -> "Native NDK library loaded: $version" },
    logNdkNotice = { msg -> "NDK notice: ${msg ?: ""}" },
    logAutoSaveError = { msg -> "Auto-save error: ${msg ?: ""}" },
    logProjectSaved = "Project saved successfully.",
    statusProjectSaved = "Project saved",
    logNewModelCreated = "New model created (\$fn = 32;).",
    statusNewModelCreated = "New model created",
    logSampleLoaded = "Sample model loaded.",
    statusSampleLoaded = "Sample loaded",
    logAssetStaged = { fileName, byteSize -> "File '$fileName' ($byteSize bytes) staged in project directory for import()/surface()." },
    statusAssetStaged = { fileName -> "'$fileName' staged" },
    logFileLoaded = { fileName, charCount -> "File '$fileName' loaded successfully ($charCount characters)." },
    statusFileLoaded = { fileName -> "'$fileName' loaded" },
    logFileOpenError = { msg -> "Error opening file: ${msg ?: ""}" },
    statusLoadError = "Error loading file",
    logFileSaved = { fileName -> "File '$fileName' saved successfully." },
    statusFileSaved = { fileName -> "'$fileName' saved" },
    logDirectOverwriteFailed = { msg -> "Direct overwrite failed (${msg ?: ""}). Please choose a save location..." },
    logFileSavedTo = { fileName -> "File saved successfully to '$fileName'." },
    logFileSaveError = { msg -> "Error saving file: ${msg ?: ""}" },
    statusSaveError = "Error saving file",
    logStlExportCancelled = "STL export cancelled: No 3D model evaluated.",
    statusNoModelToExport = "No 3D model available to export",
    logStlExported = { fileName, triangles -> "STL exported successfully to '$fileName' ($triangles triangles)." },
    statusStlExported = { fileName -> "'$fileName' exported successfully" },
    logStlExportError = { msg -> "STL export error: ${msg ?: ""}" },
    statusStlExportError = "STL export error",
    renderEvaluatingCore = "Evaluating 3D model (OpenSCAD Core)...",
    logRenderStarting = "Starting 1:1 3D evaluation (OpenSCAD C++ / Manifold kernel)...",
    logRenderFinished = { triangles, vertices, durationMs -> "Model finished (Official OpenSCAD kernel): $triangles triangles ($vertices vertices) in $durationMs ms." },
    renderErrorPrefix = { msg -> "OpenSCAD evaluation error: ${msg ?: ""}" },
    logErrorPrefix = { msg -> "ERROR: ${msg ?: ""}" },
    logConsoleCleared = "Console cleared."
)

val LocalStrings = compositionLocalOf { EnglishStrings }

object LanguageManager {
    private const val PREFS_NAME = "scadroid_prefs"
    private const val KEY_LANG = "pref_app_language"

    fun getSavedLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedId = prefs.getString(KEY_LANG, AppLanguage.SYSTEM.id) ?: AppLanguage.SYSTEM.id
        return AppLanguage.entries.firstOrNull { it.id == savedId } ?: AppLanguage.SYSTEM
    }

    fun setSavedLanguage(context: Context, lang: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANG, lang.id).apply()
    }

    fun resolveStrings(selectedLang: AppLanguage): Strings {
        return when (selectedLang) {
            AppLanguage.GERMAN -> GermanStrings
            AppLanguage.ENGLISH -> EnglishStrings
            AppLanguage.SYSTEM -> {
                val sysLang = Locale.getDefault().language.lowercase()
                if (sysLang.startsWith("de")) GermanStrings else EnglishStrings
            }
        }
    }
}
