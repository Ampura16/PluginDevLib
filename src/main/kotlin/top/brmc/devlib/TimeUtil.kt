package top.brmc.devlib

import java.sql.Timestamp
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.regex.Matcher
import java.util.regex.Pattern
import top.brmc.devlib.model.Replacer
import top.brmc.devlib.settings.SimpleLocalization.Cases
import top.brmc.devlib.settings.SimpleSettings

/**
 * 在 tick 与时间之间换算的工具类。
 */
object TimeUtil {
    /**
     * 识别 1d1h1s 这类日期的正则
     */
    private val TOKEN_PATTERN: Pattern = Pattern.compile( // Months
        // Weeks
        // Days
        // Hours
        // Minutes
        // Seconds (the "s" may be left out)
        "(?:([0-9]+)\\s*y[a-z]*[,\\s]*)?" + "(?:([0-9]+)\\s*mo[a-z]*[,\\s]*)?" + "(?:([0-9]+)\\s*w[a-z]*[,\\s]*)?" + "(?:([0-9]+)\\s*d[a-z]*[,\\s]*)?" + "(?:([0-9]+)\\s*h[a-z]*[,\\s]*)?" + "(?:([0-9]+)\\s*m[a-z]*[,\\s]*)?" + "(?:([0-9]+)\\s*(?:s[a-z]*)?)?",
        Pattern.CASE_INSENSITIVE
    )

    // ------------------------------------------------------------------------------------------------------------
    // Current time
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 自 1970 年 1 月 1 日起经过的秒数
     *
     * @return System.currentTimeMillis / 1000
     */
    @JvmStatic
    fun currentTimeSeconds(): Long {
        return System.currentTimeMillis() / 1000
    }

    /**
     * 自 1970 年 1 月 1 日起经过的 tick 数
     *
     * @return System.currentTimeMillis / 50
     */
    @JvmStatic
    fun currentTimeTicks(): Long {
        return System.currentTimeMillis() / 50
    }

    // ------------------------------------------------------------------------------------------------------------
    // Formatting
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回按 [SimpleSettings.DATE_FORMAT] 格式化的当前时间
     * 默认格式为 DAY.MONTH.YEAR HOUR:MINUTES:SECONDS
     *
     * @return
     */
    @JvmStatic
    fun getFormattedDate(): String {
        return getFormattedDate(System.currentTimeMillis())
    }

    /**
     * 返回按 [SimpleSettings.DATE_FORMAT] 格式化的给定毫秒时间戳
     * 默认格式为 DAY.MONTH.YEAR HOUR:MINUTES:SECONDS
     *
     * @param time
     * @return
     */
    @JvmStatic
    fun getFormattedDate(time: Long): String {
        return SimpleSettings.DATE_FORMAT.format(time)
    }

    /**
     * 返回按 [SimpleSettings.DATE_FORMAT_SHORT] 格式化的当前时间
     * 默认格式为 DAY.MONTH.YEAR HOUR:MINUTES
     *
     * @return
     */
    @JvmStatic
    fun getFormattedDateShort(): String {
        return getFormattedDateShort(System.currentTimeMillis())
    }

    /**
     * 返回按 [SimpleSettings.DATE_FORMAT_SHORT] 格式化的给定毫秒日期
     * 默认格式为 DAY.MONTH.YEAR HOUR:MINUTES
     *
     * @param time
     * @return
     */
    @JvmStatic
    fun getFormattedDateShort(time: Long): String {
        return SimpleSettings.DATE_FORMAT_SHORT.format(time)
    }

    /**
     * 返回按 [SimpleSettings.DATE_FORMAT_MONTH] 格式化的当前时间
     * 默认格式为 DAY.MONTH HOUR:MINUTES
     *
     * @return
     */
    @JvmStatic
    fun getFormattedDateMonth(): String {
        return getFormattedDateMonth(System.currentTimeMillis())
    }

