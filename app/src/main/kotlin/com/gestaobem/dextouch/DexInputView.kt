package com.gestaobem.dextouch

import android.content.Context
import android.text.InputType
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

class DexInputView(
  context: Context,
  private val videoSize: () -> VideoSize?,
  private val send: (ByteArray) -> Unit,
) : View(context) {
  private var last: Point? = null
  private var lastMoveTime = 0L

  init {
    isFocusable = true
    isFocusableInTouchMode = true
    contentDescription = "Área de trabalho do DeX"
  }

  override fun onTouchEvent(event: MotionEvent): Boolean {
    val size = videoSize() ?: return false
    val point = mapTouch(event.x, event.y, width, height, size.width, size.height)
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        if (point == null) return false
        requestFocus()
        last = point
        sendTouch(0, point, size)
      }
      MotionEvent.ACTION_MOVE -> {
        if (last == null || point == null) return true
        if (event.eventTime - lastMoveTime >= 16) {
          lastMoveTime = event.eventTime
          last = point
          sendTouch(2, point, size)
        }
      }
      MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
        val previous = last ?: return true
        sendTouch(1, point ?: previous, size)
        last = null
        performClick()
      }
    }
    return true
  }

  private fun sendTouch(
    action: Int,
    point: Point,
    size: VideoSize,
  ) = send(Control.touch(action, point.x, point.y, size.width, size.height))

  override fun performClick(): Boolean = super.performClick()

  override fun onCheckIsTextEditor() = true

  private fun sendKey(code: Int) {
    send(Control.key(KeyEvent.ACTION_DOWN, code))
    send(Control.key(KeyEvent.ACTION_UP, code))
  }

  private fun sendText(text: CharSequence) {
    if (videoSize() == null) return
    val lines = text.toString().split('\n')
    lines.forEachIndexed { index, line ->
      if (index > 0) sendKey(KeyEvent.KEYCODE_ENTER)
      if (line.isNotEmpty()) send(Control.text(line))
    }
  }

  override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection {
    outAttrs.inputType =
      InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or InputType.TYPE_TEXT_FLAG_MULTI_LINE
    outAttrs.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_ACTION_NONE
    outAttrs.initialSelStart = 0
    outAttrs.initialSelEnd = 0
    return object : BaseInputConnection(this, false) {
      private var composing = ""

      override fun commitText(
        text: CharSequence?,
        newCursorPosition: Int,
      ): Boolean {
        composing = ""
        if (text != null) sendText(text)
        return true
      }

      override fun setComposingText(
        text: CharSequence?,
        newCursorPosition: Int,
      ): Boolean {
        composing = text?.toString().orEmpty()
        return true
      }

      override fun finishComposingText(): Boolean {
        if (composing.isNotEmpty()) sendText(composing)
        composing = ""
        return true
      }

      override fun deleteSurroundingText(
        beforeLength: Int,
        afterLength: Int,
      ): Boolean {
        if (composing.isNotEmpty()) {
          composing = composing.dropLast(beforeLength.coerceAtMost(composing.length))
        } else {
          repeat(beforeLength.coerceIn(0, 100)) { sendKey(KeyEvent.KEYCODE_DEL) }
          repeat(afterLength.coerceIn(0, 100)) { sendKey(KeyEvent.KEYCODE_FORWARD_DEL) }
        }
        return true
      }

      override fun sendKeyEvent(event: KeyEvent): Boolean {
        send(Control.key(event.action, event.keyCode, event.repeatCount, event.metaState))
        return true
      }

      override fun performEditorAction(actionCode: Int): Boolean {
        sendKey(KeyEvent.KEYCODE_ENTER)
        return true
      }
    }
  }

  override fun onKeyDown(
    keyCode: Int,
    event: KeyEvent,
  ): Boolean {
    if (keyCode == KeyEvent.KEYCODE_BACK ||
      keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
      keyCode == KeyEvent.KEYCODE_VOLUME_UP
    ) {
      return super.onKeyDown(keyCode, event)
    }
    if (videoSize() == null) return super.onKeyDown(keyCode, event)
    send(Control.key(event.action, keyCode, event.repeatCount, event.metaState))
    return true
  }

  override fun onKeyUp(
    keyCode: Int,
    event: KeyEvent,
  ): Boolean {
    if (keyCode == KeyEvent.KEYCODE_BACK ||
      keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
      keyCode == KeyEvent.KEYCODE_VOLUME_UP
    ) {
      return super.onKeyUp(keyCode, event)
    }
    if (videoSize() == null) return super.onKeyUp(keyCode, event)
    send(Control.key(event.action, keyCode, event.repeatCount, event.metaState))
    return true
  }
}
