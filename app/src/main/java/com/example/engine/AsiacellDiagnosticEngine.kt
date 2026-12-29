package com.example.engine

import com.example.data.model.AsiacellDiagnostic
import com.example.data.model.NetworkModeId
import com.example.data.model.SignalQuality
import com.example.data.model.TelemetrySnapshot
import com.example.data.model.VoiceProtectionStatus
import com.example.data.model.VolteStatus

object AsiacellDiagnosticEngine {

    fun analyze(snapshot: TelemetrySnapshot): AsiacellDiagnostic {
        val findingsEn = mutableListOf<String>()
        val findingsAr = mutableListOf<String>()
        var score = 100

        if (!snapshot.isSimReady) {
            score -= 50
            findingsEn += "SIM is not ready or missing. Insert an active SIM to run cellular diagnostics."
            findingsAr += "الشريحة غير جاهزة أو مفقودة. أدخل شريحة فعالة لبدء تشخيص الشبكة."
        } else {
            findingsEn += "SIM slot ${snapshot.activeSlotIndex + 1} is ready (${snapshot.operatorName} ${snapshot.mccMnc})."
            findingsAr += "الشريحة رقم ${snapshot.activeSlotIndex + 1} جاهزة (${snapshot.operatorName} ${snapshot.mccMnc})."
        }

        when (snapshot.signalQuality) {
            SignalQuality.EXCELLENT -> {
                findingsEn += "Signal strength is excellent (${snapshot.signalDbm} dBm)."
                findingsAr += "قوة الإشارة ممتازة (${snapshot.signalDbm} dBm)."
            }
            SignalQuality.GOOD -> {
                score -= 5
                findingsEn += "Signal strength is good (${snapshot.signalDbm} dBm)."
                findingsAr += "قوة الإشارة جيدة (${snapshot.signalDbm} dBm)."
            }
            SignalQuality.FAIR -> {
                score -= 18
                findingsEn += "Moderate signal (${snapshot.signalDbm} dBm). Indoor walls may reduce LTE speed."
                findingsAr += "الإشارة متوسطة (${snapshot.signalDbm} dBm). قد تؤثر الجدران على سرعة 4G."
            }
            SignalQuality.WEAK -> {
                score -= 35
                findingsEn += "Weak signal (${snapshot.signalDbm} dBm). Move toward a window or switch to LTE/WCDMA/GSM."
                findingsAr += "الإشارة ضعيفة (${snapshot.signalDbm} dBm). يُنصح بالبقاء على وضع 4G/3G/2G التلقائي."
            }
            SignalQuality.NONE -> {
                score -= 25
                findingsEn += "dBm reading unavailable. Grant Location access or verify cellular coverage."
                findingsAr += "قراءة dBm غير متوفرة. امنح صلاحية الموقع أو تحقق من التغطية."
            }
        }

        when (snapshot.volteStatus) {
            VolteStatus.ACTIVE -> {
                findingsEn += "VoLTE / IMS appears active — HD voice over LTE is supported."
                findingsAr += "خدمة VoLTE / IMS نشطة — يمكنك استقبال المكالمات أثناء اتصال 4G."
            }
            VolteStatus.UNAVAILABLE -> {
                score -= 10
                findingsEn += "Voice uses 3G/2G fallback (CSFB). Do NOT force LTE Only or incoming calls will fail."
                findingsAr += "المكالمات تعتمد على الرجوع لـ 3G/2G. لا تفعّل LTE Only حتى لا تتوقف المكالمات."
            }
            VolteStatus.RESTRICTED_BY_OS -> {
                findingsEn += "VoLTE status is hidden by Android OS. Keep LTE/WCDMA/GSM Auto for guaranteed call safety."
                findingsAr += "حالة VoLTE مقيدة من أندرويد. أبقِ الوضع على LTE/WCDMA/GSM لحماية المكالمات."
            }
        }

        if (snapshot.voiceProtection == VoiceProtectionStatus.AT_RISK) {
            score -= 35
            findingsEn += "Call reception is AT RISK! Check voice service immediately."
            findingsAr += "استقبال المكالمات في خطر! تحقق من خدمة الصوت فوراً."
        }

        if (!snapshot.isInternetValidated) {
            score -= 20
            findingsEn += "Internet validation failed. Verify mobile data toggle and APN settings."
            findingsAr += "تعذر التحقق من اتصال الإنترنت. تحقق من بيانات الجوال وإعدادات APN."
        } else {
            findingsEn += "Internet data path is online via ${snapshot.activeTransport}."
            findingsAr += "مسار الإنترنت يعمل بنجاح عبر ${snapshot.activeTransport}."
        }

        val recommended = when {
            snapshot.isAsiacell && snapshot.volteStatus == VolteStatus.ACTIVE && snapshot.is5gSupported ->
                NetworkModeId.AUTO_5G_4G
            snapshot.isAsiacell ->
                NetworkModeId.LTE_WCDMA_GSM
            snapshot.is5gSupported ->
                NetworkModeId.AUTO_5G_4G
            else ->
                NetworkModeId.LTE_WCDMA_GSM
        }

        val summaryEn = if (snapshot.isAsiacell) {
            "Asiacell Iraq profile active. Best balance for stable 4G data + guaranteed incoming calls is ${recommended.titleEn}."
        } else {
            "Carrier diagnostics active for ${snapshot.operatorName}. Recommended safe mode: ${recommended.titleEn}."
        }

        val summaryAr = if (snapshot.isAsiacell) {
            "ملف آسياسيل العراق مفعّل. أفضل إعداد لإنترنت 4G مستقر مع استقبال المكالمات هو ${recommended.titleAr}."
        } else {
            "تشخيص الشبكة لشركة ${snapshot.operatorName}. الوضع الآمن المقترح: ${recommended.titleAr}."
        }

        return AsiacellDiagnostic(
            isAsiacell = snapshot.isAsiacell,
            carrierDisplay = if (snapshot.isAsiacell) "Asiacell (418-05)" else snapshot.operatorName,
            summaryEn = summaryEn,
            summaryAr = summaryAr,
            recommendedMode = recommended,
            healthScore = score.coerceIn(5, 100),
            findingsEn = findingsEn,
            findingsAr = findingsAr
        )
    }
}
