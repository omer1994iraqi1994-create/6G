package com.example

import com.example.data.model.EventSeverity
import com.example.data.model.NetworkModeId
import com.example.data.model.SignalQuality
import com.example.data.model.TelemetrySnapshot
import com.example.data.model.VoiceProtectionStatus
import com.example.data.model.VolteStatus
import com.example.engine.AsiacellDiagnosticEngine
import com.example.engine.SmartNetworkEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NexoraEngineUnitTest {

    @Test
    fun asiacellWithoutVolteRecommendsSafeLteWcdmaGsm() {
        val snap = TelemetrySnapshot(
            isSimReady = true,
            operatorName = "Asiacell",
            mccMnc = "418-05",
            isAsiacell = true,
            signalDbm = -82,
            signalQuality = SignalQuality.EXCELLENT,
            isInternetValidated = true,
            activeTransport = "CELLULAR",
            volteStatus = VolteStatus.UNAVAILABLE,
            voiceProtection = VoiceProtectionStatus.PROTECTED
        )

        val diag = AsiacellDiagnosticEngine.analyze(snap)
        assertTrue(diag.isAsiacell)
        assertEquals(NetworkModeId.LTE_WCDMA_GSM, diag.recommendedMode)
        assertTrue(diag.healthScore >= 80)
        assertTrue(diag.findingsEn.any { it.contains("Do NOT force LTE Only") })
    }

    @Test
    fun smartEngineFlagsLteOnlyCallRiskWithoutVolte() {
        val engine = SmartNetworkEngine(cooldownMs = 20_000L)
        val snap = TelemetrySnapshot(
            isSimReady = true,
            isInternetValidated = true,
            dataNetworkType = "LTE (4G)",
            signalDbm = -90,
            volteStatus = VolteStatus.UNAVAILABLE,
            voiceProtection = VoiceProtectionStatus.PROTECTED
        )

        val result = engine.evaluate(
            snapshot = snap,
            selectedMode = NetworkModeId.LTE_ONLY,
            monitoringEnabled = true,
            callProtectionEnabled = true
        )

        assertEquals(EventSeverity.WARN, result.nextState.alertSeverity)
        assertNotNull(result.nextState.activeAlertEn)
        assertNotNull(result.logEvent)
    }

    @Test
    fun smartEngineAntiFlapPreventsRepeatedSameKeyLogs() {
        val engine = SmartNetworkEngine(cooldownMs = 60_000L)
        val weakSnap = TelemetrySnapshot(
            isSimReady = true,
            isInternetValidated = true,
            dataNetworkType = "LTE (4G)",
            signalDbm = -112,
            volteStatus = VolteStatus.ACTIVE,
            voiceProtection = VoiceProtectionStatus.PROTECTED
        )

        val first = engine.evaluate(weakSnap, NetworkModeId.LTE_WCDMA_GSM, true, true)
        val second = engine.evaluate(weakSnap, NetworkModeId.LTE_WCDMA_GSM, true, true)

        assertNotNull(first.logEvent)
        assertNull(second.logEvent)
    }

    @Test
    fun smartEngineDetectsVoiceServiceOutageAsCritical() {
        val engine = SmartNetworkEngine()
        val snap = TelemetrySnapshot(
            isSimReady = true,
            isInternetValidated = true,
            dataNetworkType = "LTE (4G)",
            voiceServiceStateLabel = "OUT_OF_SERVICE",
            voiceProtection = VoiceProtectionStatus.AT_RISK
        )

        val result = engine.evaluate(snap, NetworkModeId.LTE_WCDMA_GSM, true, true)
        assertEquals(EventSeverity.CRITICAL, result.nextState.alertSeverity)
    }
}
