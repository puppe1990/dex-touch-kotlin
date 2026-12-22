package com.gestaobem.dextouch

import android.media.MediaCodec
import android.media.MediaFormat
import android.view.Surface
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class DexSession(
  private val port: Int,
  private val surface: Surface,
  private val onSize: (VideoSize) -> Unit,
  private val onFrame: () -> Unit,
  private val onFinished: (String?) -> Unit,
) {
  private val closed = AtomicBoolean(false)
  private val sender = Executors.newSingleThreadExecutor()

  @Volatile private var video: Socket? = null

  @Volatile private var control: Socket? = null
  private val worker = Thread(::run, "dex-video")

  fun start() = worker.start()

  fun send(packet: ByteArray) {
    if (closed.get() || control == null) return
    runCatching {
      sender.execute {
        val socket = control ?: return@execute
        try {
          socket.getOutputStream().write(packet)
        } catch (_: Exception) {
          stop()
        }
      }
    }
  }

  fun stop() {
    if (!closed.compareAndSet(false, true)) return
    runCatching { control?.close() }
    runCatching { video?.close() }
    sender.shutdownNow()
    worker.interrupt()
  }

  private fun connectVideo(): Socket {
    val end = System.currentTimeMillis() + 15_000
    while (!closed.get() && System.currentTimeMillis() < end) {
      val socket = Socket()
      try {
        socket.connect(InetSocketAddress("127.0.0.1", port), 500)
        socket.soTimeout = 2000
        if (socket.getInputStream().read() == 0) {
          socket.soTimeout = 0
          return socket
        }
      } catch (_: Exception) {
      }
      runCatching { socket.close() }
      Thread.sleep(180)
    }
    throw IllegalStateException("Inicie o Samsung DeX e toque em Reconectar.")
  }

  private fun run() {
    var decoder: MediaCodec? = null
    var error: String? = null
    try {
      val videoSocket = connectVideo()
      video = videoSocket
      if (closed.get()) {
        videoSocket.close()
        return
      }
      val controlSocket = openLoopbackSocket(port, 2000)
      controlSocket.tcpNoDelay = true
      control = controlSocket
      if (closed.get()) {
        controlSocket.close()
        return
      }
      val input = DataInputStream(BufferedInputStream(videoSocket.getInputStream()))
      val size = readVideoSize(input)
      onSize(size)
      val format =
        MediaFormat.createVideoFormat("video/avc", size.width, size.height).apply {
          setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 4 * 1024 * 1024)
        }
      decoder = MediaCodec.createDecoderByType("video/avc")
      decoder.configure(format, surface, null, 0)
      decoder.start()
      val info = MediaCodec.BufferInfo()
      var rendered = false
      while (!closed.get()) {
        val packet = readVideoPacket(input)
        var index = decoder.dequeueInputBuffer(10_000)
        while (index < 0 && !closed.get()) {
          if (drain(decoder, info)) {
            if (!rendered) onFrame()
            rendered = true
          }
          index = decoder.dequeueInputBuffer(10_000)
        }
        if (closed.get()) break
        val buffer =
          decoder.getInputBuffer(index) ?: throw IllegalStateException("Buffer de vídeo indisponível")
        require(buffer.remaining() >= packet.data.size) { "Quadro de vídeo grande demais" }
        buffer.put(packet.data)
        val flags = if (packet.config) MediaCodec.BUFFER_FLAG_CODEC_CONFIG else 0
        decoder.queueInputBuffer(index, 0, packet.data.size, packet.pts, flags)
        if (drain(decoder, info)) {
          if (!rendered) onFrame()
          rendered = true
        }
      }
    } catch (failure: Exception) {
      if (!closed.get()) {
        android.util.Log.e("DexTouch", "Sessão encerrada", failure)
        error =
          when {
            failure is IOException || failure.message == null -> "Conexão interrompida · Reconectar"
            else -> failure.message
          }
      }
    } finally {
      stop()
      runCatching { decoder?.stop() }
      runCatching { decoder?.release() }
      onFinished(error)
    }
  }

  private fun drain(
    codec: MediaCodec,
    info: MediaCodec.BufferInfo,
  ): Boolean {
    var rendered = false
    var timeout = 10_000L
    while (true) {
      val output = codec.dequeueOutputBuffer(info, timeout)
      if (output >= 0) {
        codec.releaseOutputBuffer(output, true)
        rendered = true
      } else if (output != MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
        return rendered
      }
      timeout = 0
    }
  }
}
