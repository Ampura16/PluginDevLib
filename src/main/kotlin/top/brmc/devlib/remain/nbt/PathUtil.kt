package top.brmc.devlib.remain.nbt

import java.util.ArrayList
import java.util.regex.Matcher
import java.util.regex.Pattern

internal object PathUtil {
    private val pattern: Pattern = Pattern.compile("[^\\\\](\\.)")
    private val indexPattern: Pattern = Pattern.compile(".*\\[(-?[0-9]+)\\]")

    @JvmStatic
    fun splitPath(path: String): MutableList<PathSegment> {
        val list: MutableList<PathSegment> = ArrayList()
        val matcher: Matcher = pattern.matcher(path)
        var startIndex: Int = 0
        while (matcher.find(startIndex)) {
            list.add(
                PathSegment(
                    path.substring(startIndex, matcher.end() - 1).replace("\\.", ".")
                )
            )
            startIndex = matcher.end()
        }
        list.add(PathSegment(path.substring(startIndex).replace("\\.", ".")))
        return list
    }

    class PathSegment internal constructor(path: String) {
        private val path: String
        private val index: Int?

        init {
            val matcher: Matcher = indexPattern.matcher(path)
            if (matcher.find()) {
                this.path = path.substring(0, path.indexOf("["))
                this.index = Integer.parseInt(matcher.group(1))
            } else {
                this.path = path
                this.index = null
            }
        }

        fun getPath(): String {
            return this.path
        }

        fun getIndex(): Int {
            return this.index!!
        }

        fun hasIndex(): Boolean {
            return this.index != null
        }

        override fun toString(): String {
            return "PathSegment [path=" + this.path + ", index=" + this.index + "]"
        }
    }
}
