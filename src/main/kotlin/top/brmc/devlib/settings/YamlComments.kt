package top.brmc.devlib.settings

import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.HashMap
import java.util.HashSet
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.MemorySection
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.configuration.serialization.ConfigurationSerializable
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.remain.Remain
import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.Yaml

/**
 * 用于在保留当前值和注释的同时，向配置中更新/添加新节/键的类
 * 算法：
 * 读取新文件并扫描注释和被忽略的节；如果发现被忽略的节，则将其视为注释。
 * 读取并写入新配置的每一行；如果旧配置中有给定键的值，则将该值写入新配置。
 * 如果某个键上方附有注释，则先写入该注释。
 *
 * @author tchristofferson, kangarko
 *
 * 来源：https://github.com/tchristofferson/Config-Updater
 * 由 brmc.top 修改
 */
internal object YamlComments {
    /**
     * 根据插件 jar 内的资源更新 yaml 文件
     *
     * @param resourceName 用作更新来源的 yaml 文件名，通常为 config.yml
     * @param toUpdate 要更新的 yaml 文件
     * @param ignoredSections 不进行强制更新和设置注释的节
     */
    @JvmStatic
    fun writeComments(resourceName: String, toUpdate: File, ignoredSections: MutableList<String>) {
        try {
            if (resourceName == null) {
                throw NullPointerException("resourceName is marked non-null but is null")
            }
            if (toUpdate == null) {
                throw NullPointerException("toUpdate is marked non-null but is null")
            }
            if (ignoredSections == null) {
                throw NullPointerException("ignoredSections is marked non-null but is null")
            }
            val newLines: MutableList<String> = FileUtil.getInternalFileContent(resourceName)!!
            val currentConfig: YamlConfiguration = YamlConfiguration()
            try {
                currentConfig.load(toUpdate)
            } catch (t: Throwable) {
                Remain.sneaky(t)
            }
            val defaultConfig: YamlConfiguration = YamlConfiguration()
            try {
                defaultConfig.loadFromString(newLines.joinToString("\n"))
            } catch (t: Throwable) {
                Remain.sneaky(t)
            }
            val writer: BufferedWriter =
                BufferedWriter(OutputStreamWriter(FileOutputStream(toUpdate), StandardCharsets.UTF_8))
            // ignoredSections can ONLY contain configurations sections
            for (ignoredSection in ignoredSections) if (defaultConfig.isSet(ignoredSection)) Valid.checkBoolean(
                defaultConfig.isConfigurationSection(ignoredSection),
                "Can only ignore config sections in " + resourceName + " (file " + toUpdate + ")" + " not \'" + ignoredSection + "\' that is " + defaultConfig.get(
                    ignoredSection
                )
            )
            // Save keys added to config that are not in default and would otherwise be lost
            val newKeys: MutableSet<String> = defaultConfig.getKeys(true)
            val removedKeys: MutableMap<String, Any> = HashMap()
            outerLoop@ for (oldEntry in currentConfig.getValues(true).entries) {
                val oldKey: String = oldEntry.key
                for (ignoredKey in ignoredSections) if (oldKey.startsWith(ignoredKey)) continue@outerLoop
                if (!newKeys.contains(oldKey)) removedKeys.put(oldKey, oldEntry.value)
            }
            // Move to unused/ folder and retain old path
            if (!removedKeys.isEmpty()) {
                val backupFile: File = FileUtil.getOrMakeFile("unused/" + toUpdate.getName())
                val backupConfig: FileConfiguration = YamlConfiguration.loadConfiguration(backupFile)
                for (entry in removedKeys.entries) backupConfig.set(entry.key, entry.value)
                backupConfig.save(backupFile)
                Common.warning("The following entries in " + toUpdate.getName() + " are unused and were moved into " + backupFile + ": " + removedKeys.keys)
            }
            val dumperOptions: DumperOptions = DumperOptions()
            dumperOptions.setWidth(4096)
            val yaml: Yaml = Yaml(dumperOptions)
            val comments: MutableMap<String?, String> =
                parseComments(newLines, currentConfig)
            write(
                defaultConfig,
                currentConfig,
                comments,
                ignoredSections,
                writer,
                yaml
            )
        } catch (`$ex`: Throwable) {
            throw `$ex`
        }
    }

