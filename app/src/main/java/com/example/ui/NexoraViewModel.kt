package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.EngineEventEntity
import com.example.data.local.SpeedTestEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AsiacellDiagnostic
import com.example.data.model.EventSeverity
import com.example.data.model.NetworkModeId
import com.example.data.model.SignalSample
import com.example.data.model.SmartEngineState
import com.example.data.model.SpeedTestLiveState
import com.example.data.model.SpeedTestPhase
import com.example.data.model.TelemetrySnapshot
import com.example.engine.AppContainer
import com.example.engine.AsiacellDiagnosticEngine
import com.example.engine.NetworkModeController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiFeedback {
    data class Message(val en: String, val ar: String) : UiFeedback
}

class NexoraViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.repository
    private val telemetry = container.telemetryManager
    private val modeController = container.modeController
    private val smartEngine = container.smartEngine
    private val speedEngine = container.speedTestEngine

    val preferences: StateFlow<UserPreferences> = repo.userPreferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val speedHistory: StateFlow<List<SpeedTestEntity>> = repo.speedTestHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val engineEvents: StateFlow<List<EngineEventEntity>> = repo.engineEvents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _snapshot = MutableStateFlow(TelemetrySnapshot())
    val snapshot: StateFlow<TelemetrySnapshot> = _snapshot.asStateFlow()

    private val _signalSamples = MutableStateFlow<List<SignalSample>>(emptyList())
    val signalSamples: StateFlow<List<SignalSample>> = _signalSamples.asStateFlow()

    private val _diagnostic = MutableStateFlow(AsiacellDiagnosticEngine.analyze(TelemetrySnapshot()))
    val diagnostic: StateFlow<AsiacellDiagnostic> = _diagnostic.asStateFlow()

    private val _engineState = MutableStateFlow(SmartEngineState())
    val engineState: StateFlow<SmartEngineState> = _engineState.asStateFlow()

    private val _speedTest = MutableStateFlow(SpeedTestLiveState())
    val speedTest: StateFlow<SpeedTestLiveState> = _speedTest.asStateFlow()

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 4)
    val feedback: SharedFlow<UiFeedback> = _feedback.asSharedFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var speedJob: Job? = null
    private var monitorJob: Job? = null

    init {
        startMonitoringLoop()
    }

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            while (isActive) {
                sampleNow()
                val waitMs = preferences.value.refreshIntervalSec * 1000L
                delay(waitMs.coerceIn(2000L, 10_000L))
            }
        }
    }

    fun refreshNow(showSpinner: Boolean = false) {
        viewModelScope.launch {
            if (showSpinner) _isRefreshing.value = true
            sampleNow()
            if (showSpinner) {
                delay(350)
                _isRefreshing.value = false
            }
        }
    }

    private suspend fun sampleNow() {
        val prefs = preferences.value
        val snap = withContext(Dispatchers.Default) {
            telemetry.collectSnapshot(selectedSimSlot = prefs.selectedSimSlot)
        }
        _snapshot.value = snap

        // Append real dBm sample to waveform buffer (max 60 samples)
        snap.signalDbm?.let { dbm ->
            val current = _signalSamples.value
            val updated = (current + SignalSample(snap.timestampMs, dbm, snap.dataNetworkGen)).takeLast(60)
            _signalSamples.value = updated
        }

        val diag = AsiacellDiagnosticEngine.analyze(snap)
        _diagnostic.value = diag

        val eval = smartEngine.evaluate(
            snapshot = snap,
            selectedMode = prefs.selectedModeId,
            monitoringEnabled = prefs.smartEngineEnabled,
            callProtectionEnabled = prefs.callProtectionEnabled
        )
        _engineState.value = eval.nextState

        eval.logEvent?.let { payload ->
            repo.logEvent(
                severity = payload.severity,
                titleEn = payload.titleEn,
                titleAr = payload.titleAr,
                detailEn = payload.detailEn,
                detailAr = payload.detailAr,
                networkType = snap.dataNetworkType,
                signalDbm = snap.signalDbm
            )
        }
    }

    fun isModeSupported(mode: NetworkModeId): Boolean =
        modeController.isModeSupported(mode, _snapshot.value.is5gSupported)

    fun selectNetworkMode(mode: NetworkModeId) {
        viewModelScope.launch {
            repo.saveSelectedMode(mode)
            val snap = _snapshot.value
            repo.logEvent(
                severity = if (mode.callSafe) EventSeverity.INFO else EventSeverity.WARN,
                titleEn = "Target Mode Saved: ${mode.titleEn}",
                titleAr = "تم حفظ الوضع: ${mode.titleAr}",
                detailEn = if (mode.callSafe) {
                    "Open system Radio Info or Mobile Settings to confirm if needed."
                } else {
                    "Warning: ${mode.titleEn} can block incoming calls without active VoLTE!"
                },
                detailAr = if (mode.callSafe) {
                    "افتح معلومات الراديو أو إعدادات الجوال لتأكيد التغيير عند الحاجة."
                } else {
                    "تحذير: وضع ${mode.titleAr} قد يمنع استقبال المكالمات بدون VoLTE!"
                },
                networkType = snap.dataNetworkType,
                signalDbm = snap.signalDbm
            )
            _feedback.tryEmit(
                UiFeedback.Message(
                    en = if (mode.callSafe) {
                        "Saved ${mode.titleEn}. Use Radio Info or Mobile Settings to apply on OS."
                    } else {
                        "Warning: ${mode.titleEn} may block incoming calls without VoLTE!"
                    },
                    ar = if (mode.callSafe) {
                        "تم حفظ ${mode.titleAr}. استخدم معلومات الراديو أو إعدادات الشبكة للتطبيق."
                    } else {
                        "تحذير: قد يمنع ${mode.titleAr} استقبال المكالمات بدون VoLTE!"
                    }
                )
            )
            sampleNow()
        }
    }

    fun restoreDefaultMode() {
        viewModelScope.launch {
            repo.restoreDefaultMode()
            _feedback.tryEmit(
                UiFeedback.Message(
                    en = "Default restored: LTE / WCDMA / GSM (Call Safe)",
                    ar = "تمت إعادة الافتراضي: LTE / WCDMA / GSM (آمن للمكالمات)"
                )
            )
            repo.logEvent(
                severity = EventSeverity.RECOVERY,
                titleEn = "Default Mode Restored",
                titleAr = "إعادة الإعداد الافتراضي",
                detailEn = "Reverted target profile to LTE / WCDMA / GSM Auto.",
                detailAr = "تمت إعادة الوضع المستهدف إلى 4G/3G/2G التلقائي.",
                networkType = _snapshot.value.dataNetworkType,
                signalDbm = _snapshot.value.signalDbm
            )
            sampleNow()
        }
    }

    fun openRadioInfo() {
        handleLaunchResult(modeController.openRadioInfo())
    }

    fun openMethod1RadioInfo() {
        handleLaunchResult(modeController.openMethod1RadioInfo())
    }

    fun openMethod2Android11() {
        handleLaunchResult(modeController.openMethod2Android11Plus())
    }

    fun openDialerWithCode() {
        if (!modeController.openDialerWithRadioCode()) {
            copyRadioCode()
        } else {
            _feedback.tryEmit(
                UiFeedback.Message(
                    en = "Opened Phone dialer with *#*#4636#*#* ready.",
                    ar = "تم فتح لوحة الاتصال مع الرمز *#*#4636#*#* جاهزاً."
                )
            )
        }
    }

    private fun handleLaunchResult(result: NetworkModeController.LaunchResult) {
        when (result) {
            NetworkModeController.LaunchResult.Opened -> Unit
            is NetworkModeController.LaunchResult.FallbackOpened -> {
                _feedback.tryEmit(
                    UiFeedback.Message(
                        en = "Direct Radio Info restricted by OEM. Opened Mobile Settings & copied *#*#4636#*#*.",
                        ar = "النظام قيّد الفتح المباشر. تم فتح إعدادات الشبكة ونسخ *#*#4636#*#*."
                    )
                )
            }
            NetworkModeController.LaunchResult.DialerCodeCopied -> {
                _feedback.tryEmit(
                    UiFeedback.Message(
                        en = "Code *#*#4636#*#* copied. Dial it in your Phone app.",
                        ar = "تم نسخ الرمز *#*#4636#*#*. اطلبه في تطبيق الهاتف."
                    )
                )
            }
        }
    }

    fun openMobileNetworkSettings() {
        if (!modeController.openMobileNetworkSettings()) {
            _feedback.tryEmit(
                UiFeedback.Message(
                    en = "Could not open Mobile Network Settings on this device.",
                    ar = "تعذر فتح إعدادات شبكة الجوال على هذا الجهاز."
                )
            )
        }
    }

    fun openInternetQuickPanel() {
        modeController.openInternetQuickPanel()
    }

    fun openAppSettings() {
        modeController.openAppPermissionSettings()
    }

    fun copyRadioCode() {
        if (modeController.copyRadioCode()) {
            _feedback.tryEmit(
                UiFeedback.Message(
                    en = "Code *#*#4636#*#* copied to clipboard",
                    ar = "تم نسخ الرمز *#*#4636#*#* إلى الحافظة"
                )
            )
        }
    }

    fun triggerRecoveryCheck() {
        viewModelScope.launch {
            val sent = withContext(Dispatchers.Default) {
                telemetry.triggerConnectivityValidationCheck()
            }
            sampleNow()
            _feedback.tryEmit(
                UiFeedback.Message(
                    en = if (sent) "Connectivity check dispatched to Android OS"
                    else "No active network found to revalidate",
                    ar = if (sent) "تم إرسال فحص الاتصال إلى نظام أندرويد"
                    else "لا يوجد اتصال نشط لإعادة فحصه"
                )
            )
            repo.logEvent(
                severity = EventSeverity.INFO,
                titleEn = "Manual Recovery Check",
                titleAr = "فحص استعادة يدوي",
                detailEn = if (sent) "Dispatched network revalidation check." else "No active network interface.",
                detailAr = if (sent) "تم إرسال طلب إعادة التحقق من الشبكة." else "لا توجد واجهة اتصال نشطة.",
                networkType = _snapshot.value.dataNetworkType,
                signalDbm = _snapshot.value.signalDbm
            )
        }
    }

    fun startSpeedTest() {
        if (!_snapshot.value.isInternetValidated) {
            _speedTest.value = SpeedTestLiveState(
                phase = SpeedTestPhase.ERROR,
                errorMessage = if (preferences.value.languageCode == "ar") {
                    "لا يوجد اتصال إنترنت نشط. تحقق من البيانات أو Wi-Fi."
                } else {
                    "No active internet connection detected."
                }
            )
            return
        }
        speedJob?.cancel()
        speedJob = viewModelScope.launch {
            speedEngine.runRealSpeedTest().collect { state ->
                _speedTest.value = state
                if (state.phase == SpeedTestPhase.COMPLETE) {
                    val snap = _snapshot.value
                    repo.saveSpeedTest(
                        SpeedTestEntity(
                            timestampMs = System.currentTimeMillis(),
                            downloadMbps = state.downloadMbps,
                            uploadMbps = state.uploadMbps,
                            pingMs = state.pingMs,
                            jitterMs = state.jitterMs,
                            stabilityPercent = state.stabilityPercent,
                            networkType = if (snap.isWifiConnected) "Wi-Fi" else snap.dataNetworkType,
                            operatorName = if (snap.isWifiConnected) "Wi-Fi" else snap.operatorName,
                            signalDbm = snap.signalDbm
                        )
                    )
                }
            }
        }
    }

    fun stopSpeedTest() {
        speedJob?.cancel()
        speedJob = null
        _speedTest.value = SpeedTestLiveState(phase = SpeedTestPhase.IDLE)
    }

    fun deleteSpeedTest(id: Long) {
        viewModelScope.launch { repo.deleteSpeedTest(id) }
    }

    fun clearSpeedHistory() {
        viewModelScope.launch { repo.clearSpeedTests() }
    }

    fun clearEventLogs() {
        viewModelScope.launch { repo.clearEvents() }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { repo.setLanguageCode(code) }
    }

    fun setSmartEngineEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setSmartEngineEnabled(enabled) }
    }

    fun setCallProtectionEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setCallProtectionEnabled(enabled) }
    }

    fun setSelectedSimSlot(slot: Int) {
        viewModelScope.launch {
            repo.setSelectedSimSlot(slot)
            _signalSamples.value = emptyList()
            sampleNow()
        }
    }

    fun setRefreshInterval(seconds: Int) {
        viewModelScope.launch { repo.setRefreshIntervalSec(seconds) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NexoraViewModel(container) as T
        }
    }
}
