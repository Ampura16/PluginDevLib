package top.brmc.devlib.remain.nbt

import java.util.function.UnaryOperator

enum class Casing(function: UnaryOperator<String>) {
    camelCase(UnaryOperator { s ->
        if (s.length < 2) return@UnaryOperator s.lowercase()
        Character.toLowerCase(s.get(0)) + s.substring(1)
    }),
    snake_case(UnaryOperator { s ->
        val result: StringBuilder = StringBuilder()
        // Convert the first letter to lowercase
        result.append(Character.toLowerCase(s.get(0)))
        // Iterate through the rest of the string
        for (i in 1..<s.length) {
            val currentChar: Char = s.get(i) // Convert uppercase letters to lowercase and add underscore
            if (Character.isUpperCase(currentChar)) result.append('_').append(Character.toLowerCase(currentChar))
            else result.append(currentChar)
        }
        result.toString()
    }),
    PascalCase(UnaryOperator { s ->
        if (s.length < 2) return@UnaryOperator s.uppercase()
        Character.toUpperCase(s.get(0)) + s.substring(1)
    }),
    lowercase(String::lowercase), UPPERCASE(String::uppercase);

    private val convert: UnaryOperator<String>

    init {
        this.convert = function
    }

    fun convertString(str: String): String {
        return this.convert.apply(str)
    }
}
