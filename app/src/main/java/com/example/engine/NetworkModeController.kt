package com.example.engine

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.data.model.NetworkModeId

class NetworkModeController(private val context: Context) {

    sealed class LaunchResult {
        data object Opened : LaunchResult()
        data class FallbackOpened(val screen: String) : LaunchResult()
        data object DialerCodeCopied : LaunchResult()
    }

    fun isModeSupported(mode: NetworkModeId, is5gSupported: Boolean): Boolean {
        if (mode.requires5g && !is5gSupported) return false
        return true
    }

    /**
     * Method 1 — Classic Android Radio Info screen (works on Android 7–10 and many OEM ROMs).
     */
    fun openMethod1RadioInfo(): LaunchResult {
        val candidates = listOf(
            ComponentName("com.android.settings", "com.android.settings.RadioInfo"),
            ComponentName("com.android.phone", "com.android.phone.settings.RadioInfo")
        )
        return tryLaunchComponents(candidates)
    }

    /**
     * Method 2 — Android 11+ / Testing Settings / Phone Info activity used in modern 4G Switcher apps.
     */
    fun openMethod2Android11Plus(): LaunchResult {
        val candidates = listOf(
            ComponentName("com.android.phone", "com.android.phone.settings.RadioInfo"),
            ComponentName("com.android.settings", "com.android.settings.Settings\$TestingSettingsActivity"),
            ComponentName("com.android.settings", "com.android.settings.TestingSettings"),
            ComponentName("com.android.phone", "com.android.phone.settings.PreferredNetworkTypeListPreference"),
            ComponentName("com.android.settings", "com.android.settings.RadioInfo")
        )
        return tryLaunchComponents(candidates)
    }

    /**
     * General entry that picks the best method for the current Android API level.
     */
    fun openRadioInfo(): LaunchResult {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            openMethod2Android11Plus()
        } else {
            openMethod1RadioInfo()
        }
    }

    private fun tryLaunchComponents(candidates: List<ComponentName>): LaunchResult {
        for (comp in candidates) {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                component = comp
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return LaunchResult.Opened
        }

        // Safe fallback: copy code & open Mobile Network Settings
        copyRadioCode()
        return if (openMobileNetworkSettings()) {
            LaunchResult.FallbackOpened("mobile_settings")
        } else {
            LaunchResult.DialerCodeCopied
        }
    }

    /**
     * Opens the Phone dialer pre-filled with *#*#4636#*#* using zero-permission ACTION_DIAL
     * (never places a call automatically).
     */
    fun openDialerWithRadioCode(): Boolean {
        copyRadioCode()
        val encodedCode = Uri.encode("*#*#4636#*#*")
        return runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$encodedCode")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openMobileNetworkSettings(): Boolean {
        val actions = listOf(
            Settings.ACTION_DATA_ROAMING_SETTINGS,
            Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
            Settings.ACTION_WIRELESS_SETTINGS,
            Settings.ACTION_SETTINGS
        )
        for (action in actions) {
            val ok = runCatching {
                context.startActivity(
                    Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    fun openInternetQuickPanel(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.startActivity(
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
        } else {
            openMobileNetworkSettings()
        }
    }

    fun openAppPermissionSettings(): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun copyRadioCode(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Radio Info Code", "*#*#4636#*#*"))
            true
        }.getOrDefault(false)
    }
}
