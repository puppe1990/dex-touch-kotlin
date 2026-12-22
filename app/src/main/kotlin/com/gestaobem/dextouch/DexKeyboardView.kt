package com.gestaobem.dextouch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

class DexKeyboardView(
  context: Context,
  private val send: (ByteArray) -> Unit,
  private val onClose: () -> Unit,
) : View(context) {
  private var state = KeyboardState()
  private var rows = Keyboard.rows(state)
  private var bounds: List<List<RectF>> = emptyList()
  private var pressed: KeyboardKey? = null
  private val density = resources.displayMetrics.density
  private val gap = 3f * density
  private val radius = 10f * density
  private val minText = 10f * density
  private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF232A35.toInt() }
  private val pressedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3D6EA8.toInt() }
  private val labelPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textAlign = Paint.Align.CENTER
    }

  init {
    setBackgroundColor(0xFF0D1015.toInt())
  }

  override fun onSizeChanged(
    width: Int,
    height: Int,
    oldWidth: Int,
    oldHeight: Int,
  ) {
    super.onSizeChanged(width, height, oldWidth, oldHeight)
    measureKeys(width, height)
  }

  private fun measureKeys(
    width: Int,
    height: Int,
  ) {
    if (width <= 0 || height <= 0) {
      bounds = emptyList()
      return
    }
    val rowHeight = height.toFloat() / rows.size
    bounds =
      rows.mapIndexed { index, row ->
        val total = row.sumOf { it.weight.toDouble() }.toFloat()
        var left = 0f
        row.map { key ->
          val keyWidth = width * key.weight / total
          val rect =
            RectF(
              left + gap,
              index * rowHeight + gap,
              left + keyWidth - gap,
              (index + 1) * rowHeight - gap,
            )
          left += keyWidth
          rect
        }
      }
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    if (bounds.size != rows.size) return
    val rowHeight = height.toFloat() / rows.size
    for (r in rows.indices) {
      for (c in rows[r].indices) {
        val key = rows[r][c]
        val rect = bounds[r][c]
        canvas.drawRoundRect(rect, radius, radius, if (key === pressed) pressedPaint else keyPaint)
        drawLabel(canvas, key.label, rect, rowHeight)
      }
    }
  }

  private fun drawLabel(
    canvas: Canvas,
    text: String,
    rect: RectF,
    rowHeight: Float,
  ) {
    var size = rowHeight * 0.42f
    labelPaint.textSize = size
    while (size > minText && labelPaint.measureText(text) > rect.width() * 0.84f) {
      size -= density
      labelPaint.textSize = size
    }
    val baseline = rect.centerY() - (labelPaint.descent() + labelPaint.ascent()) / 2f
    canvas.drawText(text, rect.centerX(), baseline, labelPaint)
  }

  override fun onTouchEvent(event: MotionEvent): Boolean {
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        pressed = keyAt(event.x, event.y)
        invalidate()
      }
      MotionEvent.ACTION_UP -> {
        val active = pressed
        pressed = null
        invalidate()
        if (active != null && keyAt(event.x, event.y) === active) activate(active)
      }
      MotionEvent.ACTION_CANCEL -> {
        pressed = null
        invalidate()
      }
    }
    return true
  }

  private fun keyAt(
    x: Float,
    y: Float,
  ): KeyboardKey? {
    if (bounds.size != rows.size) return null
    for (r in rows.indices) {
      for (c in rows[r].indices) {
        if (bounds[r][c].contains(x, y)) return rows[r][c]
      }
    }
    return null
  }

  private fun activate(key: KeyboardKey) {
    if (key.action == KeyboardAction.CLOSE) {
      onClose()
      return
    }
    Keyboard.packets(key).forEach(send)
    val next = Keyboard.next(state, key)
    if (next != state) {
      state = next
      rows = Keyboard.rows(state)
      measureKeys(width, height)
      invalidate()
    }
  }
}