    // Write method doing the work.
    // It checks if key has a comment associated with it and writes comment then the key and value
    @Throws(IOException::class)
    private fun write(
        newConfig: FileConfiguration,
        oldConfig: FileConfiguration,
        comments: MutableMap<String?, String>,
        ignoredSections: MutableList<String>,
        writer: BufferedWriter,
        yaml: Yaml
    ) {
        val copyAllowed: MutableSet<String> = HashSet()
        val copyDenied: MutableSet<String> = HashSet()
        val reverseCopy: MutableSet<String> = HashSet()
        outerloop@ for (key in newConfig.getKeys(true)) {
            var skipKey: Boolean = false
            var ignoreRest: Boolean = false
            for (allowed in copyAllowed) if (key.startsWith(allowed)) {
                ignoreRest = true
                break
            }
            if (!ignoreRest) {
                // These keys are already written below
                for (allowed in reverseCopy) if (key.startsWith(allowed)) {
                    skipKey = true
                    break
                }
            }
            if (!ignoreRest && !skipKey) for (ignoredSection in ignoredSections) {
                if (key.equals(ignoredSection)) {
                        val oldIgnoredObject: Any? = oldConfig.get(ignoredSection)
                        val newIgnoredObject: Any? = newConfig.get(ignoredSection)
                        // Special case if people put [] or {}
                        if (("{}".equals(oldIgnoredObject) && "{}".equals(newIgnoredObject)) || (oldIgnoredObject is List<*> && (oldIgnoredObject as MutableList<*>).isEmpty() && newIgnoredObject is List<*> && (newIgnoredObject as MutableList<*>).isEmpty()) || (oldIgnoredObject is MemorySection && (oldIgnoredObject as MemorySection).getKeys(
                                false
                            )
                                .isEmpty()) && newIgnoredObject is MemorySection && (newIgnoredObject as MemorySection).getKeys(
                                false
                            ).isEmpty()
                        ) {
                            copyDenied.add(ignoredSection)
                            write0(
                                key,
                                "{}",
                                true,
                                newConfig,
                                oldConfig,
                                comments,
                                ignoredSections,
                                writer,
                                yaml
                            )
                            skipKey = true
                            break
                        }
                        // Write from new to old config
                        if (!oldConfig.isSet(ignoredSection)) {
                            copyAllowed.add(ignoredSection)
                            break
                        } else  // Write from old to new, copying all keys and subkeys manually
                        {
                            write0(
                                key,
                                null,
                                true,
                                newConfig,
                                oldConfig,
                                comments,
                                ignoredSections,
                                writer,
                                yaml
                            )
                            for (oldKey in oldConfig.getConfigurationSection(ignoredSection)!!
                                .getKeys(true)) write0(
                                ignoredSection.toString() + "." + oldKey,
                                null,
                                true,
                                oldConfig,
                                newConfig,
                                comments,
                                ignoredSections,
                                writer,
                                yaml
                            )
                            reverseCopy.add(ignoredSection)
                            skipKey = true
                            break
                        }
                    }
                    if (key.startsWith(ignoredSection)) {
                        skipKey = true
                        break
                    }
                }
            if (skipKey) continue@outerloop
            write0(
                key,
                null,
                false,
                newConfig,
                oldConfig,
                comments,
                ignoredSections,
                writer,
                yaml
            )
        }
        val danglingComments: String? = comments.get(null)
        if (danglingComments != null) writer.write(danglingComments)
        writer.close()
    }

