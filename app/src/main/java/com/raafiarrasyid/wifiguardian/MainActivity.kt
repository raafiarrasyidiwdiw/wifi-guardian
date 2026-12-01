
package com.raafiarrasyid.wifiguardian

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DarkBackground = Color(0xFF090D14)
private val CardBackground = Color(0xFF151D29)
private val AccentBlue = Color(0xFF42A5F5)
private val AccentGreen = Color(0xFF35D39A)
private val AccentRed = Color(0xFFFF5252)
private val AccentOrange = Color(0xFFFFB74D)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = DarkBackground,
                    surface = CardBackground,
                    primary = AccentBlue
                )
            ) {
                Dashboard()
            }
        }
    }
}

@Composable
fun Dashboard() {

    val context = LocalContext.current

    var showScanner by remember {
        mutableStateOf(false)
    }

    var status by remember {
        mutableStateOf("Siap diperiksa")
    }

    var description by remember {
        mutableStateOf(
            "Hubungkan perangkat ke Wi-Fi untuk memulai pemeriksaan."
        )
    }

    var statusColor by remember {
        mutableStateOf(AccentGreen)
    }

    var checked by remember {
        mutableStateOf(false)
    }

    fun checkNetwork() {

        try {
            val manager = context.getSystemService(
                Context.CONNECTIVITY_SERVICE
            ) as ConnectivityManager

            val network = manager.activeNetwork
            val capabilities =
                manager.getNetworkCapabilities(network)

            when {

                capabilities == null -> {
                    status = "Tidak Terhubung"
                    description = "Tidak ditemukan koneksi aktif."
                    statusColor = AccentRed
                }

                capabilities.hasTransport(
                    NetworkCapabilities.TRANSPORT_WIFI
                ) -> {
                    status = "Wi-Fi Terhubung"
                    description = "Jaringan Wi-Fi berhasil terdeteksi."
                    statusColor = AccentGreen
                }

                capabilities.hasTransport(
                    NetworkCapabilities.TRANSPORT_CELLULAR
                ) -> {
                    status = "Data Seluler Aktif"
                    description = "Perangkat menggunakan jaringan seluler."
                    statusColor = AccentOrange
                }

                else -> {
                    status = "Jaringan Terdeteksi"
                    description = "Jenis jaringan belum dikenali."
                    statusColor = AccentOrange
                }
            }

            checked = true

        } catch (e: Exception) {
            status = "Pemeriksaan Gagal"
            description = e.message ?: "Terjadi kesalahan."
            statusColor = AccentRed
            checked = true
        }
    }

    if (showScanner) {

        DeviceScannerScreen(
            onBack = {
                showScanner = false
            }
        )

    } else {

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = DarkBackground
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {

                Column {

                    Text(
                        "WIFI GUARDIAN",
                        color = AccentBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Network Dashboard",
                        color = Color.White,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Lindungi dan optimalkan jaringanmu",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = CardBackground
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {

                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        Text(
                            "STATUS JARINGAN",
                            color = AccentGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            status,
                            color = statusColor,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            description,
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )

                        Button(
                            onClick = {
                                checkNetwork()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {

                            Text(
                                if (checked) {
                                    "Periksa Ulang"
                                } else {
                                    "Periksa Jaringan"
                                }
                            )
                        }
                    }
                }

                Text(
                    "TOOLS & OPTIMIZATION",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                FeatureCard(
                    title = "Pemindai Perangkat",
                    description = "Kenali dan pantau perangkat Wi-Fi",
                    onClick = {
                        showScanner = true
                    }
                )

                FeatureCard(
                    title = "Keamanan Wi-Fi",
                    description = "Periksa jenis keamanan jaringan"
                )

                FeatureCard(
                    title = "Analisis Sinyal",
                    description = "Pantau kekuatan dan frekuensi Wi-Fi"
                )

                FeatureCard(
                    title = "Speed Test & Ping",
                    description = "Ukur kecepatan dan latensi"
                )

                FeatureCard(
                    title = "Rekomendasi DNS",
                    description = "Temukan pilihan DNS yang sesuai"
                )

                FeatureCard(
                    title = "Router Assistant",
                    description = "Panduan pengaturan router"
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    "WiFi Guardian • Version 1.0",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    modifier = Modifier.align(
                        Alignment.CenterHorizontally
                    )
                )
            }
        }
    }
}

@Composable
fun DeviceScannerScreen(onBack: () -> Unit) {

    val context = LocalContext.current

    var scanning by remember {
        mutableStateOf(false)
    }

    var scanned by remember {
        mutableStateOf(false)
    }

    var devices by remember {
        mutableStateOf<List<DeviceInfo>>(emptyList())
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var trustedDevices by remember {
        mutableStateOf(
            DeviceTrustStore.getTrustedDevices(context)
        )
    }

    var selectedDevice by remember {
        mutableStateOf<DeviceInfo?>(null)
    }

    var aliasInput by remember {
        mutableStateOf("")
    }

    fun refreshTrustedDevices() {
        trustedDevices =
            DeviceTrustStore.getTrustedDevices(context)
    }

    fun startScan() {

        if (scanning) return

        scanning = true
        scanned = false
        error = null
        devices = emptyList()

        NetworkScanner.scan(
            context.applicationContext
        ) { result, message ->

            devices = result
            error = message
            scanned = true
            scanning = false
            refreshTrustedDevices()
        }
    }

    val trustedCount = devices.count { device ->
        !device.isRouter &&
            DeviceTrustStore.isTrusted(context, device)
    }

    val newCount = devices.count { device ->
        !device.isRouter &&
            !DeviceTrustStore.isTrusted(context, device)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DarkBackground
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(
                "‹  Kembali",
                color = AccentBlue,
                fontSize = 16.sp,
                modifier = Modifier.clickable {
                    onBack()
                }
            )

            Text(
                "WIFI GUARDIAN",
                color = AccentBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Pemindai Perangkat",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Pantau dan kenali perangkat di jaringan Wi-Fi lokal.",
                color = Color.LightGray,
                fontSize = 13.sp
            )

            // STATUS PEMINDAIAN

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = CardBackground
                ),
                shape = RoundedCornerShape(18.dp)
            ) {

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Text(
                        "STATUS PEMINDAIAN",
                        color = AccentGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )

                    Text(
                        when {
                            scanning -> "Sedang memindai..."
                            error != null -> "Pemindaian gagal"
                            scanned && devices.isNotEmpty() ->
                                "Pemindaian selesai"
                            scanned ->
                                "Tidak ada perangkat merespons"
                            else -> "Siap memindai"
                        },
                        color = when {
                            scanning -> AccentOrange
                            error != null -> AccentRed
                            else -> AccentGreen
                        },
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (scanning) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = AccentBlue
                        )
                    }

                    Text(
                        when {
                            scanning ->
                                "Sedang memeriksa perangkat di jaringan lokal."

                            error != null ->
                                error ?: "Terjadi kesalahan."

                            scanned ->
                                "Ditemukan ${devices.size} perangkat yang merespons."

                            else ->
                                "Pastikan HP terhubung ke Wi-Fi sebelum memulai."
                        },
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )

                    if (scanned && error == null) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {

                            Text(
                                "Tepercaya: $trustedCount",
                                color = AccentGreen,
                                fontSize = 12.sp
                            )

                            Text(
                                "Belum dikenal: $newCount",
                                color = AccentOrange,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Button(
                        onClick = {
                            startScan()
                        },
                        enabled = !scanning,
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Text(
                            when {
                                scanning -> "Memindai..."
                                scanned -> "Pindai Ulang"
                                else -> "Mulai Pemindaian"
                            }
                        )
                    }
                }
            }

            // DAFTAR PERANGKAT

            Text(
                "PERANGKAT TERDETEKSI",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            if (devices.isEmpty() && scanned && error == null) {

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = CardBackground
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {

                    Text(
                        "Tidak ditemukan perangkat yang merespons. " +
                            "Beberapa perangkat mungkin memblokir pemeriksaan jaringan.",
                        color = Color.LightGray,
                        modifier = Modifier.padding(16.dp),
                        fontSize = 13.sp
                    )
                }
            }

            devices.forEachIndexed { index, device ->

                val isRouter = device.isRouter

                val isTrusted =
                    !isRouter &&
                    DeviceTrustStore.isTrusted(context, device)

                val alias =
                    if (isTrusted) {
                        DeviceTrustStore.getAlias(context, device)
                    } else {
                        null
                    }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = CardBackground
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Text(
                                "●",
                                color = when {
                                    isRouter -> AccentBlue
                                    isTrusted -> AccentGreen
                                    else -> AccentOrange
                                },
                                fontSize = 20.sp
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {

                                Text(
                                    when {
                                        isRouter ->
                                            device.deviceName ?: "Router"
                                        isTrusted ->
                                            alias ?: "Perangkat dikenal"
                                        else ->
                                            "Perangkat baru $index"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )

                                Text(
                                    when {
                                        isRouter -> "ROUTER / GATEWAY"
                                        isTrusted -> "PERANGKAT TEPERCAYA"
                                        else -> "BELUM DIKENAL"
                                    },
                                    color = when {
                                        isRouter -> AccentBlue
                                        isTrusted -> AccentGreen
                                        else -> AccentOrange
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(
                            color = Color.DarkGray
                        )

                        Text(
                            "Alamat IP",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )

                        Text(
                            device.ipAddress,
                            color = Color.White,
                            fontSize = 14.sp
                        )

                        Text(
                            "Alamat MAC",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )

                        Text(
                            device.macAddress ?: "Tidak diketahui",
                            color = Color.LightGray,
                            fontSize = 14.sp
                        )

                        Text(
                            when {
                                isRouter ->
                                    "Status: Router jaringan"
                                isTrusted ->
                                    "Status: Perangkat tepercaya"
                                else ->
                                    "Status: Merespons jaringan, identitas belum dikonfirmasi"
                            },
                            color = when {
                                isRouter || isTrusted -> AccentGreen
                                else -> AccentOrange
                            },
                            fontSize = 12.sp
                        )

                        if (!isRouter) {

                            if (isTrusted) {

                                OutlinedButton(
                                    onClick = {

                                        DeviceTrustStore.removeTrustedDevice(
                                            context,
                                            device
                                        )

                                        refreshTrustedDevices()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Hapus dari Perangkat Tepercaya"
                                    )
                                }

                            } else {

                                Button(
                                    onClick = {
                                        selectedDevice = device
                                        aliasInput = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Kenali Perangkat Ini")
                                }
                            }
                        }
                    }
                }
            }

            Text(
                "WiFi Guardian • Smart Device Identification",
                color = Color.Gray,
                fontSize = 11.sp,
                modifier = Modifier.align(
                    Alignment.CenterHorizontally
                )
            )
        }
    }

    // DIALOG IDENTIFIKASI PERANGKAT

    selectedDevice?.let { device ->

        AlertDialog(
            onDismissRequest = {
                selectedDevice = null
            },

            title = {
                Text("Kenali Perangkat")
            },

            text = {

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    Text(
                        "IP: ${device.ipAddress}"
                    )

                    Text(
                        "MAC: ${device.macAddress ?: "Tidak diketahui"}"
                    )

                    Text(
                        "Masukkan nama agar perangkat mudah dikenali."
                    )

                    OutlinedTextField(
                        value = aliasInput,
                        onValueChange = {
                            aliasInput = it
                        },
                        label = {
                            Text("Nama perangkat")
                        },
                        placeholder = {
                            Text("Contoh: HP Realme")
                        },
                        singleLine = true
                    )
                }
            },

            confirmButton = {

                TextButton(
                    enabled = aliasInput.trim().isNotEmpty(),
                    onClick = {

                        DeviceTrustStore.trustDevice(
                            context,
                            device,
                            aliasInput
                        )

                        refreshTrustedDevices()
                        selectedDevice = null
                    }
                ) {
                    Text("Simpan")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        selectedDevice = null
                    }
                ) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun FeatureCard(
    title: String,
    description: String,
    onClick: () -> Unit = {}
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            },
        colors = CardDefaults.cardColors(
            containerColor = CardBackground
        ),
        shape = RoundedCornerShape(14.dp)
    ) {

        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    description,
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
            }

            Text(
                "›",
                color = AccentBlue,
                fontSize = 27.sp
            )
        }
    }
}
