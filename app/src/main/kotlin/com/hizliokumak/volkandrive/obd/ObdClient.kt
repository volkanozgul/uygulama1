package com.hizliokumak.volkandrive.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.SystemClock
import com.hizliokumak.volkandrive.core.obd.ObdParser
import com.hizliokumak.volkandrive.core.obd.ObdPid
import com.hizliokumak.volkandrive.core.obd.ObdReading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

sealed interface ObdUpdate {
    /** Araç bağlantıyı kabul etti; [supported] aracın gerçekten bildirdiği parametreler (uydurma yok). */
    data class Connected(val supported: Set<ObdPid>) : ObdUpdate
    data class Values(val readings: Map<ObdPid, ObdReading>) : ObdUpdate
}

/**
 * ELM327 (Bluetooth Klasik / SPP) istemcisi. Yalnızca EŞLEŞTİRİLMİŞ cihazlara bağlanır.
 * BLE tabanlı adaptörler desteklenmez. Akış toplanırken bağlıdır; toplama bitince soket kapanır.
 * Yalnızca okuma yapar (mod 01); araca hiçbir komut yazmaz/silmez.
 */
class ObdClient(context: Context) {
    private val appContext = context.applicationContext
    private val adapter: BluetoothAdapter? =
        (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter

    val hasBluetooth: Boolean get() = adapter != null
    val isBluetoothOn: Boolean get() = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<BluetoothDevice> =
        try {
            adapter?.bondedDevices?.toList().orEmpty()
        } catch (e: SecurityException) {
            emptyList()
        }

    @SuppressLint("MissingPermission")
    fun session(device: BluetoothDevice): Flow<ObdUpdate> = flow {
        val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
        try {
            adapter?.cancelDiscovery()
            socket.connect()
            val input = socket.inputStream
            val output = socket.outputStream

            exchange(input, output, "ATZ", 3_000L)
            for (cmd in listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0")) exchange(input, output, cmd, 1_500L)

            val supportedHex = ObdParser.supportedPids(exchange(input, output, "0100", 10_000L))
            val supported = ObdPid.entries.filter { it.hex in supportedHex }.toSet()
            emit(ObdUpdate.Connected(supported))

            while (true) {
                val readings = LinkedHashMap<ObdPid, ObdReading>()
                for (pid in supported) {
                    readings[pid] = ObdParser.parse(pid, exchange(input, output, pid.request, 2_000L))
                }
                emit(ObdUpdate.Values(readings))
                delay(300L)
            }
        } finally {
            runCatching { socket.close() }
        }
    }.flowOn(Dispatchers.IO)

    /** Komutu yollar, ">" istemi gelene veya süre dolana kadar yanıtı toplar. İptal edilebilir. */
    private suspend fun exchange(input: InputStream, output: OutputStream, cmd: String, timeoutMs: Long): String {
        while (input.available() > 0) input.read()
        output.write((cmd + "\r").toByteArray(Charsets.US_ASCII))
        output.flush()
        val sb = StringBuilder()
        val start = SystemClock.elapsedRealtime()
        while (SystemClock.elapsedRealtime() - start < timeoutMs) {
            val n = input.available()
            if (n > 0) {
                val buf = ByteArray(n)
                val r = input.read(buf)
                if (r > 0) sb.append(String(buf, 0, r, Charsets.US_ASCII))
                if (sb.indexOf(">") >= 0) break
            } else {
                delay(25L)
            }
        }
        return sb.toString()
    }

    private companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