    @Throws(IOException::class)
    private fun write0(
        key: String,
        forceWriteKey: String?,
        forceNew: Boolean,
        newConfig: FileConfiguration,
        oldConfig: FileConfiguration,
        comments: MutableMap<String?, String>,
        ignoredSections: MutableList<String>,
        writer: BufferedWriter,
        yaml: Yaml
    ) {
        val keys: Array<String> = key.split("\\.").toTypedArray()
        val actualKey: String = keys[keys.size - 1]
        val comment: String? = comments.remove(key)
        val prefixBuilder: StringBuilder = StringBuilder()
        val indents: Int = keys.size - 1
        appendPrefixSpaces(prefixBuilder, indents)
        val prefixSpaces: String = prefixBuilder.toString()
        // No \n character necessary, new line is automatically at end of comment
        if (comment != null) writer.write(comment)
        val newObj: Any? = newConfig.get(key)
        val oldObj: Any? = oldConfig.get(key)
        // Force write whatever the parameter says
        if (forceWriteKey != null) write(
            forceWriteKey,
            actualKey,
            prefixSpaces,
            yaml,
            writer
        )
        else  // Write the old section
            if (newObj is ConfigurationSection && !forceNew && oldObj is ConfigurationSection) writeSection(
                writer,
                actualKey,
                prefixSpaces,
                oldObj as ConfigurationSection
            )
            else  // Write the new section, old value is no more
                if (newObj is ConfigurationSection) writeSection(
                    writer,
                    actualKey,
                    prefixSpaces,
                    newObj as ConfigurationSection
                )
                else  // Write the old object
                    if (oldObj != null && !forceNew) write(
                        oldObj,
                        actualKey,
                        prefixSpaces,
                        yaml,
                        writer
                    )
                    else  // Write new object
                        write(newObj, actualKey, prefixSpaces, yaml, writer)
    }

    // Doesn't work with configuration sections, must be an actual object
    // Auto checks if it is serializable and writes to file
    @Throws(IOException::class)
    private fun write(obj: Any?, actualKey: String, prefixSpaces: String, yaml: Yaml, writer: BufferedWriter) {
        if (obj is ConfigurationSerializable) writer.write((prefixSpaces + actualKey).toString() + ": " + yaml.dump((obj as ConfigurationSerializable).serialize()))
        else if (obj is String || obj is Character) {
            if (obj is String) {
                val string: String = obj as String
                if (string.equals("{}")) {
                    writer.write((prefixSpaces + actualKey).toString() + ": {}\n")
                    return
                } else  // Split multi line strings using |-
                    if (string.contains("\n")) {
                        writer.write((prefixSpaces + actualKey).toString() + ": |-\n")
                        for (line in string.split("\n")) writer.write(prefixSpaces.toString() + "    " + line + "\n")
                        return
                    }
            }
            writer.write((prefixSpaces + actualKey).toString() + ": " + yaml.dump(obj))
        } else if (obj is List<*>) writeList(
            obj as MutableList<*>,
            actualKey,
            prefixSpaces,
            yaml,
            writer
        )
        else writer.write((prefixSpaces + actualKey).toString() + ": " + yaml.dump(obj))
    }

    // Writes a configuration section
    @Throws(IOException::class)
    private fun writeSection(
        writer: BufferedWriter,
        actualKey: String,
        prefixSpaces: String,
        section: ConfigurationSection
    ) {
        if (section.getKeys(false).isEmpty()) writer.write((prefixSpaces + actualKey).toString() + ":")
        else writer.write((prefixSpaces + actualKey).toString() + ":")
        writer.write("\n")
    }

    // Writes a list of any object
    @Throws(IOException::class)
    private fun writeList(
        list: MutableList<*>,
        actualKey: String,
        prefixSpaces: String,
        yaml: Yaml,
        writer: BufferedWriter
    ) {
        writer.write(getListAsString(list, actualKey, prefixSpaces, yaml))
    }

