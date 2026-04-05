package com.example.racesimremote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder

class UdpSender(private val host: String, private val port: Int) {

    private val scope  = CoroutineScope(Dispatchers.IO)
    private var socket = DatagramSocket()

    fun send(steering: Float, throttle: Int, brake: Int, buttons: Int) {
        scope.launch {
            try {
                if (host.contains("x")) return@launch
                
                val address = InetAddress.getByName(host)

                // 16 bytes: steering, throttle, brake, buttons
                val buf = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
                
                // Steering: -100 to 100 -> -32767 to 32767 (inverted)
                val invertedSteering = -steering
                buf.putInt((invertedSteering / 100f * 32767f).toInt())
                
                // Throttle: Inverted and spans full range (-32767 to 32767)
                // 0 input -> 32767
                // 32767 input -> -32767
                val processedThrottle = 32767 - (throttle * 2)
                buf.putInt(processedThrottle)
                
                // Brake: Inverted and spans full range (-32767 to 32767)
                // 0 input -> 32767
                // 32767 input -> -32767
                val processedBrake = 32767 - (brake * 2)
                buf.putInt(processedBrake)
                
                buf.putInt(buttons)

                val bytes  = buf.array()
                val packet = DatagramPacket(bytes, bytes.size, address, port)
                socket.send(packet)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun close() {
        socket.close()
    }
}
