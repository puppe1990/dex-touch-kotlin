package com.gestaobem.dextouch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.DataInputStream

class KeyboardTest {
  private fun keys(state: KeyboardState) = Keyboard.rows(state).flatten()

  @Test fun lettersPageTypesEveryLetter() {
    val typed = keys(KeyboardState()).mapNotNull { it.text.singleOrNull() }.filter { it.isLetter() }
    assertEquals(26, typed.size)
    assertEquals(26, typed.map { it.lowercaseChar() }.distinct().size)
  }

  @Test fun shiftUppercasesOnlyLetters() {
    val lower = keys(KeyboardState())
    val upper = keys(KeyboardState(shift = true))
    assertEquals(lower.size, upper.size)
    lower.zip(upper).forEach { (plain, shifted) ->
      if (plain.text.singleOrNull()?.isLetter() == true) {
        assertEquals(plain.text.uppercase(), shifted.text)
      } else {
        assertEquals(plain.text, shifted.text)
      }
    }
  }

  @Test fun everyKeySendsPacketsOrChangesState() {
    val states =
      listOf(
        KeyboardState(),
        KeyboardState(shift = true),
        KeyboardState(page = KeyboardPage.SYMBOLS),
      )
    states.forEach { state ->
      keys(state).filter { it.action != KeyboardAction.CLOSE }.forEach { key ->
        assertTrue(
          "tecla sem ação: ${key.label}",
          Keyboard.packets(key).isNotEmpty() || Keyboard.next(state, key) != state,
        )
      }
    }
  }

  @Test fun closeKeySendsNothing() {
    val close = keys(KeyboardState()).first { it.action == KeyboardAction.CLOSE }
    assertTrue(Keyboard.packets(close).isEmpty())
  }

  @Test fun specialKeysSendDownAndUp() {
    val backspace = keys(KeyboardState()).first { it.code == Keyboard.CODE_DEL }
    val packets = Keyboard.packets(backspace)
    assertEquals(2, packets.size)
    val down = DataInputStream(ByteArrayInputStream(packets[0]))
    assertEquals(0, down.readUnsignedByte())
    assertEquals(0, down.readUnsignedByte())
    assertEquals(Keyboard.CODE_DEL, down.readInt())
    val up = DataInputStream(ByteArrayInputStream(packets[1]))
    assertEquals(0, up.readUnsignedByte())
    assertEquals(1, up.readUnsignedByte())
    assertEquals(Keyboard.CODE_DEL, up.readInt())
  }

  @Test fun symbolsPageReturnsToLetters() {
    val state = KeyboardState(page = KeyboardPage.SYMBOLS)
    val toggle = keys(state).first { it.action == KeyboardAction.PAGE }
    assertEquals(KeyboardPage.LETTERS, Keyboard.next(state, toggle).page)
  }

  @Test fun spaceTypesASingleSpace() {
    val space = keys(KeyboardState()).first { it.text == " " }
    val packets = Keyboard.packets(space)
    assertEquals(1, packets.size)
    val input = DataInputStream(ByteArrayInputStream(packets[0]))
    assertEquals(1, input.readUnsignedByte())
    assertEquals(1, input.readInt())
    assertEquals(" ", ByteArray(1).also(input::readFully).toString(Charsets.UTF_8))
  }
}
