package com.gestaobem.dextouch

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.ServerSocket

class ProtocolTest {
  @Test fun mapsLetterboxedPreviewToEncodedVideo() {
    assertEquals(Point(480, 272), mapTouch(1000f, 500f, 2000, 1000, 960, 544))
    assertNull(mapTouch(0f, 500f, 2000, 1000, 960, 544))
  }

  @Test fun touchPacketUsesVideoDimensionsAndPressure() {
    val input = DataInputStream(ByteArrayInputStream(Control.touch(0, 210, 336, 960, 544)))
    assertEquals(2, input.readUnsignedByte())
    assertEquals(0, input.readUnsignedByte())
    assertEquals(0L, input.readLong())
    assertEquals(210, input.readInt())
    assertEquals(336, input.readInt())
    assertEquals(960, input.readUnsignedShort())
    assertEquals(544, input.readUnsignedShort())
    assertEquals(65535, input.readUnsignedShort())
    assertEquals(0, input.readInt())
    assertEquals(0, input.readInt())
    assertEquals(0, input.available())
  }

  @Test fun releasePressureIsZero() {
    val input = DataInputStream(ByteArrayInputStream(Control.touch(1, 210, 336, 960, 544)))
    input.skipBytes(22)
    assertEquals(0, input.readUnsignedShort())
  }

  @Test fun keyboardTextUsesUtf8ByteLength() {
    val input = DataInputStream(ByteArrayInputStream(Control.text("Olá")))
    assertEquals(1, input.readUnsignedByte())
    assertEquals(4, input.readInt())
    val text = ByteArray(4).also(input::readFully)
    assertEquals("Olá", text.toString(Charsets.UTF_8))
  }

  @Test fun keyboardKeyIncludesActionAndMetaState() {
    val input = DataInputStream(ByteArrayInputStream(Control.key(0, 66, 2, 4096)))
    assertEquals(0, input.readUnsignedByte())
    assertEquals(0, input.readUnsignedByte())
    assertEquals(66, input.readInt())
    assertEquals(2, input.readInt())
    assertEquals(4096, input.readInt())
  }

  @Test fun readsActualEncoderDimensionsAndConfigPacket() {
    val bytes = ByteArrayOutputStream()
    DataOutputStream(bytes).apply {
      writeInt(0x68323634)
      writeInt(960)
      writeInt(544)
      writeLong(Long.MIN_VALUE)
      writeInt(3)
      write(byteArrayOf(1, 2, 3))
    }
    val input = DataInputStream(ByteArrayInputStream(bytes.toByteArray()))
    assertEquals(VideoSize(960, 544), readVideoSize(input))
    val packet = readVideoPacket(input)
    assertTrue(packet.config)
    assertArrayEquals(byteArrayOf(1, 2, 3), packet.data)
  }

  @Test fun readsKeyFramePresentationTimestamp() {
    val bytes = ByteArrayOutputStream()
    DataOutputStream(bytes).apply {
      writeLong((1L shl 62) or 123456)
      writeInt(1)
      writeByte(5)
    }
    val packet = readVideoPacket(DataInputStream(ByteArrayInputStream(bytes.toByteArray())))
    assertTrue(packet.keyFrame)
    assertFalse(packet.config)
    assertEquals(123456L, packet.pts)
  }

  @Test fun opensControlSocketOnTheRequestedPort() {
    ServerSocket(0).use { server ->
      val result = runCatching { openLoopbackSocket(server.localPort, 1000) }
      assertTrue(
        "Control socket must connect to the chosen forwarded port: ${result.exceptionOrNull()}",
        result.isSuccess,
      )
      result.getOrThrow().use { client ->
        assertEquals(server.localPort, client.port)
        server.accept().close()
      }
    }
  }
}
