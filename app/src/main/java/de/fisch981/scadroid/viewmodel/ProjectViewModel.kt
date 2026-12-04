package de.fisch981.scadroid.viewmodel

import android.app.Application
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.fisch981.scadroid.engine.ScadParser
import de.fisch981.scadroid.engine.TriangleMesh
import de.fisch981.scadroid.model.CustomizerParam
import de.fisch981.scadroid.model.RenderState
import de.fisch981.scadroid.nativebridge.OpenSCADEngine
import de.fisch981.scadroid.ui.i18n.LanguageManager
import de.fisch981.scadroid.ui.i18n.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProjectViewModel(application: Application) : AndroidViewModel(application) {

    private val parser = ScadParser()
    private val wasmEngine by lazy {
        de.fisch981.scadroid.engine.OpenScadWasmEngine(application) { msg ->
            viewModelScope.launch(Dispatchers.Main) {
                appendLog("[OpenSCAD] $msg")
            }
        }
    }
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val prefs = application.getSharedPreferences("scadroid_prefs", android.content.Context.MODE_PRIVATE)
    private val projectFile = File(application.filesDir, "current_project.scad")

    companion object {
        val DEFAULT_SAMPLE_CODE_DE = """
            // SCADroid parametrisches Modell
            /* [Geometrie] */
            breite = 30; // [10:1:60]
            hoehe = 15; // [5:1:40]
            bohrung = 7; // [2:1:14]

            /* [Qualität] */
            ${'$'}fn = 32;

            difference() {
                cube([breite, breite, hoehe], center = true);
                cylinder(r = bohrung, h = hoehe + 4, center = true);
            }
        """.trimIndent()

        val DEFAULT_SAMPLE_CODE_EN = """
            // SCADroid parametric model
            /* [Geometry] */
            width = 30; // [10:1:60]
            height = 15; // [5:1:40]
            hole = 7; // [2:1:14]

            /* [Quality] */
            ${'$'}fn = 32;

            difference() {
                cube([width, width, height], center = true);
                cylinder(r = hole, h = height + 4, center = true);
            }
        """.trimIndent()

        val DEFAULT_SAMPLE_CODE = DEFAULT_SAMPLE_CODE_DE

        fun defaultSampleCode(isGerman: Boolean): String =
            if (isGerman) DEFAULT_SAMPLE_CODE_DE else DEFAULT_SAMPLE_CODE_EN
    }

    private fun currentStrings(): Strings =
        LanguageManager.resolveStrings(LanguageManager.getSavedLanguage(getApplication()))

    private val _code = MutableStateFlow(loadInitialCode())
    val code: StateFlow<String> = _code.asStateFlow()

    private val _currentFileName = MutableStateFlow<String>(
        prefs.getString("current_file_name", currentStrings().defaultFileName) ?: currentStrings().defaultFileName
    )
    val currentFileName: StateFlow<String> = _currentFileName.asStateFlow()

    private val _currentFileUri = MutableStateFlow<Uri?>(
        prefs.getString("current_file_uri", null)?.let { Uri.parse(it) }
    )
    val currentFileUri: StateFlow<Uri?> = _currentFileUri.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _renderState = MutableStateFlow<RenderState>(RenderState.Idle)
    val renderState: StateFlow<RenderState> = _renderState.asStateFlow()

    private val _currentMesh = MutableStateFlow(TriangleMesh.EMPTY)
    val currentMesh: StateFlow<TriangleMesh> = _currentMesh.asStateFlow()

    private val _engineVersion = MutableStateFlow("SCADroid Native Engine (CGAL & OpenCSG)")
    val engineVersion: StateFlow<String> = _engineVersion.asStateFlow()

    private val _customizerParams = MutableStateFlow<List<CustomizerParam>>(emptyList())
    val customizerParams: StateFlow<List<CustomizerParam>> = _customizerParams.asStateFlow()

    private val paramOverrides = mutableMapOf<String, Any>()
    private val paramBoundsCache = mutableMapOf<String, Pair<Double, Double>>()
    private var paramRenderJob: Job? = null
    private var evaluateJob: Job? = null

    private val _logOutput = MutableStateFlow(
        "[${timeFormat.format(Date())}] ${currentStrings().logInitialized}\n" +
        "[${timeFormat.format(Date())}] ${currentStrings().logEvaluatingInitial}"
    )
    val logOutput: StateFlow<String> = _logOutput.asStateFlow()

    init {
        loadEngineInfo()
        evaluateInternal()
    }

    private fun loadInitialCode(): String {
        val saved = prefs.getString("saved_code", null)
        if (!saved.isNullOrBlank()) {
            return saved
        }
        return try {
            if (projectFile.exists() && projectFile.length() > 0) {
                projectFile.readText()
            } else {
                defaultSampleCode(currentStrings().isGerman)
            }
        } catch (_: Exception) {
            defaultSampleCode(currentStrings().isGerman)
        }
    }

    private fun loadEngineInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val version = OpenSCADEngine.getEngineVersion()
                _engineVersion.value = version
                appendLog(currentStrings().logNdkLoaded(version))
            } catch (e: Throwable) {
                _engineVersion.value = "OpenSCAD Engine v0.1.0"
                appendLog(currentStrings().logNdkNotice(e.message))
            }
        }
    }

    private fun extractParametersWithOverrides(code: String): List<CustomizerParam> {
        val rawParams = parser.extractParameters(code)
        return rawParams.map { p ->
            when (p) {
                is CustomizerParam.NumberParam -> {
                    val bounds = paramBoundsCache.getOrPut(p.name) {
                        (p.min ?: 0.0) to (p.max ?: 100.0)
                    }
                    val overrideVal = (paramOverrides[p.name] as? Number)?.toDouble() ?: p.value
                    p.copy(value = overrideVal, min = bounds.first, max = bounds.second)
                }
                is CustomizerParam.BooleanParam -> {
                    val overrideVal = (paramOverrides[p.name] as? Boolean) ?: p.value
                    p.copy(value = overrideVal)
                }
                is CustomizerParam.StringParam -> {
                    val overrideVal = (paramOverrides[p.name] as? String) ?: p.value
                    p.copy(value = overrideVal)
                }
            }
        }
    }

    private fun formatScadParamValue(v: Any): String {
        return when (v) {
            is Double -> if (v % 1.0 == 0.0) "${v.toInt()}" else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
            is Float -> if (v % 1f == 0f) "${v.toInt()}" else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
            is String -> "\"$v\""
            else -> v.toString()
        }
    }

    private fun applyParamOverridesToCode(baseCode: String): String {
        var result = baseCode
        for ((k, v) in paramOverrides) {
            val formatted = formatScadParamValue(v)
            val lineRegex = Regex("(?m)^(\\s*${Regex.escape(k)}\\s*=\\s*)([^;\\r\\n]+)(;.*)$")
            result = result.replace(lineRegex) { match ->
                "${match.groupValues[1]}$formatted${match.groupValues[3]}"
            }
        }
        return result
    }

    private fun syncOverridesFromCode(codeStr: String) {
        val freshParams = parser.extractParameters(codeStr)
        val freshNames = freshParams.map { it.name }.toSet()
        paramOverrides.keys.retainAll(freshNames)
        paramBoundsCache.keys.retainAll(freshNames)
        for (p in freshParams) {
            when (p) {
                is CustomizerParam.NumberParam -> {
                    paramOverrides[p.name] = p.value
                    if (!paramBoundsCache.containsKey(p.name)) {
                        paramBoundsCache[p.name] = (p.min ?: 0.0) to (p.max ?: 100.0)
                    }
                }
                is CustomizerParam.BooleanParam -> paramOverrides[p.name] = p.value
                is CustomizerParam.StringParam -> paramOverrides[p.name] = p.value
            }
        }
    }

    fun updateCode(newCode: String) {
        if (newCode == _code.value) return
        _code.value = newCode
        saveCodeInternal(newCode)
        viewModelScope.launch(Dispatchers.Default) {
            syncOverridesFromCode(newCode)
            _customizerParams.value = extractParametersWithOverrides(newCode)
        }
    }

    private fun saveCodeInternal(codeToSave: String) {
        prefs.edit().putString("saved_code", codeToSave).apply()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                projectFile.writeText(codeToSave)
            } catch (e: Exception) {
                appendLog(currentStrings().logAutoSaveError(e.message))
            }
        }
    }

    fun saveCurrentProject() {
        val s = currentStrings()
        saveCodeInternal(_code.value)
        appendLog(s.logProjectSaved)
        _statusMessage.value = s.statusProjectSaved
    }

    fun newProject() {
        val s = currentStrings()
        val emptyTemplate = "\$fn = 32;\n"
        paramOverrides.clear()
        paramBoundsCache.clear()
        _code.value = emptyTemplate
        _currentFileUri.value = null
        _currentFileName.value = s.newModelFileName
        prefs.edit()
            .remove("current_file_uri")
            .putString("current_file_name", s.newModelFileName)
            .apply()
        saveCodeInternal(emptyTemplate)
        appendLog(s.logNewModelCreated)
        _statusMessage.value = s.statusNewModelCreated
        evaluateInternal()
    }

    fun resetToSample() {
        val s = currentStrings()
        val sample = defaultSampleCode(s.isGerman)
        paramOverrides.clear()
        paramBoundsCache.clear()
        _code.value = sample
        _currentFileUri.value = null
        _currentFileName.value = s.sampleModelFileName
        prefs.edit()
            .remove("current_file_uri")
            .putString("current_file_name", s.sampleModelFileName)
            .apply()
        saveCodeInternal(sample)
        appendLog(s.logSampleLoaded)
        _statusMessage.value = s.statusSampleLoaded
        evaluateInternal()
    }

    fun onLanguageChanged() {
        val s = currentStrings()
        val currentTrimmed = _code.value.trim()
        val isUnmodifiedSample = _currentFileUri.value == null &&
            (currentTrimmed == DEFAULT_SAMPLE_CODE_DE.trim() || currentTrimmed == DEFAULT_SAMPLE_CODE_EN.trim())
        if (isUnmodifiedSample) {
            val localizedSample = defaultSampleCode(s.isGerman)
            if (localizedSample != _code.value) {
                paramOverrides.clear()
                paramBoundsCache.clear()
                _code.value = localizedSample
                _currentFileName.value = s.sampleModelFileName
                prefs.edit().putString("current_file_name", s.sampleModelFileName).apply()
                saveCodeInternal(localizedSample)
                evaluateInternal()
            }
        }
    }

    private fun resolveDisplayName(uri: Uri, contentResolver: ContentResolver, fallback: String = "modell.scad"): String {
        try {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Exception) {}
        return uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: fallback
    }

    fun loadFromUri(uri: Uri, contentResolver: ContentResolver) {
        val s = currentStrings()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val fileName = resolveDisplayName(uri, contentResolver, s.defaultFileName)
                val isCompanionAsset = fileName.endsWith(".stl", ignoreCase = true) ||
                        fileName.endsWith(".dxf", ignoreCase = true) ||
                        fileName.endsWith(".svg", ignoreCase = true) ||
                        fileName.endsWith(".png", ignoreCase = true) ||
                        fileName.endsWith(".dat", ignoreCase = true) ||
                        fileName.endsWith(".3mf", ignoreCase = true) ||
                        fileName.endsWith(".obj", ignoreCase = true)

                if (isCompanionAsset) {
                    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    val destFile = File(getApplication<Application>().filesDir, fileName)
                    destFile.writeBytes(bytes)
                    withContext(Dispatchers.Main) {
                        appendLog(s.logAssetStaged(fileName, bytes.size))
                        _statusMessage.value = s.statusAssetStaged(fileName)
                        evaluateInternal()
                    }
                    return@launch
                }

                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                } catch (_: Exception) {}

                val inputStream = contentResolver.openInputStream(uri)
                val loadedCode = inputStream?.bufferedReader()?.use { it.readText() } ?: ""

                // Auch als benannte .scad-Datei in filesDir ablegen, damit andere Dateien per use <...> oder include <...> darauf zugreifen können
                try {
                    val companionScad = File(getApplication<Application>().filesDir, fileName)
                    companionScad.writeText(loadedCode)
                } catch (_: Exception) {}

                withContext(Dispatchers.Main) {
                    paramOverrides.clear()
                    paramBoundsCache.clear()
                    _code.value = loadedCode
                    _currentFileUri.value = uri
                    _currentFileName.value = fileName
                    prefs.edit()
                        .putString("current_file_uri", uri.toString())
                        .putString("current_file_name", fileName)
                        .apply()
                    saveCodeInternal(loadedCode)
                    appendLog(s.logFileLoaded(fileName, loadedCode.length))
                    _statusMessage.value = s.statusFileLoaded(fileName)
                    evaluateInternal()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    appendLog(s.logFileOpenError(e.message))
                    _statusMessage.value = s.statusLoadError
                }
            }
        }
    }

    /**
     * Speichert direkt in die bestehende Datei (Überschreiben).
     * Falls noch kein Speicherort/Dateiname festgelegt ist oder das Überschreiben fehlschlägt,
     * wird onNeedSaveAs aufgerufen, um einmalig nach dem Speicherort zu fragen.
     */
    fun saveFile(contentResolver: ContentResolver, onNeedSaveAs: () -> Unit) {
        val uri = _currentFileUri.value
        if (uri == null) {
            onNeedSaveAs()
            return
        }

        val s = currentStrings()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val outputStream = contentResolver.openOutputStream(uri, "wt")
                    ?: contentResolver.openOutputStream(uri)
                    ?: throw IOException("Konnte Datei-Stream nicht öffnen.")

                outputStream.use { os ->
                    os.write(_code.value.toByteArray(Charsets.UTF_8))
                }

                val fileName = _currentFileName.value
                withContext(Dispatchers.Main) {
                    saveCodeInternal(_code.value)
                    appendLog(s.logFileSaved(fileName))
                    _statusMessage.value = s.statusFileSaved(fileName)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    appendLog(s.logDirectOverwriteFailed(e.message))
                    _currentFileUri.value = null
                    prefs.edit().remove("current_file_uri").apply()
                    onNeedSaveAs()
                }
            }
        }
    }

    fun saveToUri(uri: Uri, contentResolver: ContentResolver) {
        val s = currentStrings()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val outputStream = contentResolver.openOutputStream(uri, "wt")
                    ?: contentResolver.openOutputStream(uri)
                    ?: throw IOException("Konnte Datei-Stream nicht öffnen.")

                outputStream.use { os ->
                    os.write(_code.value.toByteArray(Charsets.UTF_8))
                }

                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                } catch (_: Exception) {}

                val fileName = resolveDisplayName(uri, contentResolver, _currentFileName.value)
                withContext(Dispatchers.Main) {
                    _currentFileUri.value = uri
                    _currentFileName.value = fileName
                    prefs.edit()
                        .putString("current_file_uri", uri.toString())
                        .putString("current_file_name", fileName)
                        .apply()
                    saveCodeInternal(_code.value)
                    appendLog(s.logFileSavedTo(fileName))
                    _statusMessage.value = s.statusFileSaved(fileName)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    appendLog(s.logFileSaveError(e.message))
                    _statusMessage.value = s.statusSaveError
                }
            }
        }
    }

    fun exportStlToUri(uri: Uri, contentResolver: ContentResolver) {
        val s = currentStrings()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val mesh = _currentMesh.value
                if (mesh.triangleCount == 0) {
                    withContext(Dispatchers.Main) {
                        appendLog(s.logStlExportCancelled)
                        _statusMessage.value = s.statusNoModelToExport
                    }
                    return@launch
                }

                contentResolver.openOutputStream(uri)?.use { outputStream ->
                    mesh.exportBinaryStl(outputStream)
                }

                val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: s.defaultStlFileName
                withContext(Dispatchers.Main) {
                    appendLog(s.logStlExported(fileName, mesh.triangleCount))
                    _statusMessage.value = s.statusStlExported(fileName)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    appendLog(s.logStlExportError(e.message))
                    _statusMessage.value = s.statusStlExportError
                }
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateParameter(param: CustomizerParam) {
        when (param) {
            is CustomizerParam.NumberParam -> {
                paramOverrides[param.name] = param.value
                if (!paramBoundsCache.containsKey(param.name)) {
                    paramBoundsCache[param.name] = (param.min ?: 0.0) to (param.max ?: 100.0)
                }
            }
            is CustomizerParam.BooleanParam -> paramOverrides[param.name] = param.value
            is CustomizerParam.StringParam -> paramOverrides[param.name] = param.value
        }
        _customizerParams.value = _customizerParams.value.map {
            if (it.name == param.name) param else it
        }
        val updatedCode = applyParamOverridesToCode(_code.value)
        _code.value = updatedCode
        saveCodeInternal(updatedCode)

        paramRenderJob?.cancel()
        paramRenderJob = viewModelScope.launch {
            delay(300)
            evaluateInternal(syncFromCode = false)
        }
    }

    fun render() {
        paramRenderJob?.cancel()
        evaluateInternal(syncFromCode = true)
    }

    private fun evaluateInternal(syncFromCode: Boolean = true) {
        evaluateJob?.cancel()
        val s = currentStrings()
        evaluateJob = viewModelScope.launch {
            _renderState.value = RenderState.Evaluating(0.2f, s.renderEvaluatingCore)
            appendLog(s.logRenderStarting)

            val startTime = System.currentTimeMillis()

            try {
                val currentCode = _code.value
                val params = withContext(Dispatchers.Default) {
                    if (syncFromCode) {
                        syncOverridesFromCode(currentCode)
                    }
                    extractParametersWithOverrides(currentCode)
                }
                _customizerParams.value = params

                val codeToRender = if (syncFromCode) currentCode else applyParamOverridesToCode(currentCode)

                // Führe Berechnung ausschließlich mit dem echten OpenSCAD WASM-Kern aus (1:1 Desktop-Parität)
                val stlBytes = wasmEngine.renderBinaryStl(codeToRender)

                val mesh = if (stlBytes.isNotEmpty()) {
                    withContext(Dispatchers.Default) {
                        TriangleMesh.fromBinaryStl(stlBytes)
                    }
                } else {
                    TriangleMesh.EMPTY
                }

                val duration = System.currentTimeMillis() - startTime
                _currentMesh.value = mesh
                _renderState.value = RenderState.Ready(
                    verticesCount = mesh.vertexCount,
                    trianglesCount = mesh.triangleCount,
                    evaluationTimeMs = duration,
                    isFullRender = true
                )

                appendLog(s.logRenderFinished(mesh.triangleCount, mesh.vertexCount, duration))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                _renderState.value = RenderState.Error(s.renderErrorPrefix(e.message))
                appendLog(s.logErrorPrefix(e.message))
            }
        }
    }

    private fun appendLog(msg: String) {
        val timestamp = timeFormat.format(Date())
        _logOutput.value = "${_logOutput.value}\n[$timestamp] $msg"
    }

    fun clearLogs() {
        _logOutput.value = "[${timeFormat.format(Date())}] ${currentStrings().logConsoleCleared}"
    }
}
