package com.gestaobem.dextouch

enum class KeyboardPage { LETTERS, SYMBOLS }

enum class KeyboardAction { SEND, SHIFT, PAGE, CLOSE }

data class KeyboardKey(
  val label: String,
  val text: String = "",
  val code: Int = 0,
  val weight: Float = 1f,
  val action: KeyboardAction = KeyboardAction.SEND,
)

data class KeyboardState(
  val shift: Boolean = false,
  val page: KeyboardPage = KeyboardPage.LETTERS,
)

object Keyboard {
  const val CODE_UP = 19
  const val CODE_DOWN = 20
  const val CODE_LEFT = 21
  const val CODE_RIGHT = 22
  const val CODE_TAB = 61
  const val CODE_ENTER = 66
  const val CODE_DEL = 67
  const val CODE_ESCAPE = 111

  private const val ACTION_DOWN = 0
  private const val ACTION_UP = 1
  private const val WIDE = 1.6f
  private const val SPACE_WEIGHT = 4f

  fun rows(state: KeyboardState): List<List<KeyboardKey>> {
    val page = if (state.page == KeyboardPage.SYMBOLS) symbolRows() else letterRows(state.shift)
    return listOf(utilityRow()) + page
  }

  fun packets(key: KeyboardKey): List<ByteArray> =
    when {
      key.text.isNotEmpty() -> listOf(Control.text(key.text))
      key.code != 0 -> listOf(Control.key(ACTION_DOWN, key.code), Control.key(ACTION_UP, key.code))
      else -> emptyList()
    }

  fun next(
    state: KeyboardState,
    key: KeyboardKey,
  ): KeyboardState =
    when (key.action) {
      KeyboardAction.SHIFT -> state.copy(shift = !state.shift)
      KeyboardAction.PAGE -> state.copy(page = other(state.page))
      else -> state
    }

  private fun other(page: KeyboardPage) =
    if (page == KeyboardPage.LETTERS) KeyboardPage.SYMBOLS else KeyboardPage.LETTERS

  private fun utilityRow() =
    listOf(
      special("Esc", CODE_ESCAPE),
      special("Tab", CODE_TAB),
      special("←", CODE_LEFT),
      special("↑", CODE_UP),
      special("↓", CODE_DOWN),
      special("→", CODE_RIGHT),
      control("Fechar", KeyboardAction.CLOSE, WIDE),
    )

  private fun letterRows(shift: Boolean): List<List<KeyboardKey>> {
    fun letters(values: String) = typedRow(if (shift) values.uppercase() else values)
    return listOf(
      letters("1234567890"),
      letters("qwertyuiop"),
      letters("asdfghjkl"),
      listOf(control("Shift", KeyboardAction.SHIFT, WIDE)) + letters("zxcvbnm") + special("Apagar", CODE_DEL, WIDE),
      listOf(
        control("?123", KeyboardAction.PAGE, WIDE),
        typed(","),
        space(),
        typed("."),
        special("Enter", CODE_ENTER, WIDE),
      ),
    )
  }

  private fun symbolRows() =
    listOf(
      typedRow("!@#$%&*()_"),
      typedRow("+-=/\\|~^`"),
      typedRow("[]{};:\"?"),
      listOf(control("ABC", KeyboardAction.PAGE, WIDE)) + typedRow("<>,.") + special("Apagar", CODE_DEL, WIDE),
      listOf(space(), special("Enter", CODE_ENTER, WIDE)),
    )

  private fun typedRow(values: String) = values.map { typed(it.toString()) }

  private fun typed(value: String) = KeyboardKey(value, text = value)

  private fun space() = KeyboardKey("Espaço", text = " ", weight = SPACE_WEIGHT)

  private fun special(
    label: String,
    code: Int,
    weight: Float = 1f,
  ) = KeyboardKey(label, code = code, weight = weight)

  private fun control(
    label: String,
    action: KeyboardAction,
    weight: Float = 1f,
  ) = KeyboardKey(label, weight = weight, action = action)
}
