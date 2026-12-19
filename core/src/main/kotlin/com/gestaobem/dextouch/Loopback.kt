package com.gestaobem.dextouch

import java.net.InetSocketAddress
import java.net.Socket

fun openLoopbackSocket(
  port: Int,
  timeout: Int,
): Socket {
  val socket = Socket()
  try {
    socket.connect(InetSocketAddress("127.0.0.1", port), timeout)
    return socket
  } catch (error: Exception) {
    runCatching { socket.close() }
    throw error
  }
}