    private fun getListAsString(list: MutableList<*>, actualKey: String, prefixSpaces: String, yaml: Yaml): String {
        val builder: StringBuilder = StringBuilder(prefixSpaces).append(actualKey).append(":")
        if (list.isEmpty()) {
            builder.append(" []\n")
            return builder.toString()
        }
        builder.append("\n")
        for (i in 0..<list.size) {
            val o: Any? = list.get(i)
            if (o is Map<*, *>) {
                var entryIndex: Int = 0
                for (entry in (o as MutableMap<*, *>).entries) {
                    builder.append(prefixSpaces)
                    if (entryIndex == 0) builder.append("- ")
                    else builder.append("  ")
                    builder.append(entry.key).append(": ").append(yaml.dump(entry.value))
                    entryIndex++
                }
            } else if (o is String || o is Character) builder.append(prefixSpaces).append("- \'")
                .append(o.toString().replace("\'", "\'\'")).append("\'")
            else if (o is List<*>) builder.append(prefixSpaces).append("- ").append(yaml.dump(o))
            else builder.append(prefixSpaces).append("- ").append(o)
            if (i != list.size) builder.append("\n")
        }
        return builder.toString()
    }

    //Key is the config key, value = comment and/or ignored sections
    //Parses comments, blank lines, and ignored sections
    private fun parseComments(lines: MutableList<String>, oldConfig: FileConfiguration): MutableMap<String?, String> {
        val comments: MutableMap<String?, String> = HashMap()
        val builder: StringBuilder = StringBuilder()
        val keyBuilder: StringBuilder = StringBuilder()
        var lastLineIndentCount: Int = 0
        //outer:
        for (line in lines) {
            if (line != null && line.trim().startsWith("-")) continue
            if (line == null || line.trim().equals("") || line.trim().startsWith("#")) builder.append(line).append("\n")
            else {
                lastLineIndentCount =
                    setFullKey(keyBuilder, line, lastLineIndentCount)
                if (keyBuilder.length > 0) {
                    comments.put(keyBuilder.toString(), builder.toString())
                    builder.setLength(0)
                }
            }
        }
        if (builder.length > 0) comments.put(null, builder.toString())
        return comments
    }

    //Counts spaces in front of key and divides by 2 since 1 indent = 2 spaces
    private fun countIndents(s: String): Int {
        var spaces: Int = 0
        for (c in s.toCharArray()) if (c == ' ') spaces += 1
        else break
        return spaces / 2
    }

    //Ex. keyBuilder = key1.key2.key3 --> key1.key2
    private fun removeLastKey(keyBuilder: StringBuilder) {
        var temp: String = keyBuilder.toString()
        val keys: Array<String> = temp.split("\\.").toTypedArray()
        if (keys.size == 1) {
            keyBuilder.setLength(0)
            return
        }
        temp = temp.substring(0, temp.length - keys[keys.size - 1].length - 1)
        keyBuilder.setLength(temp.length)
    }

    //Updates the keyBuilder and returns configLines number of indents
    private fun setFullKey(keyBuilder: StringBuilder, configLine: String, lastLineIndentCount: Int): Int {
        val currentIndents: Int = countIndents(configLine)
        val key: String = configLine.trim().split(":")[0]
        if (keyBuilder.length === 0) keyBuilder.append(key)
        else if (currentIndents == lastLineIndentCount) {
            //Replace the last part of the key with current key
            removeLastKey(keyBuilder)
            if (keyBuilder.length > 0) keyBuilder.append(".")
            keyBuilder.append(key)
        } else if (currentIndents > lastLineIndentCount)  //Append current key to the keyBuilder
            keyBuilder.append(".").append(key)
        else {
            val difference: Int = lastLineIndentCount - currentIndents
            for (i in 0..<difference + 1) removeLastKey(keyBuilder)
            if (keyBuilder.length > 0) keyBuilder.append(".")
            keyBuilder.append(key)
        }
        return currentIndents
    }

    private fun getPrefixSpaces(indents: Int): String {
        val builder: StringBuilder = StringBuilder()
        for (i in 0..<indents) builder.append("  ")
        return builder.toString()
    }

    private fun appendPrefixSpaces(builder: StringBuilder, indents: Int) {
        builder.append(getPrefixSpaces(indents))
    }
}
