package top.brmc.devlib

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileFilter
import java.io.FileInputStream
import java.io.FileWriter
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.net.URL
import java.net.URLConnection
import java.nio.channels.ClosedByInterruptException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.ArrayList
import java.util.Arrays
import java.util.Enumeration
import java.util.jar.JarEntry
import java.util.jar.JarFile
import java.util.stream.Collectors
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain

/**
 * 管理文件的工具类。
 */
object FileUtil {
    /**
     * 返回给定路径的文件名，剥离
     * 任何扩展名和文件夹。
     *
     * 例如：classes/Archer.yml 只返回 Archer
     *
     * @param file
     * @return
     */
    @JvmStatic
    fun getFileName(file: File): String {
        return getFileName(file.getName())
    }

    /**
     * 返回给定路径的文件名，剥离
     * 任何扩展名和文件夹。
     *
     * 例如：classes/Archer.yml 只返回 Archer
     *
     * @param path
     * @return
     */
    @JvmStatic
    fun getFileName(path: String): String {
        var path: String = path
        Valid.checkBoolean(path != null && !path.isEmpty(), "The given path must not be empty!")
        var pos: Int = path.lastIndexOf("/")
        if (pos > 0) path = path.substring(pos + 1)
        pos = path.lastIndexOf(".")
        if (pos > 0) path = path.substring(0, pos)
        return path
    }

    // ----------------------------------------------------------------------------------------------------
    // Getting files
    // ----------------------------------------------------------------------------------------------------
    /**
     * 返回插件文件夹内给定路径的文件，若文件
     * 不存在则创建它
     *
     * @param path
     * @return
     */
    @JvmStatic
    fun getOrMakeFile(path: String): File {
        val file: File = getFile(path)
        return if (file.exists()) file else createIfNotExists(path)
    }

    /**
     * 检查文件是否存在，若不存在则创建新文件
     *
     * @param file
     * @return
     */
    @JvmStatic
    fun createIfNotExists(file: File): File {
        if (!file.exists()) try {
            file.createNewFile()
        } catch (t: Throwable) {
            Common.throwError(t, "Could not create new file \'" + file + "\' due to " + t)
        }
        return file
    }

    /**
     * 在插件文件夹中创建新文件，支持多级目录路径
     *
     * 例如：logs/admin/console.log 或 worlds/nether.yml 都是有效路径
     *
     * @param path
     * @return
     */
    @JvmStatic
    fun createIfNotExists(path: String): File {
        val datafolder: File = SimplePlugin.getData()
        val lastIndex: Int = path.lastIndexOf('/')
        val directory: File = File(datafolder, path.substring(0, if (lastIndex >= 0) lastIndex else 0))
        directory.mkdirs()
        val destination: File = File(datafolder, path)
        try {
            destination.createNewFile()
        } catch (ex: IOException) {
            Common.error(ex, "Failed to create a new file " + path)
        }
        return destination
    }

    /**
     * 返回插件文件夹中某路径的文件，文件可能不存在
     *
     * @param path
     * @return
     */
    @JvmStatic
    fun getFile(path: String): File {
        return File(SimplePlugin.getData(), path)
    }

    /**
     * 返回插件目录中给定路径下以给定扩展名结尾的所有文件
     *
     * @param directory 插件文件夹内的目录
     * @param extension 扩展名，若缺少点号会自动补上
     * @return
     */
    @JvmStatic
    fun getFiles(directory: String, extension: String): Array<File> {
        var extension: String = extension
        if (directory == null) {
            throw NullPointerException("directory is marked non-null but is null")
        }
        if (extension == null) {
            throw NullPointerException("extension is marked non-null but is null")
        }
        // Remove initial dot, if any
        if (extension.startsWith(".")) extension = extension.substring(1)
        val dataFolder: File = File(SimplePlugin.getData(), directory)
        if (!dataFolder.exists()) dataFolder.mkdirs()
        val finalExtension: String = extension
        return dataFolder.listFiles(FileFilter { file ->
            !file.isDirectory() && file.getName().endsWith("." + finalExtension)
        } as FileFilter)
    }

