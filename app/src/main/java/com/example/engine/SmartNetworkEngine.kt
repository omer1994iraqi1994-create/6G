package com.example.engine

import com.example.data.model.EventSeverity
import com.example.data.model.NetworkModeId
import com.example.data.model.SmartEngineState
import com.example.data.model.TelemetrySnapshot
import com.example.data.model.VoiceProtectionStatus
import com.example.data.model.VolteStatus

data class EngineEvaluationResult(
    val nextState: SmartEngineState,
    val logEvent: EngineEventPayload?
)

data class EngineEventPayload(
    val severity: EventSeverity,
    val titleEn: String,
    val titleAr: String,
    val detailEn: String,
    val detailAr: String
)

/**
 * Evaluates live telemetry with an anti-flap cooldown so repeated minor fluctuations
 * never spam logs or trigger unstable network recommendations.
 */
class SmartNetworkEngine(private val cooldownMs: Long = 20_000L) {

    private var lastEventTimestampMs = 0L
    private var lastAlertKey: String? = null
    private var wasOnline = true
    private var dropCount = 0

    fun evaluate(
        snapshot: TelemetrySnapshot,
        selectedMode: NetworkModeId,
        monitoringEnabled: Boolean,
        callProtectionEnabled: Boolean
    ): EngineEvaluationResult {
        val now = System.currentTimeMillis()
        if (!monitoringEnabled) {
            return EngineEvaluationResult(
                nextState = SmartEngineState(
                    isMonitoring = false,
                    lastCheckMs = now,
                    dropCount = dropCount,
                    recommendationMode = NetworkModeId.LTE_WCDMA_GSM
                ),
                logEvent = null
            )
        }

        // Detect online -> offline drop transition
        var loggedPayload: EngineEventPayload? = null
        val isOnlineNow = snapshot.isInternetValidated
        if (wasOnline && !isOnlineNow && snapshot.isSimReady) {
            dropCount++
            if (canEmit("drop", now)) {
                loggedPayload = EngineEventPayload(
                    severity = EventSeverity.CRITICAL,
                    titleEn = "Internet Dropout Detected",
                    titleAr = "تم اكتشاف انقطاع الإنترنت",
                    detailEn = "Connection lost on ${snapshot.dataNetworkType}. Check data or tap Refresh.",
                    detailAr = "انقطع الاتصال على شبكة ${snapshot.dataNetworkType}. تحقق من البيانات أو اضغط تحديث."
                )
                markEmitted("drop", now)
            }
        } else if (!wasOnline && isOnlineNow) {
            if (canEmit("recover", now)) {
                loggedPayload = EngineEventPayload(
                    severity = EventSeverity.RECOVERY,
                    titleEn = "Connection Restored",
                    titleAr = "تمت استعادة الاتصال",
                    detailEn = "Online via ${snapshot.activeTransport} (${snapshot.dataNetworkType}).",
                    detailAr = "الاتصال مستقر عبر ${snapshot.activeTransport} (${snapshot.dataNetworkType})."
                )
                markEmitted("recover", now)
            }
        }
        wasOnline = isOnlineNow

        // Determine highest-priority active alert
        val alertKey: String?
        val alertEn: String?
        val alertAr: String?
        val severity: EventSeverity
        val recommendedMode = if (snapshot.is5gSupported && snapshot.volteStatus == VolteStatus.ACTIVE) {
            NetworkModeId.AUTO_5G_4G
        } else {
            NetworkModeId.LTE_WCDMA_GSM
        }

        when {
            callProtectionEnabled && snapshot.isSimReady &&
                snapshot.voiceProtection == VoiceProtectionStatus.AT_RISK -> {
                alertKey = "call_risk_service"
                alertEn = "Incoming calls at risk: Voice service is ${snapshot.voiceServiceStateLabel}."
                alertAr = "خطر على استقبال المكالمات: خدمة الصوت في حالة ${snapshot.voiceServiceStateLabel}."
                severity = EventSeverity.CRITICAL
            }
            callProtectionEnabled && selectedMode == NetworkModeId.LTE_ONLY &&
                snapshot.volteStatus != VolteStatus.ACTIVE -> {
                alertKey = "lte_only_risk"
                alertEn = "LTE Only profile selected without verified VoLTE. Switch to LTE/WCDMA/GSM!"
                alertAr = "تم اختيار LTE Only بدون تأكيد VoLTE. عد إلى وضع LTE/WCDMA/GSM!"
                severity = EventSeverity.WARN
            }
            !snapshot.isInternetValidated -> {
                alertKey = "offline"
                alertEn = "No validated internet connection. Tap Network Settings or Refresh."
                alertAr = "لا يوجد اتصال إنترنت نشط. افتح إعدادات الشبكة أو حدّث الفحص."
                severity = EventSeverity.WARN
            }
            snapshot.signalDbm != null && snapshot.signalDbm < -105 -> {
                alertKey = "weak_signal"
                alertEn = "Weak signal (${snapshot.signalDbm} dBm). Stay on LTE/WCDMA/GSM Auto for stability."
                alertAr = "إشارة ضعيفة (${snapshot.signalDbm} dBm). أبقِ وضع 4G/3G/2G التلقائي للاستقرار."
                severity = EventSeverity.WARN
            }
            else -> {
                alertKey = null
                alertEn = null
                alertAr = null
                severity = EventSeverity.INFO
            }
        }

        if (loggedPayload == null && alertKey != null && alertKey != lastAlertKey && canEmit(alertKey, now)) {
            loggedPayload = EngineEventPayload(
                severity = severity,
                titleEn = when (alertKey) {
                    "call_risk_service" -> "Voice Service Risk"
                    "lte_only_risk" -> "LTE Only Call Warning"
                    "offline" -> "No Internet Access"
                    else -> "Weak Signal Warning"
                },
                titleAr = when (alertKey) {
                    "call_risk_service" -> "خطر على خدمة المكالمات"
                    "lte_only_risk" -> "تحذير LTE Only"
                    "offline" -> "انقطاع الإنترنت"
                    else -> "تحذير ضعف الإشارة"
                },
                detailEn = alertEn.orEmpty(),
                detailAr = alertAr.orEmpty()
            )
            markEmitted(alertKey, now)
        }

        return EngineEvaluationResult(
            nextState = SmartEngineState(
                isMonitoring = true,
                lastCheckMs = now,
                activeAlertEn = alertEn,
                activeAlertAr = alertAr,
                alertSeverity = severity,
                dropCount = dropCount,
                recommendationMode = recommendedMode
            ),
            logEvent = loggedPayload
        )
    }

    private fun canEmit(key: String, now: Long): Boolean {
        return key != lastAlertKey || (now - lastEventTimestampMs) >= cooldownMs
    }

    private fun markEmitted(key: String, now: Long) {
        lastAlertKey = key
        lastEventTimestampMs = now
    }
}
