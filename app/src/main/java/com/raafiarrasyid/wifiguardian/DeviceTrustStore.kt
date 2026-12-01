
package com.raafiarrasyid.wifiguardian

import android.content.Context

object DeviceTrustStore {

    private const val PREF_NAME =
        "wifi_guardian_trusted_devices"

    private fun preferences(context: Context) =
        context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        )

    private fun validMac(device: DeviceInfo): String? {

        val mac = device.macAddress
            ?.trim()
            ?.uppercase()

        return mac?.takeIf {
            it.matches(
                Regex("([0-9A-F]{2}:){5}[0-9A-F]{2}")
            ) && it != "00:00:00:00:00:00"
        }
    }

    // MAC menjadi identitas utama jika tersedia.
    // IP disimpan sebagai identitas cadangan.
    private fun deviceKeys(device: DeviceInfo): List<String> {

        val keys = mutableListOf<String>()

        validMac(device)?.let {
            keys.add("MAC:$it")
        }

        keys.add("IP:${device.ipAddress}")

        return keys.distinct()
    }

    fun getTrustedDevices(
        context: Context
    ): Map<String, String> {

        return preferences(context).all
            .mapNotNull { (key, value) ->

                if (value is String) {
                    key to value
                } else {
                    null
                }
            }
            .toMap()
    }

    fun isTrusted(
        context: Context,
        device: DeviceInfo
    ): Boolean {

        val saved = preferences(context)

        return deviceKeys(device).any { key ->
            saved.contains(key)
        }
    }

    fun getAlias(
        context: Context,
        device: DeviceInfo
    ): String? {

        val saved = preferences(context)

        return deviceKeys(device).firstNotNullOfOrNull { key ->
            saved.getString(key, null)
        }
    }

    fun trustDevice(
        context: Context,
        device: DeviceInfo,
        alias: String
    ) {

        val cleanAlias = alias.trim()

        if (cleanAlias.isEmpty()) return

        val editor = preferences(context).edit()

        deviceKeys(device).forEach { key ->
            editor.putString(key, cleanAlias)
        }

        editor.apply()
    }

    fun removeTrustedDevice(
        context: Context,
        device: DeviceInfo
    ) {

        val editor = preferences(context).edit()

        deviceKeys(device).forEach { key ->
            editor.remove(key)
        }

        editor.apply()
    }
}
