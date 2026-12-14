package top.brmc.devlib.menu.button

/**
 */
enum class StartPosition {
    TOP_LEFT,

    /**
     * 如果存在返回按钮，则自动放在返回按钮之后，
     * 即左下角倒数第二个槽位
     */
    BOTTOM_LEFT,

    BOTTOM_CENTER,

    CENTER,
}