    /**
     * 返回按 [SimpleSettings.DATE_FORMAT_MONTH] 格式化的给定毫秒日期
     * 默认格式为 DAY.MONTH HOUR:MINUTES
     *
     * @param time
     * @return
     */
    @JvmStatic
    fun getFormattedDateMonth(time: Long): String {
        return SimpleSettings.DATE_FORMAT_MONTH.format(time)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Converting
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 将人类可读格式的时间（如 "10 minutes"）转换为
     * 秒。
     *
     * @param humanReadableTime 人类可读时间格式：{time} {period}
     * 例如：5 seconds、10 ticks、7 minutes、12 hours 等。
     * @return 转换后的人类时间（秒）
     */
    @JvmStatic
    fun toTicks(humanReadableTime: String): Long {
        Valid.checkNotNull(humanReadableTime, "Time is null")
        var seconds: Long = 0L
        val split: Array<String> = humanReadableTime.split(" ").toTypedArray()
        require(split.size >= 2) { "Expected human readable time like \'1 second\', got \'" + humanReadableTime + "\' instead" }
        for (i in 1..<split.size) {
            val sub: String = split[i].lowercase()
            var multiplier: Int = 0 // e.g 2 hours = 2
            var unit: Long = 0 // e.g hours = 3600
            var isTicks: Boolean = false
            try {
                multiplier = Integer.parseInt(split[i - 1])
            } catch (e: NumberFormatException) {
                continue
            }
            // attempt to match the unit time
            if (sub.startsWith("tick")) isTicks = true
            else if (sub.startsWith("second")) unit = 1
            else if (sub.startsWith("minute")) unit = 60
            else if (sub.startsWith("hour")) unit = 3600
            else if (sub.startsWith("day")) unit = 86400
            else if (sub.startsWith("week")) unit = 604800
            else if (sub.startsWith("month")) unit = 2629743
            else if (sub.startsWith("year")) unit = 31556926
            else if (sub.startsWith("potato")) unit = 1337
            else throw IllegalArgumentException("Must define date type! Example: \'1 second\' (Got \'" + sub + "\')")
            seconds += multiplier * (if (isTicks) 1 else unit * 20)
        }
        return seconds
    }

    /**
     * 将给定的秒数时间格式化为以下格式：
     *
     * "1 hour 50 minutes 10 seconds" 或类似，更短也行
     *
     * @param seconds
     * @return
     */
    @JvmStatic
    fun formatTimeGeneric(seconds: Long): String {
        val second: Long = seconds % 60
        var minute: Long = seconds / 60
        var hourMsg: String = ""
        if (minute >= 60) {
            val hour: Long = seconds / 60 / 60
            minute %= 60
            hourMsg = Cases.HOUR.formatWithCount(hour) + " "
        }
        return hourMsg.toString() + (if (minute != 0L) Cases.MINUTE.formatWithCount(minute) + " " else "") + Cases.SECOND.formatWithCount(
            second
        )
    }

    /**
     * 将时间格式化为 "X days Y hours Z minutes Å seconds"
     *
     * @param seconds
     * @return
     */
    @JvmStatic
    fun formatTimeDays(seconds: Long): String {
        val minutes: Long = seconds / 60
        val hours: Long = minutes / 60
        val days: Long = hours / 24
        return (if (days != 0L) Cases.DAY.formatWithCount(days) + " " else "") + (if (hours % 24 != 0L) Cases.HOUR.formatWithCount(
            hours % 24
        ) + " " else "") + (if (minutes % 60 != 0L) Cases.MINUTE.formatWithCount(minutes % 60) + " " else "") + Cases.SECOND.formatWithCount(
            seconds % 60
        )
    }

    /**
     * 将秒数时间格式化，例如：10d 5h 10m 20s 或仅 5m 10s
     * 若秒数为零则输出 0s
     *
     * @param seconds
     * @return
     */
    @JvmStatic
    fun formatTimeShort(seconds: Long): String {
        var seconds: Long = seconds
        var minutes: Long = seconds / 60
        var hours: Long = minutes / 60
        val days: Long = hours / 24
        hours = hours % 24
        minutes = minutes % 60
        seconds = seconds % 60
        return (if (days > 0) days.toString() + "d " else "") + (if (hours > 0) hours.toString() + "h " else "") + (if (minutes > 0) minutes.toString() + "m " else "") + seconds + "s"
    }

    /**
     * 将秒数时间格式化为冒号分隔，例如：1 小时 20 分钟为 01:20:00
     * 若秒数为零则输出 00:00
     *
     * @param seconds
     * @return
     */
    @JvmStatic
    fun formatTimeColon(seconds: Long): String {
        var seconds: Long = seconds
        var minutes: Long = seconds / 60
        var hours: Long = minutes / 60
        val days: Long = hours / 24
        hours = hours % 24
        minutes = minutes % 60
        seconds = seconds % 60
        return (if (days > 0) (if (days < 10) "0" else "") + days + ":" else "") + (if (hours > 0) (if (hours < 10) "0" else "") + hours + ":" else "") + (if (minutes > 0) (if (minutes < 10) "0" else "") + minutes + ":" else "00:") + (if (seconds < 10) "0" else "") + seconds
    }

    /**
     * 将给定字符串标记转换为毫秒
     *
     * 例如：1y、1mo、1w、1d、1h、1m、1s，这些可以组合使用
     *
     * @param text
     * @return
     */
    @JvmStatic
    fun toMilliseconds(text: String): Long {
        val matcher: Matcher = TOKEN_PATTERN.matcher(text)
        var years: Long = 0
        var months: Long = 0
        var weeks: Long = 0
        var days: Long = 0
        var hours: Long = 0
        var minutes: Long = 0
        var seconds: Long = 0
        var found: Boolean = false
        while (matcher.find()) {
            if (matcher.group() == null || matcher.group().isEmpty()) continue
            for (i in 0..<matcher.groupCount()) if (matcher.group(i) != null && !matcher.group(i).isEmpty()) {
                found = true
                break
            }
            if (found) {
                for (i in 1..7) if (matcher.group(i) != null && !matcher.group(i).isEmpty()) {
                    val output: Long = java.lang.Long.parseLong(matcher.group(i))
                    if (i == 1) {
                        checkLimit("years", output, 10)
                        years = output
                    } else if (i == 2) {
                        checkLimit("months", output, 12 * 100)
                        months = output
                    } else if (i == 3) {
                        checkLimit("weeks", output, 4 * 100)
                        weeks = output
                    } else if (i == 4) {
                        checkLimit("days", output, 31 * 100)
                        days = output
                    } else if (i == 5) {
                        checkLimit("hours", output, 24 * 100)
                        hours = output
                    } else if (i == 6) {
                        checkLimit("minutes", output, 60 * 100)
                        minutes = output
                    } else if (i == 7) {
                        checkLimit("seconds", output, 60 * 100)
                        seconds = output
                    }
                }
                break
            }
        }
        if (!found) throw NumberFormatException("Date not found from: " + text)
        return (seconds + (minutes * 60) + (hours * 3600) + (days * 86400) + (weeks * 7 * 86400) + (months * 30 * 86400) + (years * 365 * 86400)) * 1000
    }

    /*
	 * Check value over limit
	 */
    private fun checkLimit(type: String, value: Long, maxLimit: Int) {
        require(value <= maxLimit) { "Value type " + type + " is out of bounds! Max limit: " + maxLimit + ", given: " + value }
    }

    /**
     * 将当前时间转换为 MySQL 可识别的格式
     *
     * @return
     */
    @JvmStatic
    fun toSQLTimestamp(): String {
        return toSQLTimestamp(System.currentTimeMillis())
    }

    /**
     * 将给定 long 时间戳转换为 MySQL 可识别的格式
     *
     * @param timestamp
     * @return
     */
    @JvmStatic
    fun toSQLTimestamp(timestamp: Long): String {
        val date: Date = Date(timestamp)
        return Timestamp(date.getTime()).toString()
    }

    /**
     * 将给定 MySQL 时间戳转换为 long
     *
     * @param timestamp
     * @return
     */
    @JvmStatic
    fun fromSQLTimestamp(timestamp: String): Long {
        return Timestamp.valueOf(timestamp).getTime()
    }

    /**
     * 检查当前时间是否在指定时间范围内。
     *
     * @param time 要检查的时间字符串。格式应为 'dd MMM yyyy, HH:mm'，可包含 {year}、{month}、{day}、{hour}、{minute} 和 {second} 等代表当前时间段的变量。
     * @param future 若为 true 则检查当前时间是否早于指定时间，若为 false 则检查是否晚于指定时间。
     * @return 若当前时间在指定时间范围内则返回 true，否则返回 false。
     *
     * 若时间字符串格式不正确或包含无效变量则抛出 ParseException。
     *
     * 本方法工作流程如下：
     * 1. 用 Calendar.getInstance() 获取当前时间。
     * 2. 将时间字符串中的月份简写（Jan、Feb 等）替换为全称（January、February 等）。
     * 3. 将时间字符串中的变量（{year}、{month} 等）替换为当前值。
     * 4. 将时间字符串解析为时间戳。
     * 5. 若 'future' 参数为 true 则检查当前时间是否早于时间戳，若为 false 则检查是否晚于时间戳。
     * 6. 若当前时间不在指定时间范围内则返回 false，否则返回 true。
     */
    @JvmStatic
    fun isInTimeframe(time: String, future: Boolean): Boolean {
        var time: String = time
        if (time == null) {
            throw NullPointerException("time is marked non-null but is null")
        }
        val calendar: Calendar = Calendar.getInstance()
        val months: Array<String> =
            arrayOf<String>("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val fullNameMonths: Array<String> = arrayOf<String>(
            "January",
            "February",
            "March",
            "April",
            "May",
            "June",
            "July",
            "August",
            "September",
            "October",
            "November",
            "December"
        )
        for (i in months.indices) time = time.replace(Regex(months[i].toString() + "\\b"), fullNameMonths[i])
        time = Replacer.replaceArray(
            time,
            "year",
            calendar.get(Calendar.YEAR),
            "month",
            fullNameMonths[calendar.get(Calendar.MONTH)],
            "day",
            calendar.get(Calendar.DAY_OF_MONTH),
            "hour",
            calendar.get(Calendar.HOUR_OF_DAY),
            "minute",
            calendar.get(Calendar.MINUTE),
            "second",
            calendar.get(Calendar.SECOND)
        )
        try {
            val timestamp: Long = SimpleDateFormat("dd MMM yyyy, HH:mm").parse(time).getTime()
            if (future) {
                if (System.currentTimeMillis() < timestamp) return false
            } else {
                if (System.currentTimeMillis() > timestamp) return false
            }
        } catch (ex: ParseException) {
            Common.throwError(
                ex,
                "Syntax error in time operator.",
                "Valid: \'dd MMM yyyy, HH:mm\' with {year/month/day/hour/minute/second} variables.",
                "Got: " + time
            )
        }
        return true
    }
}