    // ----------------------------------------------------------------------------------------------------
    // Reading
    // ----------------------------------------------------------------------------------------------------
    /**
     * 返回给定 URL 的所有行，先用伪造的 UA 打开连接
     *
     * @param url
     * @return
     * @throws IOException
     */
    @Throws(IOException::class)
    @JvmStatic
    fun readLines(url: URL): MutableList<String> {
        val connection: URLConnection = url.openConnection()
        // Set a random user agent to prevent most webhostings from rejecting with 403
        connection.setRequestProperty(
            "User-Agent",
            "Mozilla/5.0 (Windows; U; Windows NT 5.1; en-US; rv:1.7) Gecko/20040803 Firefox/0.9.3"
        )
        connection.setConnectTimeout(6000)
        connection.setReadTimeout(6000)
        connection.setDoOutput(true)
        return readLines(connection)
    }

    /**
     * 返回给定连接的所有行
     *
     * @param connection
     * @return
     */
    @JvmStatic
    fun readLines(connection: URLConnection): MutableList<String> {
        val lines: MutableList<String> = ArrayList()
        try {
            BufferedReader(InputStreamReader(connection.getInputStream())).use { reader ->
                var inputLine: String
                while ((reader.readLine().also { inputLine = it }) != null) lines.add(inputLine)
            }
        } catch (ex: IOException) {
            Remain.sneaky(ex)
        }
        return lines
    }

    /**
     * 返回插件文件夹中某路径文件的所有行，文件必须存在。
     *
     * @param fileName
     * @return
     */
    @JvmStatic
    fun readLines(fileName: String): MutableList<String> {
        return readLines(getFile(fileName))
    }

    /**
     * 返回文件中的所有行，若文件不存在则失败
     *
     * @param file
     * @return
     */
    @JvmStatic
    fun readLines(file: File): MutableList<String> {
        if (file == null) {
            throw NullPointerException("file is marked non-null but is null")
        }
        Valid.checkBoolean(file.exists(), "File: " + file + " does not exists!")
        // Older method, missing libraries
        try {
            BufferedReader(InputStreamReader(FileInputStream(file), StandardCharsets.UTF_8)).use { br ->
                val lines: MutableList<String> = ArrayList()
                var line: String
                while ((br.readLine().also { line = it }) != null) lines.add(line)
                return lines
            }
        } catch (ee: IOException) {
            throw FoException(ee, "Could not read lines from " + file.getName())
        }
    }

    // ----------------------------------------------------------------------------------------------------
    // Writing
    // ----------------------------------------------------------------------------------------------------
    /**
     * 向文件写入一行
     *
     * 行的格式如下：[date] msg
     *
     * @param to
     * @param message
     */
    @JvmStatic
    fun writeFormatted(to: String, message: String) {
        writeFormatted(to, null, message)
    }

    /**
     * 向文件写入一行，可带前缀，前缀可为 null。
     *
     * 行的格式如下：[date] prefix msg
     *
     * @param to      插件文件夹内文件的路径
     * @param prefix  可选前缀，可为 null
     * @param message 行内容，按 \n 分割
     */
    @JvmStatic
    fun writeFormatted(to: String, prefix: String?, message: String) {
        var message: String = message
        message = Common.stripColors(message).trim()
        if (!message.equals("none", ignoreCase = true) && !message.isEmpty()) for (line in message.split("\n")) if (!line.isEmpty()) write(
            to,
            "[" + TimeUtil.getFormattedDate() + "] " + (if (prefix != null) prefix.toString() + ": " else "") + line
        )
    }

    /**
     * 向插件目录中的文件路径写入多行，
     * 若文件不存在则创建，在末尾追加行
     *
     * @param to
     * @param lines
     */
    @JvmStatic
    fun write(to: String, vararg lines: String) {
        write(to, Arrays.asList(*lines))
    }

    /**
     * 向文件写入多行，若文件不存在则创建，在末尾追加行
     *
     * @param to
     * @param lines
     */
    @JvmStatic
    fun write(to: File, vararg lines: String) {
        write(createIfNotExists(to), Arrays.asList(*lines), StandardOpenOption.APPEND)
    }

