package com.gestaobem.dextouch

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import kotlin.math.roundToInt

data class Point(
  val x: Int,
  val y: Int,
)

data class VideoSize(
  val width: Int,
  val height: Int,
)

data class VideoPacket(
  val pts: Long,
  val config: Boolean,
  val keyFrame: Boolean,
  val data: ByteArray,
)

fun mapTouch(
  x: Float,
  y: Float,
  viewWidth: Int,
  viewHeight: Int,
  videoWidth: Int,
  videoHeight: Int,
): Point? {
  if (minOf(viewWidth, viewHeight, videoWidth, videoHeight) <= 0) return null
  val scale = minOf(viewWidth.toFloat() / videoWidth, viewHeight.toFloat() / videoHeight)
  val offsetX = (viewWidth - videoWidth * scale) / 2f
  val offsetY = (viewHeight - videoHeight * scale) / 2f
  if (x < offsetX || y < offsetY || x >= viewWidth - offsetX || y >= viewHeight - offsetY) return null
  return Point(
    ((x - offsetX) / scale).roundToInt().coerceIn(0, videoWidth - 1),
    ((y - offsetY) / scale).roundToInt().coerceIn(0, videoHeight - 1),
  )
}

object Control {
  fun touch(
    action: Int,
    x: Int,
    y: Int,
    width: Int,
    height: Int,
  ): ByteArray =
    packet {
      writeByte(2)
      writeByte(action)
      writeLong(0)
      writeInt(x)
      writeInt(y)
      writeShort(width)
      writeShort(height)
      writeShort(if (action == 1 || action == 3) 0 else 65535)
      writeInt(0)
      writeInt(0)
    }

  fun text(value: String): ByteArray =
    packet {
      val data = value.toByteArray(Charsets.UTF_8)
      writeByte(1)
      writeInt(data.size)
      write(data)
    }

  fun key(
    action: Int,
    code: Int,
    repeat: Int = 0,
    meta: Int = 0,
  ): ByteArray =
    packet {
      writeByte(0)
      writeByte(action)
      writeInt(code)
      writeInt(repeat)
      writeInt(meta)
    }

  private fun packet(write: DataOutputStream.() -> Unit): ByteArray {
    val bytes = ByteArrayOutputStream()
    DataOutputStream(bytes).use(write)
    return bytes.toByteArray()
  }
}

fun readVideoSize(input: DataInputStream): VideoSize {
  require(input.readInt() == 0x68323634) { "O receptor não disponibilizou vídeo H.264" }
  val size = VideoSize(input.readInt(), input.readInt())
  require(size.width in 1..4096 && size.height in 1..4096) { "Tamanho de vídeo inválido" }
  return size
}

fun readVideoPacket(input: DataInputStream): VideoPacket {
  val flags = input.readLong()
  val length = input.readInt()
  require(length in 1..4 * 1024 * 1024) { "Pacote de vídeo inválido" }
  return VideoPacket(
    flags and ((1L shl 62) - 1),
    flags and Long.MIN_VALUE != 0L,
    flags and (1L shl 62) != 0L,
    ByteArray(length).also(input::readFully),
  )
}
