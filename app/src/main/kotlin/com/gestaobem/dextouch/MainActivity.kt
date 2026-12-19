package com.gestaobem.dextouch

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.net.ServerSocket
import kotlin.random.Random

private const val RUN_PERMISSION = "com.termux.permission.RUN_COMMAND"
private const val ROOT = "/data/data/com.termux/files/home/Projetos/produtos/dex-touch-kotlin"
private const val BIN = "/data/data/com.termux/files/usr/bin"

class MainActivity : Activity() {
  private lateinit var status: TextView
  private lateinit var frame: FrameLayout
  private lateinit var video: SurfaceView
  private lateinit var touch: DexInputView
  private var session: DexSession? = null
  private var size: VideoSize? = null
  private var foreground = false
  private var waitingPermission = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    window.navigationBarColor = 0xFF161B23.toInt()
    window.statusBarColor = Color.BLACK
    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    val root =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(Color.BLACK)
      }
    val toolbar =
      LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(0xFF161B23.toInt())
        setPadding(dp(10), 0, dp(6), 0)
      }
    status =
      TextView(this).apply {
        text = "DeX Touch · Conectando…"
        setTextColor(Color.WHITE)
        textSize = 14f
        gravity = Gravity.CENTER_VERTICAL
        setSingleLine(true)
        ellipsize = android.text.TextUtils.TruncateAt.END
      }
    toolbar.addView(status, LinearLayout.LayoutParams(0, dp(44), 1f).apply { gravity = Gravity.CENTER_VERTICAL })

    fun button(
      label: String,
      click: () -> Unit,
    ) {
      toolbar.addView(
        Button(this).apply {
          text = label
          isAllCaps = false
          textSize = 12f
          minWidth = 0
          minimumWidth = 0
          setPadding(dp(9), 0, dp(9), 0)
          setTextColor(0xFFB7D7FF.toInt())
          setOnClickListener { click() }
        },
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)),
      )
    }
    button("Teclado") { showKeyboard() }
    button("Voltar") { sendKey(KeyEvent.KEYCODE_BACK) }
    button("Início") { sendKey(KeyEvent.KEYCODE_HOME) }
    button("DeX") { openDex() }
    button("Reconectar") {
      disconnect()
      connect()
    }
    root.addView(toolbar)
    frame = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
    video = SurfaceView(this)
    frame.addView(
      video,
      FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
        Gravity.CENTER,
      ),
    )
    touch = DexInputView(this, { size }, { packet -> session?.send(packet) })
    frame.addView(
      touch,
      FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
    )
    root.addView(frame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    setContentView(root)
    frame.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> fit() }
    video.holder.addCallback(
      object : SurfaceHolder.Callback {
        override fun surfaceCreated(holder: SurfaceHolder) {
          connect()
        }

        override fun surfaceDestroyed(holder: SurfaceHolder) {
          disconnect()
        }

        override fun surfaceChanged(
          holder: SurfaceHolder,
          format: Int,
          width: Int,
          height: Int,
        ) = Unit
      },
    )
  }

  override fun onStart() {
    super.onStart()
    foreground = true
    connect()
  }

  override fun onStop() {
    foreground = false
    disconnect()
    super.onStop()
  }

  private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

  private fun runTermux(arguments: Array<String>): Boolean {
    val intent =
      Intent("com.termux.RUN_COMMAND").apply {
        setClassName("com.termux", "com.termux.app.RunCommandService")
        putExtra("com.termux.RUN_COMMAND_PATH", "$BIN/bash")
        putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arguments)
        putExtra("com.termux.RUN_COMMAND_WORKDIR", ROOT)
        putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
      }
    return runCatching { startService(intent) != null }.getOrDefault(false)
  }

  private fun connect() {
    if (!foreground || session != null || !video.holder.surface.isValid) return
    if (checkSelfPermission(RUN_PERMISSION) != PackageManager.PERMISSION_GRANTED) {
      status.text = "Autorize o Termux para conectar"
      if (!waitingPermission) {
        waitingPermission = true
        requestPermissions(arrayOf(RUN_PERMISSION), 1)
      }
      return
    }
    status.text = "DeX Touch · Conectando…"
    val port = ServerSocket(0).use { it.localPort }
    val id = "%08x".format(Random.nextInt(1, Int.MAX_VALUE))
    if (!runTermux(arrayOf("$ROOT/scripts/start-session.sh", port.toString(), id))) {
      status.text = "Não foi possível iniciar o Termux"
      return
    }
    lateinit var connection: DexSession
    connection =
      DexSession(port, video.holder.surface, { dimensions ->
        runOnUiThread {
          if (session === connection) {
            size = dimensions
            fit()
          }
        }
      }, {
        runOnUiThread {
          if (session === connection) status.text = "DeX Touch · Conectado"
        }
      }, { message ->
        runOnUiThread {
          if (session === connection) {
            session = null
            size = null
            status.text = message ?: "Conexão encerrada · Reconectar"
          }
        }
      })
    session = connection
    connection.start()
  }

  override fun onRequestPermissionsResult(
    requestCode: Int,
    permissions: Array<out String>,
    grantResults: IntArray,
  ) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    waitingPermission = false
    if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
      connect()
    } else {
      status.text = "Permissão do Termux necessária"
    }
  }

  private fun disconnect() {
    val old = session
    session = null
    size = null
    old?.stop()
  }

  private fun fit() {
    val dimensions = size ?: return
    if (frame.width <= 0 || frame.height <= 0) return
    val scale = minOf(frame.width.toFloat() / dimensions.width, frame.height.toFloat() / dimensions.height)
    val width = (dimensions.width * scale).toInt()
    val height = (dimensions.height * scale).toInt()
    if (video.layoutParams.width != width || video.layoutParams.height != height) {
      video.layoutParams = FrameLayout.LayoutParams(width, height, Gravity.CENTER)
    }
  }

  private fun sendKey(code: Int) {
    session?.send(Control.key(KeyEvent.ACTION_DOWN, code))
    session?.send(Control.key(KeyEvent.ACTION_UP, code))
  }

  private fun showKeyboard() {
    touch.requestFocus()
    (
      getSystemService(
        INPUT_METHOD_SERVICE,
      ) as InputMethodManager
    ).showSoftInput(touch, InputMethodManager.SHOW_IMPLICIT)
  }

  private fun openDex() {
    runTermux(
      arrayOf(
        "-c",
        "$BIN/adb -s 127.0.0.1:5555 shell 'cmd statusbar expand-settings; sleep 1; cmd statusbar click-tile com.sec.android.desktopmode.uiservice/.DesktopModeTile'",
      ),
    )
  }
}
