package com.example.engine

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthGsm
import android.telephony.CellSignalStrengthLte
import android.telephony.CellSignalStrengthNr
import android.telephony.CellSignalStrengthWcdma
import android.telephony.ServiceState
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.data.model.CellTowerDetails
import com.example.data.model.SignalQuality
import com.example.data.model.SimSlotInfo
import com.example.data.model.TelemetrySnapshot
import com.example.data.model.VoiceProtectionStatus
import com.example.data.model.VolteStatus

class NetworkTelemetryManager(private val context: Context) {

    private val baseTelephony: TelephonyManager? =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    private val connectivityManager: ConnectivityManager? =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val subscriptionManager: SubscriptionManager? =
        context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager

    fun hasPhoneStatePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun collectSnapshot(selectedSimSlot: Int = 0): TelemetrySnapshot {
        val phonePerm = hasPhoneStatePermission()
        val locPerm = hasLocationPermission()
        val fineLocPerm = hasFineLocationPermission()

        // 1. Discover Dual-SIM subscriptions safely
        val sims = readActiveSims(phonePerm)
        val chosenSim = sims.firstOrNull { it.slotIndex == selectedSimSlot } ?: sims.firstOrNull()
        val activeSubId = chosenSim?.subscriptionId ?: -1

        val tm: TelephonyManager? = if (activeSubId != -1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { baseTelephony?.createForSubscriptionId(activeSubId) }.getOrNull() ?: baseTelephony
        } else {
            baseTelephony
        }

        // 2. Connectivity state
        val (isInternetValidated, isWifi, transportName) = readConnectivity()

        // 3. SIM & Operator
        val simState = runCatching { tm?.simState ?: TelephonyManager.SIM_STATE_UNKNOWN }
            .getOrDefault(TelephonyManager.SIM_STATE_UNKNOWN)
        val isSimReady = simState == TelephonyManager.SIM_STATE_READY
        val simStateLabel = simStateName(simState)

        val rawOpName = runCatching {
            val fromNet = tm?.networkOperatorName?.trim().orEmpty()
            val fromSim = tm?.simOperatorName?.trim().orEmpty()
            when {
                fromNet.isNotBlank() -> fromNet
                fromSim.isNotBlank() -> fromSim
                !chosenSim?.carrierName.isNullOrBlank() -> chosenSim!!.carrierName
                else -> "—"
            }
        }.getOrDefault(chosenSim?.carrierName ?: "—")

        val rawMccMnc = runCatching {
            val netOp = tm?.networkOperator?.trim().orEmpty()
            val simOp = tm?.simOperator?.trim().orEmpty()
            when {
                netOp.length >= 5 -> "${netOp.substring(0, 3)}-${netOp.substring(3)}"
                simOp.length >= 5 -> "${simOp.substring(0, 3)}-${simOp.substring(3)}"
                !chosenSim?.mccMnc.isNullOrBlank() -> chosenSim!!.mccMnc
                else -> "—"
            }
        }.getOrDefault(chosenSim?.mccMnc ?: "—")

        val isAsiacell = detectAsiacell(rawOpName, rawMccMnc)
        val isRoaming = runCatching { tm?.isNetworkRoaming ?: false }.getOrDefault(false)

        // 4. Data & Voice network types
        val dataNetTypeInt = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                tm?.dataNetworkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN
            } else {
                @Suppress("DEPRECATION")
                tm?.networkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN
            }
        }.getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)

        val voiceNetTypeInt = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                tm?.voiceNetworkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN
            } else {
                dataNetTypeInt
            }
        }.getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)

        val dataTypeName = networkTypeName(dataNetTypeInt)
        val voiceTypeName = networkTypeName(voiceNetTypeInt)
        val dataGen = networkGeneration(dataNetTypeInt, isWifi)

        val isDataConnected = runCatching {
            tm?.dataState == TelephonyManager.DATA_CONNECTED
        }.getOrDefault(false) || (transportName == "CELLULAR" && isInternetValidated)

        // 5. Service state & Voice availability
        val serviceStateObj = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && (phonePerm || locPerm)) {
                tm?.serviceState
            } else null
        }.getOrNull()

        val voiceStateInt = serviceStateObj?.state
        val voiceStateLabel = when (voiceStateInt) {
            ServiceState.STATE_IN_SERVICE -> "IN_SERVICE"
            ServiceState.STATE_OUT_OF_SERVICE -> "OUT_OF_SERVICE"
            ServiceState.STATE_EMERGENCY_ONLY -> "EMERGENCY_ONLY"
            ServiceState.STATE_POWER_OFF -> "POWER_OFF"
            else -> if (isSimReady && voiceNetTypeInt != TelephonyManager.NETWORK_TYPE_UNKNOWN) "IN_SERVICE" else "UNKNOWN"
        }
        val isVoiceInService = voiceStateLabel == "IN_SERVICE"

        // 6. Signal strength & Cell Tower Details
        val (sigDbm, sigLevel, cellDetails) = readSignalAndCellInfo(tm, fineLocPerm)
        val quality = qualityFromDbm(sigDbm)

        // 7. 5G support check
        val is5gSupported = check5gSupport(tm, dataNetTypeInt)

        // 8. VoLTE / IMS status (honest OS check)
        val volteStatus = detectVolteStatus(tm, serviceStateObj, dataNetTypeInt, voiceNetTypeInt, isVoiceInService)

        // 9. Call Protection assessment
        val voiceProtection = evaluateVoiceProtection(
            isSimReady = isSimReady,
            voiceStateLabel = voiceStateLabel,
            dataNetTypeInt = dataNetTypeInt,
            voiceNetTypeInt = voiceNetTypeInt,
            volteStatus = volteStatus
        )

        // 10. IMEI (strictly respects Android 10+ OS privacy!)
        val (imeiValue, imeiRestricted) = readImeiSafely(tm, phonePerm)

        return TelemetrySnapshot(
            timestampMs = System.currentTimeMillis(),
            hasPhonePermission = phonePerm,
            hasLocationPermission = locPerm,
            isSimReady = isSimReady,
            simStateLabel = simStateLabel,
            activeSlotIndex = chosenSim?.slotIndex ?: selectedSimSlot,
            activeSubscriptionId = activeSubId,
            availableSims = sims,
            operatorName = rawOpName,
            mccMnc = rawMccMnc,
            isAsiacell = isAsiacell,
            isRoaming = isRoaming,
            dataNetworkGen = dataGen,
            dataNetworkType = dataTypeName,
            voiceNetworkType = voiceTypeName,
            isVoiceInService = isVoiceInService,
            voiceServiceStateLabel = voiceStateLabel,
            isDataConnected = isDataConnected,
            isInternetValidated = isInternetValidated,
            activeTransport = transportName,
            isWifiConnected = isWifi,
            is5gSupported = is5gSupported,
            isLteSupported = true,
            signalDbm = sigDbm,
            signalLevel = sigLevel,
            signalQuality = quality,
            volteStatus = volteStatus,
            voiceProtection = voiceProtection,
            imeiValue = imeiValue,
            imeiRestrictedByOs = imeiRestricted,
            cellDetails = cellDetails,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            deviceManufacturer = Build.MANUFACTURER ?: "—",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH ?: "—"
            } else "—"
        )
    }

    fun triggerConnectivityValidationCheck(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val active = cm.activeNetwork ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                cm.reportNetworkConnectivity(active, false)
            }
            true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    private fun readActiveSims(hasPhonePerm: Boolean): List<SimSlotInfo> {
        val sm = subscriptionManager ?: return emptyList()
        if (!hasPhonePerm) return emptyList()
        return runCatching {
            sm.activeSubscriptionInfoList.orEmpty().map { info ->
                val mccStr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.mccString.orEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    info.mcc.takeIf { it > 0 }?.toString().orEmpty()
                }
                val mncStr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.mncString.orEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    info.mnc.takeIf { it > 0 }?.toString()?.padStart(2, '0').orEmpty()
                }
                val mccMnc = if (mccStr.isNotBlank() && mncStr.isNotBlank()) "$mccStr-$mncStr" else "—"
                SimSlotInfo(
                    slotIndex = info.simSlotIndex,
                    subscriptionId = info.subscriptionId,
                    carrierName = info.carrierName?.toString()?.ifBlank { info.displayName?.toString() } ?: "SIM ${info.simSlotIndex + 1}",
                    mccMnc = mccMnc,
                    countryIso = info.countryIso.orEmpty(),
                    isRoaming = info.dataRoaming == SubscriptionManager.DATA_ROAMING_ENABLE
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun readConnectivity(): Triple<Boolean, Boolean, String> {
        val cm = connectivityManager ?: return Triple(false, false, "NONE")
        return runCatching {
            val network = cm.activeNetwork ?: return Triple(false, false, "NONE")
            val caps = cm.getNetworkCapabilities(network) ?: return Triple(false, false, "NONE")
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) || hasInternet
            val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            val isCell = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            val transport = when {
                isCell -> "CELLULAR"
                isWifi -> "WIFI"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                else -> "OTHER"
            }
            Triple(validated, isWifi, transport)
        }.getOrDefault(Triple(false, false, "NONE"))
    }

    @SuppressLint("MissingPermission")
    private fun readSignalAndCellInfo(
        tm: TelephonyManager?,
        hasFineLocation: Boolean
    ): Triple<Int?, Int, CellTowerDetails> {
        if (tm == null) return Triple(null, 0, CellTowerDetails())

        var bestDbm: Int? = null
        var bestLevel = 0
        var details = CellTowerDetails()

        // Try live SignalStrength (works without location on Android 10+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val strength = tm.signalStrength
                if (strength != null) {
                    bestLevel = strength.level
                    val list = strength.cellSignalStrengths
                    val primary = list.firstOrNull { it is CellSignalStrengthNr && it.dbm in -140..-44 }
                        ?: list.firstOrNull { it is CellSignalStrengthLte && it.dbm in -140..-44 }
                        ?: list.firstOrNull { it.dbm in -140..-30 }
                    if (primary != null && primary.dbm in -145..-30) {
                        bestDbm = primary.dbm
                        details = when (primary) {
                            is CellSignalStrengthLte -> details.copy(
                                type = "LTE",
                                rsrpDbm = primary.rsrp.takeIf { it in -140..-44 },
                                rsrqDb = primary.rsrq.takeIf { it in -34..-3 },
                                sinrDb = primary.rssnr.takeIf { it in -20..30 },
                                cqi = primary.cqi.takeIf { it in 0..15 },
                                asu = primary.asuLevel.takeIf { it in 0..97 }
                            )
                            is CellSignalStrengthNr -> details.copy(
                                type = "5G NR",
                                rsrpDbm = primary.ssRsrp.takeIf { it in -140..-44 },
                                rsrqDb = primary.ssRsrq.takeIf { it in -43..-3 },
                                sinrDb = primary.ssSinr.takeIf { it in -23..40 },
                                asu = primary.asuLevel.takeIf { it in 0..97 }
                            )
                            is CellSignalStrengthWcdma -> details.copy(
                                type = "WCDMA",
                                asu = primary.asuLevel.takeIf { it in 0..97 }
                            )
                            is CellSignalStrengthGsm -> details.copy(
                                type = "GSM",
                                asu = primary.asuLevel.takeIf { it in 0..31 }
                            )
                            else -> details
                        }
                    }
                }
            }
        }

        // Enrich with CellInfo when location permission granted
        if (hasFineLocation) {
            runCatching {
                val infos = tm.allCellInfo.orEmpty()
                val registered = infos.firstOrNull { it.isRegistered } ?: infos.firstOrNull()
                if (registered != null) {
                    details = when (registered) {
                        is CellInfoLte -> {
                            val id = registered.cellIdentity
                            val sig = registered.cellSignalStrength
                            if (bestDbm == null && sig.dbm in -145..-30) bestDbm = sig.dbm
                            if (bestLevel == 0) bestLevel = sig.level
                            val earfcn = id.earfcn.takeIf { it != Int.MAX_VALUE && it >= 0 }
                            CellTowerDetails(
                                type = "LTE",
                                cellId = id.ci.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                tacOrLac = id.tac.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                pci = id.pci.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                arfcn = earfcn?.toString() ?: "—",
                                band = earfcnToLteBand(earfcn),
                                rsrpDbm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) sig.rsrp.takeIf { it in -140..-44 } else bestDbm,
                                rsrqDb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) sig.rsrq.takeIf { it in -34..-3 } else null,
                                sinrDb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) sig.rssnr.takeIf { it in -20..30 } else null,
                                cqi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) sig.cqi.takeIf { it in 0..15 } else null,
                                asu = sig.asuLevel.takeIf { it in 0..97 }
                            )
                        }
                        is CellInfoNr -> {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val id = registered.cellIdentity as? android.telephony.CellIdentityNr
                                val sig = registered.cellSignalStrength as? CellSignalStrengthNr
                                if (sig != null && bestDbm == null && sig.dbm in -145..-30) bestDbm = sig.dbm
                                if (sig != null && bestLevel == 0) bestLevel = sig.level
                                val nrarfcn = id?.nrarfcn?.takeIf { it != Int.MAX_VALUE && it >= 0 }
                                CellTowerDetails(
                                    type = "5G NR",
                                    cellId = id?.nci?.takeIf { it != Long.MAX_VALUE }?.toString() ?: "—",
                                    tacOrLac = id?.tac?.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                    pci = id?.pci?.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                    arfcn = nrarfcn?.toString() ?: "—",
                                    band = nrarfcnToBand(nrarfcn),
                                    rsrpDbm = sig?.ssRsrp?.takeIf { it in -140..-44 },
                                    rsrqDb = sig?.ssRsrq?.takeIf { it in -43..-3 },
                                    sinrDb = sig?.ssSinr?.takeIf { it in -23..40 },
                                    asu = sig?.asuLevel?.takeIf { it in 0..97 }
                                )
                            } else details
                        }
                        is CellInfoWcdma -> {
                            val id = registered.cellIdentity
                            val sig = registered.cellSignalStrength
                            if (bestDbm == null && sig.dbm in -145..-30) bestDbm = sig.dbm
                            if (bestLevel == 0) bestLevel = sig.level
                            CellTowerDetails(
                                type = "WCDMA (3G)",
                                cellId = id.cid.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                tacOrLac = id.lac.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                pci = id.psc.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                arfcn = id.uarfcn.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                band = "UMTS",
                                asu = sig.asuLevel.takeIf { it in 0..97 }
                            )
                        }
                        is CellInfoGsm -> {
                            val id = registered.cellIdentity
                            val sig = registered.cellSignalStrength
                            if (bestDbm == null && sig.dbm in -145..-30) bestDbm = sig.dbm
                            if (bestLevel == 0) bestLevel = sig.level
                            CellTowerDetails(
                                type = "GSM (2G)",
                                cellId = id.cid.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                tacOrLac = id.lac.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                arfcn = id.arfcn.takeIf { it != Int.MAX_VALUE }?.toString() ?: "—",
                                band = "GSM",
                                asu = sig.asuLevel.takeIf { it in 0..31 }
                            )
                        }
                        else -> details
                    }
                }
            }
        }

        return Triple(bestDbm, bestLevel.coerceIn(0, 4), details)
    }

    private fun check5gSupport(tm: TelephonyManager?, dataNetType: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        if (dataNetType == TelephonyManager.NETWORK_TYPE_NR) return true
        if (tm == null) return false
        return runCatching {
            val supportedBitmask = tm.supportedRadioAccessFamily
            (supportedBitmask and TelephonyManager.NETWORK_TYPE_BITMASK_NR) != 0L
        }.getOrDefault(false)
    }

    private fun detectVolteStatus(
        tm: TelephonyManager?,
        serviceState: ServiceState?,
        dataNetType: Int,
        voiceNetType: Int,
        isVoiceInService: Boolean
    ): VolteStatus {
        if (tm == null) return VolteStatus.RESTRICTED_BY_OS
        // On some devices/APIs IMS registration state can only be read via reflection/hidden or system perm;
        // check public clues safely without faking!
        val lteVoiceActive = (voiceNetType == TelephonyManager.NETWORK_TYPE_LTE ||
            voiceNetType == TelephonyManager.NETWORK_TYPE_NR) && isVoiceInService
        if (lteVoiceActive) return VolteStatus.ACTIVE

        if (serviceState != null) {
            val ssText = serviceState.toString().uppercase()
            if (ssText.contains("IMSREGISTERED=TRUE") || ssText.contains("VOLTE")) {
                return VolteStatus.ACTIVE
            }
        }

        if (dataNetType == TelephonyManager.NETWORK_TYPE_LTE &&
            voiceNetType != TelephonyManager.NETWORK_TYPE_LTE &&
            voiceNetType != TelephonyManager.NETWORK_TYPE_UNKNOWN
        ) {
            // Voice is falling back to 3G/2G CSFB
            return VolteStatus.UNAVAILABLE
        }

        return VolteStatus.RESTRICTED_BY_OS
    }

    private fun evaluateVoiceProtection(
        isSimReady: Boolean,
        voiceStateLabel: String,
        dataNetTypeInt: Int,
        voiceNetTypeInt: Int,
        volteStatus: VolteStatus
    ): VoiceProtectionStatus {
        if (!isSimReady) return VoiceProtectionStatus.UNKNOWN
        if (voiceStateLabel == "OUT_OF_SERVICE" || voiceStateLabel == "EMERGENCY_ONLY" || voiceStateLabel == "POWER_OFF") {
            return VoiceProtectionStatus.AT_RISK
        }
        val onLte = dataNetTypeInt == TelephonyManager.NETWORK_TYPE_LTE
        if (onLte && volteStatus == VolteStatus.ACTIVE) {
            return VoiceProtectionStatus.PROTECTED
        }
        if (voiceStateLabel == "IN_SERVICE" && voiceNetTypeInt != TelephonyManager.NETWORK_TYPE_UNKNOWN) {
            return VoiceProtectionStatus.PROTECTED
        }
        return VoiceProtectionStatus.UNKNOWN
    }

    @SuppressLint("MissingPermission", "HardwareIds")
    private fun readImeiSafely(tm: TelephonyManager?, hasPhonePerm: Boolean): Pair<String?, Boolean> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return Pair(null, true)
        }
        if (!hasPhonePerm || tm == null) return Pair(null, true)
        return runCatching {
            val imei = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) tm.imei else {
                @Suppress("DEPRECATION")
                tm.deviceId
            }
            if (imei.isNullOrBlank()) Pair(null, true) else Pair(imei, false)
        }.getOrDefault(Pair(null, true))
    }

    private fun detectAsiacell(operatorName: String, mccMnc: String): Boolean {
        val lower = operatorName.lowercase()
        return mccMnc == "418-05" ||
            mccMnc == "41805" ||
            lower.contains("asiacell") ||
            lower.contains("asia cell") ||
            operatorName.contains("آسياسيل") ||
            operatorName.contains("اسياسيل")
    }

    private fun qualityFromDbm(dbm: Int?): SignalQuality = when {
        dbm == null -> SignalQuality.NONE
        dbm >= -85 -> SignalQuality.EXCELLENT
        dbm >= -95 -> SignalQuality.GOOD
        dbm >= -105 -> SignalQuality.FAIR
        else -> SignalQuality.WEAK
    }

    private fun simStateName(state: Int): String = when (state) {
        TelephonyManager.SIM_STATE_READY -> "READY"
        TelephonyManager.SIM_STATE_ABSENT -> "ABSENT"
        TelephonyManager.SIM_STATE_PIN_REQUIRED -> "PIN_REQUIRED"
        TelephonyManager.SIM_STATE_PUK_REQUIRED -> "PUK_REQUIRED"
        TelephonyManager.SIM_STATE_NETWORK_LOCKED -> "LOCKED"
        TelephonyManager.SIM_STATE_NOT_READY -> "NOT_READY"
        else -> "UNKNOWN"
    }

    private fun networkGeneration(type: Int, isWifi: Boolean): String = when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G"
        TelephonyManager.NETWORK_TYPE_UMTS,
        TelephonyManager.NETWORK_TYPE_EVDO_0,
        TelephonyManager.NETWORK_TYPE_EVDO_A,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_EVDO_B,
        TelephonyManager.NETWORK_TYPE_EHRPD,
        TelephonyManager.NETWORK_TYPE_HSPAP,
        TelephonyManager.NETWORK_TYPE_TD_SCDMA -> "3G"
        TelephonyManager.NETWORK_TYPE_GPRS,
        TelephonyManager.NETWORK_TYPE_EDGE,
        TelephonyManager.NETWORK_TYPE_CDMA,
        TelephonyManager.NETWORK_TYPE_1xRTT,
        TelephonyManager.NETWORK_TYPE_IDEN,
        TelephonyManager.NETWORK_TYPE_GSM -> "2G"
        else -> if (isWifi) "Wi-Fi" else "—"
    }

    private fun networkTypeName(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        TelephonyManager.NETWORK_TYPE_LTE -> "LTE (4G)"
        TelephonyManager.NETWORK_TYPE_HSPAP -> "HSPA+ (3G+)"
        TelephonyManager.NETWORK_TYPE_HSPA -> "HSPA (3G)"
        TelephonyManager.NETWORK_TYPE_HSDPA -> "HSDPA (3G)"
        TelephonyManager.NETWORK_TYPE_HSUPA -> "HSUPA (3G)"
        TelephonyManager.NETWORK_TYPE_UMTS -> "UMTS (3G)"
        TelephonyManager.NETWORK_TYPE_EDGE -> "EDGE (2G)"
        TelephonyManager.NETWORK_TYPE_GPRS -> "GPRS (2G)"
        TelephonyManager.NETWORK_TYPE_GSM -> "GSM (2G)"
        TelephonyManager.NETWORK_TYPE_IWLAN -> "IWLAN"
        else -> "Unknown"
    }

    private fun earfcnToLteBand(earfcn: Int?): String {
        if (earfcn == null) return "—"
        return when (earfcn) {
            in 0..599 -> "B1 (2100 MHz)"
            in 600..1199 -> "B2 (1900 MHz)"
            in 1200..1949 -> "B3 (1800 MHz)"
            in 1950..2399 -> "B4 (1700 MHz)"
            in 2400..2649 -> "B5 (850 MHz)"
            in 2750..3449 -> "B7 (2600 MHz)"
            in 3450..3799 -> "B8 (900 MHz)"
            in 6150..6449 -> "B20 (800 MHz)"
            in 9210..9659 -> "B28 (700 MHz)"
            in 37750..38249 -> "B38 (2600 TDD)"
            in 38650..39649 -> "B40 (2300 TDD)"
            in 39650..41589 -> "B41 (2500 TDD)"
            else -> "EARFCN $earfcn"
        }
    }

    private fun nrarfcnToBand(nrarfcn: Int?): String {
        if (nrarfcn == null) return "—"
        return when (nrarfcn) {
            in 620000..653333 -> "n78 (3500 MHz)"
            in 499200..537999 -> "n41 (2500 MHz)"
            in 151600..160600 -> "n28 (700 MHz)"
            in 422000..434000 -> "n1 (2100 MHz)"
            in 361000..376000 -> "n3 (1800 MHz)"
            else -> "NR $nrarfcn"
        }
    }
}
