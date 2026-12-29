package com.example.data.model

enum class NetworkModeId(
    val titleEn: String,
    val titleAr: String,
    val descEn: String,
    val descAr: String,
    val requires5g: Boolean = false,
    val callSafe: Boolean = true,
    val systemControlled: Boolean = true,
    val recommendedForAsiacell: Boolean = false
) {
    SMART_AUTO(
        titleEn = "Smart Network Auto",
        titleAr = "الشبكة الذكية التلقائية",
        descEn = "Prioritizes fastest stable 4G/5G while guarding incoming calls.",
        descAr = "يوازن بين سرعة 4G/5G وحماية استقبال المكالمات تلقائياً.",
        callSafe = true,
        recommendedForAsiacell = true
    ),
    AUTO_5G_4G(
        titleEn = "5G / 4G Auto",
        titleAr = "5G / 4G تلقائي",
        descEn = "Uses 5G NR where available with smooth fallback to 4G/3G calls.",
        descAr = "يستخدم 5G عند توفره مع الرجوع السلس لـ 4G والمكالمات.",
        requires5g = true,
        callSafe = true
    ),
    NR_ONLY(
        titleEn = "5G Only (NR)",
        titleAr = "5G فقط (NR)",
        descEn = "Requires 5G SA/VoNR coverage. Calls may fail without VoNR.",
        descAr = "يتطلب تغطية 5G SA وVoNR؛ قد تتوقف المكالمات بدونهما.",
        requires5g = true,
        callSafe = false
    ),
    LTE_WCDMA_GSM(
        titleEn = "LTE / WCDMA / GSM",
        titleAr = "4G / 3G / 2G تلقائي",
        descEn = "Best all-round safe mode for stable 4G data and reliable voice calls.",
        descAr = "أفضل وضع آمن يجمع إنترنت 4G مستقر مع استقبال المكالمات.",
        callSafe = true,
        recommendedForAsiacell = true
    ),
    LTE_WCDMA(
        titleEn = "LTE / WCDMA",
        titleAr = "4G / 3G",
        descEn = "4G internet with 3G CSFB voice fallback for incoming calls.",
        descAr = "إنترنت 4G مع رجوع إلى 3G لاستقبال المكالمات.",
        callSafe = true
    ),
    LTE_GSM(
        titleEn = "LTE / GSM",
        titleAr = "4G / 2G",
        descEn = "4G internet with 2G fallback where 3G is congested.",
        descAr = "إنترنت 4G مع رجوع إلى 2G عند ازدحام 3G.",
        callSafe = true
    ),
    LTE_ONLY(
        titleEn = "4G LTE Only",
        titleAr = "4G LTE فقط",
        descEn = "Blocks 3G/2G fallback. Incoming calls FAIL if VoLTE is inactive!",
        descAr = "يعطل الرجوع إلى 3G/2G. ستفشل المكالمات بدون VoLTE!",
        callSafe = false
    ),
    WCDMA_ONLY(
        titleEn = "3G Only (WCDMA)",
        titleAr = "3G فقط (WCDMA)",
        descEn = "Dedicated 3G band for weak LTE zones or voice-first stability.",
        descAr = "مناسب لمناطق ضعف 4G أو لاستقرار المكالمات العالي.",
        callSafe = true
    ),
    GSM_ONLY(
        titleEn = "2G Only (GSM)",
        titleAr = "2G فقط (GSM)",
        descEn = "Maximum battery & voice reach; very slow internet data.",
        descAr = "أقصى عمر بطارية وتغطية مكالمات مع إنترنت بطيء جداً.",
        callSafe = true
    )
}

enum class VoiceProtectionStatus {
    PROTECTED,
    AT_RISK,
    UNKNOWN
}

enum class VolteStatus {
    ACTIVE,
    UNAVAILABLE,
    RESTRICTED_BY_OS
}

