package top.brmc.devlib.exception

/**
 * 当命令参数无效时抛出
 */
class InvalidCommandArgException : CommandException {
    constructor()

    constructor(message: String) : super(message)

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}