    /**
     * 向插件目录中的文件路径写入多行，
     * 若文件不存在则创建，在末尾追加行
     *
     * @param to
     * @param lines
     */
    @JvmStatic
    fun write(to: String, lines: MutableCollection<String>) {
        write(getOrMakeFile(to), lines, StandardOpenOption.APPEND)
    }

    /**
     * 将给定行写入文件
     *
     * @param to
     * @param lines
     * @param options
     */
    @JvmStatic
    fun write(to: File, lines: MutableCollection<String>, vararg options: StandardOpenOption) {
        try {
            val path: Path = Paths.get(to.toURI())
            try {
                if (!to.exists()) createIfNotExists(to)
                Files.write(path, lines, StandardCharsets.UTF_8, *options)
            } catch (ex: ClosedByInterruptException) {
                try {
                    BufferedWriter(FileWriter(to, true)).use { bw ->
                        for (line in lines) bw.append(System.lineSeparator() + line)
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
        } catch (ex: Exception) {
            // do not throw our exception since it would cause an infinite loop if there is a problem due to error writing
            Common.error(ex, "Failed to write to " + to)
        }
    }

    // ----------------------------------------------------------------------------------------------------
    // Extracting from our plugin .jar file
    // ----------------------------------------------------------------------------------------------------
    /**
     * 将文件从插件 jar 包复制到目标位置。
     * 若文件已存在则不做任何操作。
     *
     * @param path 插件内文件的路径
     * @return 提取出的文件
     */
    @JvmStatic
    fun extract(path: String): File {
        return extract(path, path)
    }

    /**
     * 将文件从插件 jar 包复制到目标位置 - 可自定义目标文件
     * 名。
     *
     * @param from     插件内文件的路径
     * @param to       文件将被复制到的目标路径，位于插件
     * 文件夹内
     * @return 提取出的文件
     */
    @JvmStatic
    fun extract(from: String, to: String): File {
        var file: File = File(SimplePlugin.getData(), to)
        val lines: MutableList<String> = getInternalFileContent(from)
            ?: throw FoException("Inbuilt " + file.getAbsolutePath() + " not found! Did you reload?")
        if (file.exists()) return file
        file = createIfNotExists(to)
        try {
            val fileName: String = getFileName(file)
            // Replace variables in lines
            for (i in 0..<lines.size) lines.set(i, replaceVariables(lines.get(i), fileName))
            Files.write(file.toPath(), lines, StandardCharsets.UTF_8, StandardOpenOption.TRUNCATE_EXISTING)
        } catch (ex: IOException) {
            Common.error(ex, "Failed to extract " + from + " to " + to, "Error: %error")
        }
        return file
    }

    /**
     * 与 [extract] 类似，但用于
     * 图片等非文本文件类型。
     *
     * @param path
     * @return
     */
    @JvmStatic
    fun extractRaw(path: String): File {
        var file: File = File(SimplePlugin.getData(), path)
        try {
            JarFile(SimplePlugin.getSource()).use { jarFile ->
                val it: Enumeration<JarEntry> = jarFile.entries()
                while (it.hasMoreElements()) {
                    val entry: JarEntry = it.nextElement()
                    if (entry.toString().equals(path)) {
                        val `is`: InputStream = jarFile.getInputStream(entry)
                        if (file.exists()) return file
                        file = createIfNotExists(path)
                        try {
                            Files.copy(`is`, file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                        } catch (ex: IOException) {
                            Common.error(ex, "Failed to extract " + path, "Error: %error")
                        }
                        return file
                    }
                }
            }
        } catch (ex: Throwable) {
            ex.printStackTrace()
        }
        throw FoException("Inbuilt file not found: " + path)
    }

    /*
	 * A helper method to replace variables in files we are extracting.
	 *
	 * Saves us time so that we can distribute the same file across multiple
	 * plugins each having its own unique plugin name and file name.
	 */
    private fun replaceVariables(line: String, fileName: String): String {
        return line.replace("{plugin_name}", SimplePlugin.getNamed())
            .replace("{plugin_name_lower}", SimplePlugin.getNamed().lowercase()).replace("{file}", fileName)
            .replace("{file_lowercase}", fileName)
    }

    /**
     * 将文件夹及其所有内容从 JAR 文件提取到
     * 插件文件夹中的给定路径
     *
     * @param folder      插件 JAR 文件中的源文件夹
     * @param destination 插件文件夹中的目标文件夹名
     */
    @JvmStatic
    fun extractFolderFromJar(folder: String, destination: String) {
        Valid.checkBoolean(folder.endsWith("/"), "Folder must end with \'/\'! Given: " + folder)
        Valid.checkBoolean(!folder.startsWith("/"), "Folder must not start with \'/\'! Given: " + folder)
        if (getFile(folder).exists()) return
        try {
            JarFile(SimplePlugin.getSource()).use { jarFile ->
                val it: Enumeration<JarEntry> = jarFile.entries()
                while (it.hasMoreElements()) {
                    val jarEntry: JarEntry = it.nextElement()
                    val entryName: String = jarEntry.getName()
                    // Copy each individual file manually
                    if (entryName.startsWith(folder) && !entryName.equals(folder)) extract(
                        entryName
                    )
                }
            }
        } catch (t: Throwable) {
            Common.throwError(t, "Failed to copy folder " + folder + " to " + destination)
        }
    }

    /**
     * 返回插件 jar 包内的内部资源
     *
     * @param path
     * @return 内部文件的内容
     */
    @JvmStatic
    fun getInternalFileContent(path: String): MutableList<String>? {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        try {
            JarFile(SimplePlugin.getSource()).use { jarFile ->
                val it: Enumeration<JarEntry> = jarFile.entries()
                while (it.hasMoreElements()) {
                    val entry: JarEntry = it.nextElement()
                    if (entry.toString().equals(path)) {
                        val `is`: InputStream = jarFile.getInputStream(entry)
                        val reader: BufferedReader = BufferedReader(InputStreamReader(`is`, StandardCharsets.UTF_8))
                        val lines: MutableList<String> = reader.lines().collect(Collectors.toList())
                        reader.close()
                        return lines
                    }
                }
            }
        } catch (ex: Throwable) {
            ex.printStackTrace()
        }
        return null
    }

    /**
     * 删除给定文件及所有子文件夹
     *
     * @param file
     */
    @JvmStatic
    fun deleteRecursivelly(file: File) {
        if (file.isDirectory()) for (subfolder in file.listFiles()) deleteRecursivelly(
            subfolder
        )
        if (file.exists()) Valid.checkBoolean(file.delete(), "Failed to delete file: " + file)
    }

    /**
     * 从给定源目录（插件文件夹内）创建 ZIP 压缩包到给定完整路径（插件文件夹内），
     * 请不要指定任何扩展名，只写目录和文件名
     *
     * @param sourceDirectory
     * @param to
     * @throws IOException
     */
    @Throws(IOException::class)
    @JvmStatic
    fun zip(sourceDirectory: String, to: String) {
        val parent: File = SimplePlugin.getData().getParentFile().getParentFile()
        val toFile: File = File(parent, to.toString() + ".zip")
        if (toFile.exists()) Valid.checkBoolean(toFile.delete(), "Failed to delete old file " + toFile)
        val pathTo: Path = Files.createFile(Paths.get(toFile.toURI()))
        ZipOutputStream(Files.newOutputStream(pathTo)).use { zs ->
            val pathFrom: Path = Paths.get(File(parent, sourceDirectory).toURI())
            Files.walk(pathFrom).filter({ path -> !Files.isDirectory(path) }).forEach({ path ->
                val zipEntry: ZipEntry = ZipEntry(pathFrom.relativize(path).toString())
                try {
                    zs.putNextEntry(zipEntry)
                    Files.copy(path, zs)
                    zs.closeEntry()
                } catch (ex: IOException) {
                    ex.printStackTrace()
                }
            })
        }
    }
}
