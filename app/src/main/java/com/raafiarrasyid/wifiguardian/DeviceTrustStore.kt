
package com.raafiarrasyid.wifiguardian

import android.content.Context

object DeviceTrustStore {

    private const val PREF_NAME = "wifi_guardian_trusted_devices"

    private fun preferences(context: Context) =
        context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        )

    // MAC lebih diutamakan karena IP dapat berubah.
    // Jika MAC tidak tersedia, gunakan IP sementara.
    fun deviceKey(device: DeviceInfo): String {
        val mac = device.macAddress
            ?.trim()
            ?.uppercase()
            ?.takeIf {
                it.matches(
                    Regex("([0-9A-F]{2}:){5}[0-9A-F]{2}")
                ) && it != "00:00:00:00:00:00"
            }

        return if (mac != null) {
            "MAC:$mac"
        } else {
            "IP:${device.ipAddress}"
        }
    }

    fun getTrustedDevices(context: Context): Map<String, String> {
        return preferences(context).all
            .filter { it.value is String }
            .mapNotNull { (key, value) ->
                if (value is String) key to value else null
            }
            .toMap()
    }

    fun isTrusted(
        context: Context,
        device: DeviceInfo
    ): Boolean {
        return getTrustedDevices(context)
            .containsKey(deviceKey(device))
    }

    fun trustDevice(
        context: Context,
        device: DeviceInfo,
        alias: String
    ) {
        val cleanAlias = alias.trim()

        if (cleanAlias.isEmpty()) return

        preferences(context).edit()
            .putString(deviceKey(device), cleanAlias)
            .apply()
    }

    fun removeTrustedDevice(
        context: Context,
        device: DeviceInfo
    ) {
        preferences(context).edit()
            .remove(deviceKey(device))
            .apply()
    }

    fun getAlias(
        context: Context,
        device: DeviceInfo
    ): String? {
        return preferences(context)
            .getString(deviceKey(device), null)
    }
}
