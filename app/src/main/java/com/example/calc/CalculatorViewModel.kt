package com.example.calc

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ui.theme.ThemePreference
import com.example.vault.InstalledAppInfo
import com.example.vault.VaultAppEntry
import com.example.vault.VaultNote
import com.example.vault.VaultPhoto
import com.example.vault.VaultSettings
import com.example.vault.VaultStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.util.UUID

@Immutable
data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val expression: String,
    val displayExpression: String,
    val result: String,
    val rawResult: BigDecimal,
)

@Immutable
data class CalculatorUiState(
    val expression: String = "",
    val lastEvaluatedExpression: String = "",
    val livePreview: String? = null,
    val error: CalcError? = null,
    val justEvaluated: Boolean = false,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val isScientificExpanded: Boolean = false,
    val isInverse: Boolean = false,
    val memoryValue: BigDecimal? = null,
    val history: List<HistoryEntry> = emptyList(),
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val isHistorySheetOpen: Boolean = false,
    val vaultSettings: VaultSettings = VaultSettings(),
    val isVaultUnlocked: Boolean = false,
    val isPinSetupOpen: Boolean = false,
    val isChangingPin: Boolean = false,
    val vaultNotes: List<VaultNote> = emptyList(),
    val vaultPhotos: List<VaultPhoto> = emptyList(),
    val vaultApps: List<VaultAppEntry> = emptyList(),
    val vaultStorageBytes: Long = 0L,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingInstalledApps: Boolean = false,
    val vaultFeedbackEvent: VaultFeedback? = null,
) {
    val displayExpression: String
        get() = formatPrettyExpression(expression)

    val displayLastExpression: String
        get() = formatPrettyExpression(lastEvaluatedExpression)

    val hasMemory: Boolean
        get() = memoryValue != null && memoryValue.compareTo(BigDecimal.ZERO) != 0

    companion object {
        fun formatPrettyExpression(raw: String): String {
            if (raw.isEmpty()) return ""
            return CalculatorEngine.formatExpressionForDisplay(raw)
                .replace("asin(", "sin⁻¹(")
                .replace("acos(", "cos⁻¹(")
                .replace("atan(", "tan⁻¹(")
                .replace("sqrt(", "√(")
        }
    }
}

sealed interface VaultFeedback {
    data class PinSaved(val pin: String) : VaultFeedback
    data object PinRemoved : VaultFeedback
}

