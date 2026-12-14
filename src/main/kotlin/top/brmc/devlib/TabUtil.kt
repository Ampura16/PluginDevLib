package top.brmc.devlib

import java.util.ArrayList
import java.util.Collections
import top.brmc.devlib.SerializeUtil.Mode

/**
 * Tab 补全工具类。
 */
object TabUtil {
    /**
     * 为给定数组返回 Tab 补全列表，会尝试推断数组元素的类型，
     * 支持聊天颜色、命令发送者、枚举等。
     *
     * @param T
     * @param partialName
     * @param elements
     * @return
     */
    @SafeVarargs
    @JvmStatic
    fun <T> complete(partialName: String, vararg elements: T): MutableList<String> {
        val clone: MutableList<String> = ArrayList()
        if (elements != null) for (element in elements) if (element != null) if (element is Iterable<*>) for (iterable in element as Iterable<*>) clone.add(
            if (iterable is Enum<*>) iterable.toString().lowercase() else SerializeUtil.serialize(Mode.YAML, iterable)
                .toString()
        )
        else  // Trick: Automatically parse enum constants
            if (element is Array<*> && element.isNotEmpty() && element[0] is Enum<*>) {
                val constants: Array<out Enum<*>>? = (element[0] as Enum<*>).javaClass.enumConstants
                if (constants != null) for (iterable in constants) clone.add(iterable.toString().lowercase())
            }
            else {
                val lowercase: Boolean = element is Enum<*>
                val parsed: String = SerializeUtil.serialize(Mode.YAML, element).toString()
                if (!"".equals(parsed)) clone.add(if (lowercase) parsed.lowercase() else parsed)
            }
        return complete(partialName, clone)
    }

    /**
     * 为给定集合返回有效的 Tab 补全
     *
     * @param partialName
     * @param all
     * @return
     */
    @JvmStatic
    fun complete(partialName: String, all: Iterable<String>): MutableList<String> {
        var partialName: String = partialName
        val tab: ArrayList<String> = ArrayList()
        for (s in all) tab.add(s)
        partialName = partialName.lowercase()
        val iterator: MutableIterator<String> = tab.iterator()
        while (iterator.hasNext()) {
            val `val`: String = iterator.next()
            if (!`val`.lowercase().startsWith(partialName)) iterator.remove()
        }
        Collections.sort(tab)
        return tab
    }
}
