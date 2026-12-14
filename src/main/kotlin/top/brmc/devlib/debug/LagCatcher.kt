package top.brmc.devlib.debug

import java.util.ArrayList
import java.util.HashMap
import top.brmc.devlib.MathUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.SimpleSettings

/**
 * 一种简单而有效的方式，用于计算代码中
 * 两个位置之间的耗时
 */
object LagCatcher {
    /**
     * 存放各代码段及其开始计时的时间
     */
    private val startTimesMap: MutableMap<String, Long> = HashMap()

    /**
     * 存放各代码段及其对应的卡顿耗时列表
     */
    private val durationsMap: MutableMap<String, MutableList<Long>> = HashMap()

    /**
     * 将代码段及当前毫秒时间放入计时映射中
     *
     * @param section
     */
    @JvmStatic
    fun start(section: String) {
        if (SimpleSettings.LAG_THRESHOLD_MILLIS == -1) return
        startTimesMap.put(section, System.nanoTime())
    }

    /**
     * 停止对代码段计时；若耗时超过 [SimpleSettings] 中设置的阈值，
     * 则在控制台打印一条消息
     *
     * @param section
     */
    @JvmStatic
    fun end(section: String) {
        end(section, false)
    }

    /**
     * 停止对代码段计时；若耗时超过阈值，则在控制台打印一条消息。
     * rapid 为 true 表示总是记录耗时，
     * 为 false 表示仅在超过 [SimpleSettings] 中设置的上限时记录
     *
     * @param section
     * @param rapid
     */
    @JvmStatic
    fun end(section: String, rapid: Boolean) {
        end(
            section,
            if (rapid) 0 else SimpleSettings.LAG_THRESHOLD_MILLIS.toInt(),
            "{section} took {time} ms"
        )
    }

    /**
     * 停止对代码段计时；若耗时超过给定阈值，
     * 则在控制台打印自定义消息
     *
     * 使用 {section} 和 {time} 替换被调试的代码段及其耗时
     *
     * @param section
     * @param thresholdMs
     * @param message
     */
    @JvmStatic
    fun end(section: String, thresholdMs: Int, message: String) {
        var message: String = message
        val lag: Double = finishAndCalculate(section)
        if (lag > thresholdMs && SimpleSettings.LAG_THRESHOLD_MILLIS != -1) {
            message =
                (if (SimplePlugin.hasInstance()) "[" + SimplePlugin.getNamed() + " " + SimplePlugin.getVersion() + "] " else "") + message.replace(
                    "{section}",
                    section
                ).replace("{time}", MathUtil.formatTwoDigits(lag))
            System.out.println(message)
        }
    }

    /**
     * 尝试将给定代码连续快速运行给定的次数，
     * 把卡顿时间累加起来，以观察执行次数
     * 成倍增加时总共需要多长时间
     *
     * @param cycles
     * @param name   卡顿代码段名称
     * @param code
     */
    @JvmStatic
    fun performanceTest(cycles: Int, name: String, code: Runnable) {
        Valid.checkBoolean(cycles > 0, "Cycles must be above 0")
        start(name.toString() + "-whole")
        val lagMap: MutableList<Double> = ArrayList()
        for (i in 0..<cycles) {
            start(name)
            code.run()
            lagMap.add(finishAndCalculate(name))
        }
        System.out.println(
            "Test \'" + name + "\' took " + MathUtil.formatTwoDigits(
                finishAndCalculate(
                    name.toString() + "-whole"
                )
            ) + " ms. Average " + MathUtil.average(lagMap) + " ms"
        )
        // Measure individual sub sections of the performance test
        if (!durationsMap.isEmpty()) {
            for (entry in durationsMap.entries) {
                val section: String = entry.key
                var duration: Long = 0
                for (sectionDuration in entry.value) duration += sectionDuration
                System.out.println("\tSection \'" + section + "\' took " + MathUtil.formatTwoDigits(duration / 1000000.0))
            }
            System.out.println("Section measurement ended.")
            durationsMap.clear()
        }
    }

    /**
     * 与 [start] 方法类似，不同之处在于每次调用都会累加，
     * 并在 [performanceTest] 中显示！
     *
     * @param section
     */
    @JvmStatic
    fun performancePartStart(section: String) {
        val existing = durationsMap.get(section)
        val sectionDurations: MutableList<Long>
        if (existing == null) {
            sectionDurations = ArrayList()
            durationsMap.put(section, sectionDurations)
        } else {
            sectionDurations = existing
        }
        // Do not calculate duration, just append last time at the end
        sectionDurations.add(System.nanoTime())
    }

    /**
     * 与 [start] 方法类似，不同之处在于每次调用都会累加，
     * 并在 [performanceTest] 中显示！
     *
     * 它会捕获上一次 [performancePartStart] 调用以来的耗时，
     * 并把卡顿时间放入性能测试结束后显示的映射中。
     *
     * @param section
     */
    @JvmStatic
    fun performancePartSnap(section: String) {
        val sectionDurations: MutableList<Long> = durationsMap.get(section)
            ?: throw FoException("Section " + section + " is not measured! Are you calling it from performanceTest?")
        val index: Int = sectionDurations.size - 1
        val nanoTime: Long = sectionDurations.get(index)
        val duration: Long = System.nanoTime() - nanoTime
        sectionDurations.set(index, duration)
    }

    /**
     * 计算代码段的耗时（毫秒），并将其从计时映射中移除
     *
     * @param section
     * @return
     */
    private fun finishAndCalculate(section: String): Double {
        val nanoTime: Long? = startTimesMap.remove(section)
        return if (nanoTime == null) 0.0 else (System.nanoTime() - nanoTime) / 1000000.0
    }
}
