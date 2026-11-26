package com.ercan.pckontrol

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF101318),
                    surface = Color(0xFF1A1F26),
                    primary = Color(0xFF2ECC71)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PcControlScreen()
                }
            }
        }
    }
}

@Composable
fun PcControlScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pc_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var macAddress by remember { mutableStateOf(prefs.getString("mac", "BC:FC:E7:11:C4:61") ?: "BC:FC:E7:11:C4:61") }
    var pcIp by remember { mutableStateOf(prefs.getString("ip", "192.168.1.89") ?: "192.168.1.89") }
    var broadcastIp by remember { mutableStateOf(prefs.getString("broadcast", "192.168.1.255") ?: "192.168.1.255") }
    var secretPin by remember { mutableStateOf(prefs.getString("pin", "1234") ?: "1234") }

    var isOnline by remember { mutableStateOf(false) }
    var isChecking by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showShutdownConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(pcIp) {
        while (true) {
            isOnline = checkPcStatus(pcIp)
            delay(3000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Ev PC Kontrol",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "v1.0 • Yerel Ağ Kontrolü",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Row {
                IconButton(onClick = {
                    scope.launch {
                        isChecking = true
                        isOnline = checkPcStatus(pcIp)
                        isChecking = false
                    }
                }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = Color.LightGray)
                }
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Default.Settings, contentDescription = "Ayarlar", tint = Color.LightGray)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) Color(0xFF2ECC71) else Color(0xFF7F8C8D))
                    )
                    Text(
                        text = if (isChecking) "Kontrol ediliyor..." else if (isOnline) "ÇEVRİMİÇİ" else "KAPALI",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOnline) Color(0xFF2ECC71) else Color(0xFF95A5A6)
                    )
                }
                Divider(color = Color(0xFF28303B))
                Text(text = "Hedef IP: $pcIp", color = Color.LightGray, fontSize = 14.sp)
                Text(text = "MAC Adresi: $macAddress", color = Color.Gray, fontSize = 13.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = {
                    scope.launch {
                        val success = sendWakeOnLan(macAddress, broadcastIp)
                        val msg = if (success) "Uyandırma sinyali gönderildi!" else "Hatalı MAC veya ağ adresi!"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27AE60))
            ) {
                Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "BİLGİSAYARI AÇ",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Button(
                onClick = { showShutdownConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0392B))
            ) {
                Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "BİLGİSAYARI KAPAT",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showShutdownConfirm) {
        AlertDialog(
            onDismissRequest = { showShutdownConfirm = false },
            title = { Text("Bilgisayarı Kapat") },
            text = { Text("Bilgisayar kapatılsın mı?") },
            confirmButton = {
                TextButton(onClick = {
                    showShutdownConfirm = false
                    scope.launch {
                        sendShutdownSignal(pcIp, secretPin)
                        Toast.makeText(context, "Kapatma komutu gönderildi.", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Evet, Kapat", color = Color(0xFFEF5350), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showShutdownConfirm = false }) {
                    Text("İptal", color = Color.LightGray)
                }
            }
        )
    }

    if (showSettings) {
        var tempMac by remember { mutableStateOf(macAddress) }
        var tempIp by remember { mutableStateOf(pcIp) }
        var tempBroadcast by remember { mutableStateOf(broadcastIp) }
        var tempPin by remember { mutableStateOf(secretPin) }

        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Ağ Ayarları") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = tempMac, onValueChange = { tempMac = it }, label = { Text("MAC Adresi") }, singleLine = true)
                    OutlinedTextField(value = tempIp, onValueChange = { tempIp = it }, label = { Text("Bilgisayar IP") }, singleLine = true)
                    OutlinedTextField(value = tempBroadcast, onValueChange = { tempBroadcast = it }, label = { Text("Broadcast IP") }, singleLine = true)
                    OutlinedTextField(value = tempPin, onValueChange = { tempPin = it }, label = { Text("Kapatma Şifresi (PIN)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    macAddress = tempMac.trim()
                    pcIp = tempIp.trim()
                    broadcastIp = tempBroadcast.trim()
                    secretPin = tempPin.trim()
                    prefs.edit()
                        .putString("mac", macAddress)
                        .putString("ip", pcIp)
                        .putString("broadcast", broadcastIp)
                        .putString("pin", secretPin)
                        .apply()
                    showSettings = false
                }) {
                    Text("Kaydet", color = Color(0xFF2ECC71), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettings = false }) {
                    Text("İptal", color = Color.LightGray)
                }
            }
        )
    }
}

suspend fun sendWakeOnLan(macStr: String, broadcastIp: String, port: Int = 9): Boolean =
    withContext(Dispatchers.IO) {
        try {
            val cleanMac = macStr.replace(":", "").replace("-", "")
            if (cleanMac.length != 12) return@withContext false

            val macBytes = ByteArray(6) { i ->
                cleanMac.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }

            val packetBytes = ByteArray(102)
            for (i in 0 until 6) packetBytes[i] = 0xFF.toByte()
            for (i in 6 until 102 step 6) {
                System.arraycopy(macBytes, 0, packetBytes, i, 6)
            }

            DatagramSocket().use { socket ->
                socket.broadcast = true
                val address = InetAddress.getByName(broadcastIp)
                val packet = DatagramPacket(packetBytes, packetBytes.size, address, port)
                socket.send(packet)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

suspend fun checkPcStatus(ip: String, port: Int = 9999): Boolean =
    withContext(Dispatchers.IO) {
        try {
            DatagramSocket().use { socket ->
                socket.soTimeout = 600
                val address = InetAddress.getByName(ip)
                val req = "PING".toByteArray()
                socket.send(DatagramPacket(req, req.size, address, port))

                val buf = ByteArray(16)
                val resp = DatagramPacket(buf, buf.size)
                socket.receive(resp)
                val reply = String(resp.data, 0, resp.length)
                if (reply == "PONG") return@withContext true
            }
        } catch (_: Exception) {
        }
        try {
            InetAddress.getByName(ip).isReachable(500)
        } catch (_: Exception) {
            false
        }
    }

suspend fun sendShutdownSignal(ip: String, pin: String, port: Int = 9999) =
    withContext(Dispatchers.IO) {
        try {
            DatagramSocket().use { socket ->
                val msg = "SHUTDOWN:$pin".toByteArray()
                val address = InetAddress.getByName(ip)
                socket.send(DatagramPacket(msg, msg.size, address, port))
            }
        } catch (_: Exception) {
        }
    }
