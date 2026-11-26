package com.ercan.pckontrol

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import android.widget.Toast
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

class PcControlWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return

        if (action == ACTION_WAKE || action == ACTION_SHUTDOWN) {
            val prefs = context.getSharedPreferences("pc_prefs", Context.MODE_PRIVATE)
            val mac = prefs.getString("mac", "BC:FC:E7:11:C4:61") ?: "BC:FC:E7:11:C4:61"
            val ip = prefs.getString("ip", "192.168.1.89") ?: "192.168.1.89"
            val broadcast = prefs.getString("broadcast", "192.168.1.255") ?: "192.168.1.255"
            val pin = prefs.getString("pin", "1234") ?: "1234"

            val pendingResult = goAsync()
            Thread {
                try {
                    val message = if (action == ACTION_WAKE) {
                        val ok = sendWolSync(mac, broadcast)
                        if (ok) "PC uyandırma sinyali gönderildi" else "MAC veya ağ hatası"
                    } else {
                        val ok = sendShutdownSync(ip, pin)
                        if (ok) "PC kapatma komutu gönderildi" else "Kapatma komutu gönderilemedi"
                    }
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    pendingResult.finish()
                }
            }.start()
        }
    }

    companion object {
        private const val ACTION_WAKE = "com.ercan.pckontrol.ACTION_WAKE"
        private const val ACTION_SHUTDOWN = "com.ercan.pckontrol.ACTION_SHUTDOWN"

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.pc_widget)

            val wakeIntent = Intent(context, PcControlWidget::class.java).apply {
                action = ACTION_WAKE
            }
            val wakePendingIntent = PendingIntent.getBroadcast(
                context,
                101,
                wakeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val shutdownIntent = Intent(context, PcControlWidget::class.java).apply {
                action = ACTION_SHUTDOWN
            }
            val shutdownPendingIntent = PendingIntent.getBroadcast(
                context,
                102,
                shutdownIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.btn_widget_on, wakePendingIntent)
            views.setOnClickPendingIntent(R.id.btn_widget_off, shutdownPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun sendWolSync(macStr: String, broadcastIp: String, port: Int = 9): Boolean {
            return try {
                val cleanMac = macStr.replace(":", "").replace("-", "")
                if (cleanMac.length != 12) return false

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
                    socket.send(DatagramPacket(packetBytes, packetBytes.size, address, port))
                }
                true
            } catch (_: Exception) {
                false
            }
        }

        private fun sendShutdownSync(ip: String, pin: String, port: Int = 9999): Boolean {
            return try {
                DatagramSocket().use { socket ->
                    val msg = "SHUTDOWN:$pin".toByteArray()
                    val address = InetAddress.getByName(ip)
                    socket.send(DatagramPacket(msg, msg.size, address, port))
                }
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
