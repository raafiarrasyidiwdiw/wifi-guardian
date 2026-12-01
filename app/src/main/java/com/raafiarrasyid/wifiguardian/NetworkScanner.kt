
package com.raafiarrasyid.wifiguardian

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.LinkProperties
import android.os.Handler
import android.os.Looper

import java.io.File
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

data class DeviceInfo(
    val ipAddress: String,
    val macAddress: String? = null,
    val deviceName: String? = null,
    val isRouter: Boolean = false
)

object NetworkScanner {

    private val mainHandler = Handler(Looper.getMainLooper())

    private const val THREAD_COUNT = 32
    private const val CONNECT_TIMEOUT = 200
    private const val PING_TIMEOUT = 300
    private const val MAX_HOSTS = 254

    // Port TCP umum untuk mendeteksi perangkat aktif.
    private val commonPorts = listOf(
        80,
        443,
        22,
        445,
        554,
        8080,
        8000,
        5555
    )

    fun scan(
        context: Context,
        callback: (List<DeviceInfo>, String?) -> Unit
    ) {

        val appContext = context.applicationContext

        Thread {

            try {

                // 1. Periksa koneksi Wi-Fi.

                val manager = appContext.getSystemService(
                    Context.CONNECTIVITY_SERVICE
                ) as ConnectivityManager

                val network = manager.activeNetwork
                    ?: throw Exception(
                        "Tidak ada jaringan aktif."
                    )

                val capabilities =
                    manager.getNetworkCapabilities(network)
                        ?: throw Exception(
                            "Informasi jaringan tidak tersedia."
                        )

                if (
                    !capabilities.hasTransport(
                        NetworkCapabilities.TRANSPORT_WIFI
                    )
                ) {
                    throw Exception(
                        "Hubungkan HP ke Wi-Fi terlebih dahulu."
                    )
                }

                // 2. Ambil informasi jaringan.

                val properties = manager.getLinkProperties(network)
                    ?: throw Exception(
                        "Informasi Wi-Fi tidak tersedia."
                    )

                val address = properties.linkAddresses.firstOrNull {
                    it.address is Inet4Address
                } ?: throw Exception(
                    "Alamat IPv4 tidak ditemukan."
                )

                val localAddress = address.address

                val localIp = localAddress.hostAddress
                    ?: throw Exception(
                        "Alamat IP perangkat tidak terbaca."
                    )

                val ipNumber = ipv4ToLong(localAddress)

                val prefix = address.prefixLength

                if (prefix !in 1..30) {
                    throw Exception(
                        "Subnet Wi-Fi tidak didukung: /$prefix"
                    )
                }

                // 3. Hitung subnet IPv4.

                val mask = (
                    0xFFFFFFFFL shl (32 - prefix)
                ) and 0xFFFFFFFFL

                val networkAddress = ipNumber and mask

                val broadcastAddress =
                    networkAddress or (mask xor 0xFFFFFFFFL)

                var start = networkAddress + 1
                var end = broadcastAddress - 1

                // Batasi pemindaian ke maksimal 254 alamat.
                // Untuk subnet besar, gunakan blok /24 lokal.

                if (end - start + 1 > MAX_HOSTS) {

                    val localSubnet =
                        ipNumber and 0xFFFFFF00L

                    start = maxOf(
                        networkAddress + 1,
                        localSubnet + 1
                    )

                    end = minOf(
                        broadcastAddress - 1,
                        localSubnet + 254
                    )
                }

                if (start > end) {
                    throw Exception(
                        "Tidak ditemukan rentang IP yang dapat dipindai."
                    )
                }

                // 4. Ambil gateway IPv4 saja.
                // Mencegah router terdeteksi sebagai fe80::1.

                val gatewayIp = properties.routes
                    .firstOrNull {
                        it.isDefaultRoute &&
                        it.gateway is Inet4Address
                    }
                    ?.gateway
                    ?.hostAddress

                // 5. Mulai pemindaian perangkat.

                val executor = Executors.newFixedThreadPool(
                    THREAD_COUNT
                )

                val detectedDevices = try {

                    val tasks = (start..end)
                        .filter { it != ipNumber }
                        .map { number ->

                            Callable<DeviceInfo?> {

                                try {

                                    val host = InetAddress.getByAddress(
                                        longToIpv4(number)
                                    )

                                    val hostIp =
                                        host.hostAddress ?: return@Callable null

                                    var reachable = false

                                    // Periksa port TCP umum.

                                    for (port in commonPorts) {

                                        try {

                                            Socket().use { socket ->

                                                socket.connect(
                                                    InetSocketAddress(
                                                        host,
                                                        port
                                                    ),
                                                    CONNECT_TIMEOUT
                                                )
                                            }

                                            reachable = true
                                            break

                                        } catch (_: Exception) {
                                            // Port tertutup atau tidak merespons.
                                        }
                                    }

                                    // Pemeriksaan ICMP tambahan.

                                    if (!reachable) {

                                        reachable = try {
                                            host.isReachable(
                                                PING_TIMEOUT
                                            )
                                        } catch (_: Exception) {
                                            false
                                        }
                                    }

                                    if (reachable) {

                                        DeviceInfo(
                                            ipAddress = hostIp,
                                            isRouter = hostIp == gatewayIp
                                        )

                                    } else {
                                        null
                                    }

                                } catch (_: Exception) {
                                    null
                                }
                            }
                        }

                    executor.invokeAll(
                        tasks,
                        60,
                        TimeUnit.SECONDS
                    ).mapNotNull { future ->

                        try {
                            if (
                                !future.isCancelled &&
                                !future.isDone
                            ) {
                                null
                            } else if (future.isCancelled) {
                                null
                            } else {
                                future.get()
                            }

                        } catch (_: Exception) {
                            null
                        }
                    }

                } finally {

                    executor.shutdownNow()
                }

                // 6. Baca cache ARP Android.

                val arpEntries = readArpTable()

                // 7. Gabungkan perangkat tanpa duplikasi IP.

                val deviceMap = detectedDevices.associateBy {
                    it.ipAddress
                }.toMutableMap()

                // 8. Tambahkan informasi MAC jika tersedia.

                deviceMap.replaceAll { ip, device ->

                    device.copy(
                        macAddress = arpEntries[ip]
                    )
                }

                // 9. Pastikan router Huawei muncul satu kali.

                if (gatewayIp != null) {

                    val existing = deviceMap[gatewayIp]

                    deviceMap[gatewayIp] = DeviceInfo(
                        ipAddress = gatewayIp,
                        macAddress = arpEntries[gatewayIp],
                        deviceName = "Router Huawei",
                        isRouter = true
                    )
                }

                // 10. Urutkan berdasarkan alamat IPv4.

                val finalDevices = deviceMap.values
                    .sortedBy {
                        ipv4SortValue(it.ipAddress)
                    }

                // 11. Kirim hasil ke UI.

                mainHandler.post {

                    callback(
                        finalDevices,
                        null
                    )
                }

            } catch (e: Exception) {

                mainHandler.post {

                    callback(
                        emptyList(),
                        e.message ?: "Pemindaian gagal."
                    )
                }
            }

        }.start()
    }