enum class SignalQuality {
    EXCELLENT,
    GOOD,
    FAIR,
    WEAK,
    NONE
}

enum class SpeedTestPhase {
    IDLE,
    PING,
    DOWNLOAD,
    UPLOAD,
    COMPLETE,
    ERROR
}

enum class EventSeverity {
    INFO,
    WARN,
    CRITICAL,
    RECOVERY
}

data class SimSlotInfo(
    val slotIndex: Int,
    val subscriptionId: Int,
    val carrierName: String,
    val mccMnc: String,
    val countryIso: String,
    val isRoaming: Boolean
)

data class CellTowerDetails(
    val type: String = "—",
    val cellId: String = "—",
    val tacOrLac: String = "—",
    val pci: String = "—",
    val arfcn: String = "—",
    val band: String = "—",
    val rsrpDbm: Int? = null,
    val rsrqDb: Int? = null,
    val sinrDb: Int? = null,
    val cqi: Int? = null,
    val asu: Int? = null
)

data class TelemetrySnapshot(
    val timestampMs: Long = System.currentTimeMillis(),
    val hasPhonePermission: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val isSimReady: Boolean = false,
    val simStateLabel: String = "UNKNOWN",
    val activeSlotIndex: Int = 0,
    val activeSubscriptionId: Int = -1,
    val availableSims: List<SimSlotInfo> = emptyList(),
    val operatorName: String = "—",
    val mccMnc: String = "—",
    val isAsiacell: Boolean = false,
    val isRoaming: Boolean = false,
    val dataNetworkGen: String = "—",
    val dataNetworkType: String = "—",
    val voiceNetworkType: String = "—",
    val isVoiceInService: Boolean = false,
    val voiceServiceStateLabel: String = "UNKNOWN",
    val isDataConnected: Boolean = false,
    val isInternetValidated: Boolean = false,
    val activeTransport: String = "NONE",
    val isWifiConnected: Boolean = false,
    val is5gSupported: Boolean = false,
    val isLteSupported: Boolean = true,
    val signalDbm: Int? = null,
    val signalLevel: Int = 0,
    val signalQuality: SignalQuality = SignalQuality.NONE,
    val volteStatus: VolteStatus = VolteStatus.RESTRICTED_BY_OS,
    val voiceProtection: VoiceProtectionStatus = VoiceProtectionStatus.UNKNOWN,
    val imeiValue: String? = null,
    val imeiRestrictedByOs: Boolean = true,
    val cellDetails: CellTowerDetails = CellTowerDetails(),
    val deviceModel: String = "—",
    val deviceManufacturer: String = "—",
    val androidVersion: String = "—",
    val sdkInt: Int = 0,
    val securityPatch: String = "—"
)

data class SignalSample(
    val timestampMs: Long,
    val dbm: Int,
    val networkGen: String
)

data class AsiacellDiagnostic(
    val isAsiacell: Boolean,
    val carrierDisplay: String,
    val summaryEn: String,
    val summaryAr: String,
    val recommendedMode: NetworkModeId,
    val healthScore: Int,
    val findingsEn: List<String>,
    val findingsAr: List<String>
)

data class SpeedTestLiveState(
    val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
    val progress: Float = 0f,
    val currentMbps: Float = 0f,
    val downloadMbps: Float = 0f,
    val uploadMbps: Float = 0f,
    val pingMs: Float = 0f,
    val jitterMs: Float = 0f,
    val stabilityPercent: Int = 0,
    val throughputSamples: List<Float> = emptyList(),
    val errorMessage: String? = null
)

data class SmartEngineState(
    val isMonitoring: Boolean = true,
    val lastCheckMs: Long = 0L,
    val activeAlertEn: String? = null,
    val activeAlertAr: String? = null,
    val alertSeverity: EventSeverity = EventSeverity.INFO,
    val dropCount: Int = 0,
    val recommendationMode: NetworkModeId = NetworkModeId.LTE_WCDMA_GSM
)
