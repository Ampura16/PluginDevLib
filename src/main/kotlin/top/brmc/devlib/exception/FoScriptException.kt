package top.brmc.devlib.exception

class FoScriptException : FoException {
    private val javascript: String
    private val lineNumber: Int

    constructor(message: String, javascript: String, lineNumber: Int, cause: Throwable) : super(
        message,
        cause
    ) {
        this.javascript = javascript
        this.lineNumber = lineNumber
    }

    constructor(message: String, javascript: String, lineNumber: Int) : super(message) {
        this.javascript = javascript
        this.lineNumber = lineNumber
    }

    fun getErrorLine(): String {
        val lines: Array<String> = javascript.split("\n").toTypedArray()
        val actualLine: Int = this.lineNumber - 1
        if (actualLine < 0 || actualLine >= lines.size) return "invalid line number"
        return lines[actualLine].trim()
    }

    fun getJavascript(): String {
        return this.javascript
    }

    fun getLineNumber(): Int {
        return this.lineNumber
    }

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