    // Mengubah IPv4 menjadi angka Long.

    private fun ipv4ToLong(
        address: InetAddress
    ): Long {

        val bytes = address.address

        return bytes.fold(0L) { result, byte ->

            (result shl 8) or
                (byte.toLong() and 0xFF)
        }
    }

    // Mengubah angka Long menjadi IPv4.

    private fun longToIpv4(
        number: Long
    ): ByteArray {

        return byteArrayOf(
            (number shr 24).toByte(),
            (number shr 16).toByte(),
            (number shr 8).toByte(),
            number.toByte()
        )
    }

    // Nilai untuk mengurutkan alamat IPv4.

    private fun ipv4SortValue(
        ip: String
    ): Long {

        return try {

            ipv4ToLong(
                InetAddress.getByName(ip)
            )

        } catch (_: Exception) {
            Long.MAX_VALUE
        }
    }

    // Membaca tabel ARP jika diizinkan Android.

    private fun readArpTable(): Map<String, String> {

        val entries = mutableMapOf<String, String>()

        try {

            File("/proc/net/arp")
                .bufferedReader()
                .useLines { lines ->

                    lines.drop(1).forEach { line ->

                        val parts = line.trim()
                            .split(Regex("\\s+"))

                        if (parts.size >= 4) {

                            val ip = parts[0]
                            val mac = parts[3]

                            val validMac = mac.matches(
                                Regex(
                                    "(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}"
                                )
                            )

                            if (
                                validMac &&
                                mac != "00:00:00:00:00:00"
                            ) {

                                entries[ip] = mac.uppercase()
                            }
                        }
                    }
                }

        } catch (_: Exception) {

            // Android mungkin membatasi akses tabel ARP.
        }

        return entries
    }
}