class CalculatorViewModel(
    private val vaultStorage: VaultStorage? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CalculatorUiState(
            vaultSettings = vaultStorage?.loadSettings() ?: VaultSettings(),
        )
    )
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private var recentlyClearedHistory: List<HistoryEntry>? = null

    private fun refreshVaultContents() {
        val storage = vaultStorage ?: return
        viewModelScope.launch {
            val notes = withContext(Dispatchers.IO) { storage.loadNotes() }
            val photos = withContext(Dispatchers.IO) { storage.loadPhotos() }
            val apps = withContext(Dispatchers.IO) { storage.loadApps() }
            val bytes = withContext(Dispatchers.IO) { storage.calculateVaultStorageBytes() }
            _uiState.update {
                it.copy(
                    vaultNotes = notes,
                    vaultPhotos = photos,
                    vaultApps = apps,
                    vaultStorageBytes = bytes,
                )
            }
        }
    }

    fun onDigit(digit: Char) {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            // Prevent multiple leading zeros like "00" on a standalone zero
            val next = if (base == "0" && digit == '0') {
                "0"
            } else if (base == "0") {
                digit.toString()
            } else if (base.endsWith("×0") || base.endsWith("÷0") ||
                base.endsWith("+0") || base.endsWith("−0") || base.endsWith("(0")
            ) {
                base.dropLast(1) + digit
            } else {
                base + digit
            }
            recomputeState(
                state.copy(
                    expression = next,
                    lastEvaluatedExpression = if (state.justEvaluated) "" else state.lastEvaluatedExpression,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onDecimal() {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            val lastNumber = base.takeLastWhile { it.isDigit() || it == '.' }
            if (lastNumber.contains('.')) return@update state

            val lastChar = base.lastOrNull()
            val addition = if (lastChar == null || (!lastChar.isDigit())) "0." else "."
            val next = base + addition
            recomputeState(
                state.copy(
                    expression = next,
                    lastEvaluatedExpression = if (state.justEvaluated) "" else state.lastEvaluatedExpression,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onOperator(op: Char) {
        _uiState.update { state ->
            val base = if (state.error != null) "" else state.expression
            if (base.isEmpty()) {
                // Allow starting with unary minus only
                if (op == '−') {
                    return@update recomputeState(
                        state.copy(expression = "−", justEvaluated = false, error = null)
                    )
                }
                return@update state
            }

            val lastChar = base.last()
            val next = when {
                lastChar == '(' && op != '−' -> return@update state
                lastChar == '−' && base.length == 1 && op != '−' -> return@update state
                base.endsWith("(−") && op != '−' -> return@update state
                CalculatorEngine.isBinaryOperator(lastChar) -> {
                    // Replace trailing operator cleanly
                    base.dropLast(1) + op
                }
                lastChar == '.' -> base.dropLast(1) + op
                else -> base + op
            }
            recomputeState(
                state.copy(
                    expression = next,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onParenthesis() {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            val paren = CalculatorEngine.smartParenthesis(base)
            recomputeState(
                state.copy(
                    expression = base + paren,
                    lastEvaluatedExpression = if (state.justEvaluated) "" else state.lastEvaluatedExpression,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onToggleSign() {
        _uiState.update { state ->
            val base = if (state.error != null) "" else state.expression
            val next = CalculatorEngine.toggleSign(base)
            recomputeState(
                state.copy(
                    expression = next,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onPercent() {
        _uiState.update { state ->
            val base = if (state.error != null) "" else state.expression
            if (base.isEmpty()) return@update state
            val last = base.last()
            if (CalculatorEngine.isBinaryOperator(last) || last == '(' || last == '√') {
                return@update state
            }
            val next = "$base%"
            recomputeState(
                state.copy(
                    expression = next,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onFunction(funcName: String) {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            val token = if (funcName == "√") "√(" else "$funcName("
            recomputeState(
                state.copy(
                    expression = base + token,
                    lastEvaluatedExpression = if (state.justEvaluated) "" else state.lastEvaluatedExpression,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onConstant(symbol: Char) {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            recomputeState(
                state.copy(
                    expression = base + symbol,
                    lastEvaluatedExpression = if (state.justEvaluated) "" else state.lastEvaluatedExpression,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onPowerTwo() {
        _uiState.update { state ->
            val base = if (state.error != null) "" else state.expression
            if (base.isEmpty()) return@update state
            val last = base.last()
            if (CalculatorEngine.isBinaryOperator(last) || last == '(') return@update state
            recomputeState(
                state.copy(
                    expression = "$base^2",
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onPowerTen() {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            recomputeState(
                state.copy(
                    expression = "${base}10^(",
                    lastEvaluatedExpression = if (state.justEvaluated) "" else state.lastEvaluatedExpression,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onExp() {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            recomputeState(
                state.copy(
                    expression = "${base}e^(",
                    lastEvaluatedExpression = if (state.justEvaluated) "" else state.lastEvaluatedExpression,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onFactorial() {
        _uiState.update { state ->
            val base = if (state.error != null) "" else state.expression
            if (base.isEmpty()) return@update state
            val last = base.last()
            if (CalculatorEngine.isBinaryOperator(last) || last == '(' || last == '!') return@update state
            recomputeState(
                state.copy(
                    expression = "$base!",
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onReciprocal() {
        _uiState.update { state ->
            val base = if (state.error != null) "" else state.expression
            if (base.isEmpty()) {
                return@update recomputeState(
                    state.copy(expression = "1÷(", justEvaluated = false, error = null)
                )
            }
            val next = if (state.justEvaluated) "1÷($base)" else "1÷($base)"
            recomputeState(
                state.copy(
                    expression = next,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (state.error != null) {
                return@update state.copy(error = null, livePreview = null)
            }
            if (state.expression.isEmpty()) return@update state
            val next = CalculatorEngine.deleteLastToken(state.expression)
            recomputeState(
                state.copy(
                    expression = next,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onClearAll() {
        _uiState.update { state ->
            state.copy(
                expression = "",
                lastEvaluatedExpression = "",
                livePreview = null,
                error = null,
                justEvaluated = false,
            )
        }
    }

    fun onEquals() {
        val currentExpr = _uiState.value.expression
        if (currentExpr.isBlank()) return

        // Secret 4-digit PIN gate: if expression is strictly 4 digits matching the saved PIN,
        // clear the display (without logging to history) and open Hidden Settings.
        val storage = vaultStorage
        if (storage != null &&
            currentExpr.length == 4 &&
            currentExpr.all { it.isDigit() } &&
            _uiState.value.vaultSettings.isPinConfigured &&
            storage.verifyPin(currentExpr)
        ) {
            refreshVaultContents()
            _uiState.update { state ->
                state.copy(
                    expression = "",
                    lastEvaluatedExpression = "",
                    livePreview = null,
                    error = null,
                    justEvaluated = false,
                    isVaultUnlocked = true,
                )
            }
            return
        }

        _uiState.update { state ->
            if (state.expression.isBlank()) return@update state
            when (val result = CalculatorEngine.evaluate(state.expression, state.angleUnit)) {
                is EvalResult.Success -> {
                    val cleanExprForResult = result.value.stripTrailingZeros().toPlainString()
                        .replace('-', '−')
                    val shouldRecord = !state.justEvaluated &&
                        hasOperationOrFunction(state.expression)
                    val newHistory = if (shouldRecord) {
                        val entry = HistoryEntry(
                            expression = state.expression,
                            displayExpression = state.displayExpression,
                            result = result.formatted,
                            rawResult = result.value,
                        )
                        (listOf(entry) + state.history).take(100)
                    } else {
                        state.history
                    }
                    state.copy(
                        expression = cleanExprForResult,
                        lastEvaluatedExpression = state.expression,
                        livePreview = null,
                        error = null,
                        justEvaluated = true,
                        history = newHistory,
                    )
                }
                is EvalResult.Failure -> {
                    state.copy(
                        error = result.error,
                        livePreview = null,
                    )
                }
            }
        }
    }

    fun onToggleAngleUnit() {
        _uiState.update { state ->
            val nextUnit = if (state.angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG
            recomputeState(state.copy(angleUnit = nextUnit))
        }
    }

    fun onToggleScientific() {
        _uiState.update { it.copy(isScientificExpanded = !it.isScientificExpanded) }
    }

    fun onToggleInverse() {
        _uiState.update { it.copy(isInverse = !it.isInverse) }
    }

    fun onCycleTheme() {
        _uiState.update { state ->
            val next = when (state.themePreference) {
                ThemePreference.SYSTEM -> ThemePreference.LIGHT
                ThemePreference.LIGHT -> ThemePreference.DARK
                ThemePreference.DARK -> ThemePreference.SYSTEM
            }
            state.copy(themePreference = next)
        }
    }

    fun onOpenHistorySheet() {
        _uiState.update { it.copy(isHistorySheetOpen = true) }
    }

    fun onCloseHistorySheet() {
        _uiState.update { it.copy(isHistorySheetOpen = false) }
    }

    fun onSelectHistoryResult(entry: HistoryEntry) {
        _uiState.update { state ->
            val rawStr = entry.rawResult.stripTrailingZeros().toPlainString().replace('-', '−')
            val next = if (state.justEvaluated || state.error != null || state.expression.isEmpty()) {
                rawStr
            } else {
                state.expression + rawStr
            }
            recomputeState(
                state.copy(
                    expression = next,
                    justEvaluated = false,
                    error = null,
                    isHistorySheetOpen = false,
                )
            )
        }
    }

    fun onSelectHistoryExpression(entry: HistoryEntry) {
        _uiState.update { state ->
            recomputeState(
                state.copy(
                    expression = entry.expression,
                    lastEvaluatedExpression = "",
                    justEvaluated = false,
                    error = null,
                    isHistorySheetOpen = false,
                )
            )
        }
    }

    fun onDeleteHistoryItem(id: String) {
        _uiState.update { state ->
            state.copy(history = state.history.filterNot { it.id == id })
        }
    }

    fun onClearHistory(): Boolean {
        val current = _uiState.value.history
        if (current.isEmpty()) return false
        recentlyClearedHistory = current
        _uiState.update { it.copy(history = emptyList()) }
        return true
    }

    fun onUndoClearHistory() {
        val backup = recentlyClearedHistory ?: return
        recentlyClearedHistory = null
        _uiState.update { it.copy(history = backup) }
    }

    fun onMemoryClear(): Boolean {
        if (!_uiState.value.hasMemory) return false
        _uiState.update { it.copy(memoryValue = null) }
        return true
    }

    fun onMemoryRecall() {
        val mem = _uiState.value.memoryValue ?: return
        if (mem.compareTo(BigDecimal.ZERO) == 0) return
        val formatted = mem.stripTrailingZeros().toPlainString().replace('-', '−')
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            recomputeState(
                state.copy(
                    expression = base + formatted,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onMemoryAdd(): Boolean = updateMemory(isAdd = true)

    fun onMemorySubtract(): Boolean = updateMemory(isAdd = false)

    private fun updateMemory(isAdd: Boolean): Boolean {
        val state = _uiState.value
        val result = CalculatorEngine.evaluate(state.expression, state.angleUnit)
        if (result is EvalResult.Success) {
            val current = state.memoryValue ?: BigDecimal.ZERO
            val updated = if (isAdd) current.add(result.value) else current.subtract(result.value)
            _uiState.update {
                it.copy(memoryValue = if (updated.compareTo(BigDecimal.ZERO) == 0) null else updated)
            }
            return true
        }
        return false
    }

    fun currentCopyText(): String? {
        val state = _uiState.value
        if (state.livePreview != null && !state.justEvaluated) {
            return state.livePreview.replace(",", "")
        }
        if (state.expression.isNotEmpty() && state.error == null) {
            return state.displayExpression.replace(",", "")
        }
        return null
    }

    private fun recomputeState(state: CalculatorUiState): CalculatorUiState {
        if (state.expression.isEmpty() || CalculatorEngine.isIncomplete(state.expression)) {
            return state.copy(livePreview = null, error = null)
        }
        // Only show live preview when there is an operation/function/constant/percent to evaluate
        if (!hasOperationOrFunction(state.expression)) {
            return state.copy(livePreview = null, error = null)
        }
        return when (val eval = CalculatorEngine.evaluate(state.expression, state.angleUnit)) {
            is EvalResult.Success -> state.copy(livePreview = eval.formatted, error = null)
            is EvalResult.Failure -> state.copy(livePreview = null, error = null)
        }
    }

    fun onOpenVaultEntry() {
        refreshVaultContents()
        _uiState.update { it.copy(isVaultUnlocked = true, isPinSetupOpen = false) }
    }

    fun onStartChangePin() {
        val alreadyConfigured = _uiState.value.vaultSettings.isPinConfigured
        _uiState.update { it.copy(isPinSetupOpen = true, isChangingPin = alreadyConfigured) }
    }

    fun onDismissPinSetup() {
        _uiState.update { it.copy(isPinSetupOpen = false, isChangingPin = false) }
    }

    fun onSaveNewPin(pin: String) {
        val storage = vaultStorage ?: return
        val wasChanging = _uiState.value.isChangingPin
        storage.savePin(pin)
        if (!wasChanging) {
            // Enable stealth mode by default after first-time PIN setup
            storage.updateHideSettingsIcon(true)
        }
        val updatedSettings = storage.loadSettings()
        refreshVaultContents()
        _uiState.update {
            it.copy(
                vaultSettings = updatedSettings,
                isPinSetupOpen = false,
                isChangingPin = false,
                isVaultUnlocked = true,
                vaultFeedbackEvent = VaultFeedback.PinSaved(pin),
            )
        }
    }

    fun onDisablePin() {
        val storage = vaultStorage ?: return
        storage.clearPin()
        val updatedSettings = storage.loadSettings()
        _uiState.update {
            it.copy(
                vaultSettings = updatedSettings,
                isVaultUnlocked = false,
                isPinSetupOpen = false,
                isChangingPin = false,
                vaultFeedbackEvent = VaultFeedback.PinRemoved,
            )
        }
    }

    fun onLockVault() {
        _uiState.update { state ->
            val clearHistory = state.vaultSettings.clearHistoryOnLock
            state.copy(
                isVaultUnlocked = false,
                isPinSetupOpen = false,
                isChangingPin = false,
                history = if (clearHistory) emptyList() else state.history,
            )
        }
    }

    fun onAppStopped() {
        val state = _uiState.value
        if (state.vaultSettings.autoLockOnExit && (state.isVaultUnlocked || state.isPinSetupOpen)) {
            onLockVault()
        }
    }

    fun onToggleHideSettingsIcon(hide: Boolean) {
        val storage = vaultStorage ?: return
        storage.updateHideSettingsIcon(hide)
        _uiState.update { it.copy(vaultSettings = storage.loadSettings()) }
    }

    fun onToggleBlockScreenshots(block: Boolean) {
        val storage = vaultStorage ?: return
        storage.updateBlockScreenshots(block)
        _uiState.update { it.copy(vaultSettings = storage.loadSettings()) }
    }

    fun onToggleAutoLock(autoLock: Boolean) {
        val storage = vaultStorage ?: return
        storage.updateAutoLockOnExit(autoLock)
        _uiState.update { it.copy(vaultSettings = storage.loadSettings()) }
    }

    fun onToggleClearHistoryOnLock(clear: Boolean) {
        val storage = vaultStorage ?: return
        storage.updateClearHistoryOnLock(clear)
        _uiState.update { it.copy(vaultSettings = storage.loadSettings()) }
    }

    fun onSaveVaultNote(id: String?, title: String, body: String) {
        val storage = vaultStorage ?: return
        val now = System.currentTimeMillis()
        val updated = if (id == null) {
            listOf(VaultNote(title = title, body = body, updatedAtMillis = now)) + _uiState.value.vaultNotes
        } else {
            _uiState.value.vaultNotes.map { note ->
                if (note.id == id) note.copy(title = title, body = body, updatedAtMillis = now) else note
            }.sortedByDescending { it.updatedAtMillis }
        }
        _uiState.update { it.copy(vaultNotes = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            storage.saveNotes(updated)
            val bytes = storage.calculateVaultStorageBytes()
            _uiState.update { it.copy(vaultStorageBytes = bytes) }
        }
    }

    fun onDeleteVaultNote(id: String) {
        val storage = vaultStorage ?: return
        val updated = _uiState.value.vaultNotes.filterNot { it.id == id }
        _uiState.update { it.copy(vaultNotes = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            storage.saveNotes(updated)
            val bytes = storage.calculateVaultStorageBytes()
            _uiState.update { it.copy(vaultStorageBytes = bytes) }
        }
    }

    fun onImportVaultPhoto(uri: Uri, onComplete: (Boolean) -> Unit) {
        val storage = vaultStorage ?: run {
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                storage.importPhotoFromUri(uri)
            }
            if (imported != null) {
                val bytes = withContext(Dispatchers.IO) { storage.calculateVaultStorageBytes() }
                _uiState.update {
                    it.copy(
                        vaultPhotos = listOf(imported) + it.vaultPhotos,
                        vaultStorageBytes = bytes,
                    )
                }
                onComplete(true)
            } else {
                onComplete(false)
            }
        }
    }

    fun onDeleteVaultPhoto(photo: VaultPhoto) {
        val storage = vaultStorage ?: return
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                storage.deletePhoto(photo)
                storage.calculateVaultStorageBytes()
            }
            _uiState.update { state ->
                state.copy(
                    vaultPhotos = state.vaultPhotos.filterNot { it.id == photo.id },
                    vaultStorageBytes = bytes,
                )
            }
        }
    }

    fun onLoadInstalledApps() {
        val storage = vaultStorage ?: return
        if (_uiState.value.isLoadingInstalledApps) return
        _uiState.update { it.copy(isLoadingInstalledApps = true) }
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                storage.loadInstalledLaunchableApps()
            }
            _uiState.update { it.copy(installedApps = apps, isLoadingInstalledApps = false) }
        }
    }

    fun onSaveVaultApps(apps: List<VaultAppEntry>) {
        val storage = vaultStorage ?: return
        val sorted = apps.sortedBy { it.label.lowercase() }
        _uiState.update { it.copy(vaultApps = sorted) }
        viewModelScope.launch(Dispatchers.IO) {
            storage.saveApps(sorted)
            val bytes = storage.calculateVaultStorageBytes()
            _uiState.update { it.copy(vaultStorageBytes = bytes) }
        }
    }

    fun onRemoveVaultApp(packageName: String) {
        val storage = vaultStorage ?: return
        val updated = _uiState.value.vaultApps.filterNot { it.packageName == packageName }
        _uiState.update { it.copy(vaultApps = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            storage.saveApps(updated)
            val bytes = storage.calculateVaultStorageBytes()
            _uiState.update { it.copy(vaultStorageBytes = bytes) }
        }
    }

    fun onConsumeVaultFeedback() {
        _uiState.update { it.copy(vaultFeedbackEvent = null) }
    }

    private fun hasOperationOrFunction(expr: String): Boolean {
        return expr.any {
            it == '+' || it == '×' || it == '÷' || it == '^' ||
                it == '%' || it == '!' || it == '√' || it == 'π' || it == 'e' ||
                it.isLetter() || (it == '−' && expr.indexOf('−') > 0)
        }
    }
}

class CalculatorViewModelFactory(
    private val vaultStorage: VaultStorage,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CalculatorViewModel::class.java)) {
            return CalculatorViewModel(vaultStorage) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
