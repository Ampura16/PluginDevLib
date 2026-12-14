package top.brmc.devlib

import java.io.File
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.ArrayList
import java.util.Arrays
import java.util.Enumeration
import java.util.HashMap
import java.util.TreeSet
import java.util.concurrent.ConcurrentHashMap
import java.util.jar.JarEntry
import java.util.jar.JarFile
import org.bukkit.ChatColor
import org.bukkit.Material
import org.bukkit.entity.EntityType
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason
import org.bukkit.event.entity.EntityDamageEvent.DamageCause
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain
import org.bukkit.block.Biome

/**
 * 各种反射方法的工具类
 */
object ReflectionUtil {
    /**
     * NMS 的完整包名
     */
    @JvmField
    val NMS: String = "net.minecraft.server"

    /**
     * Craftbukkit 的包名
     */
    @JvmField
    val CRAFTBUKKIT: String = "org.bukkit.craftbukkit"

    /**
     * 优雅失败的兼容枚举类，以便
     * 插件在那些类型不存在的旧 MC 版本上也能加载，
     * 即使它们出现在插件默认配置文件中
     */
    private val legacyEnumTypes: MutableMap<Class<*>, MutableMap<String, V>>

    /**
     * 反射使用简单缓存以获得最快性能
     */
    private val classCache: MutableMap<String, Class<*>> = ConcurrentHashMap()
    private val reflectionDataCache: MutableMap<Class<*>, ReflectionData<*>> =
        ConcurrentHashMap()
    private val methodCache: MutableMap<Class<*>, Array<Method>> = ConcurrentHashMap()
    private val classNameGuard: MutableCollection<String> = ConcurrentHashMap.newKeySet()

    /**
     * 将原生 `Class` 映射到对应的包装 `Class`。
     */
    private val primitiveWrapperMap: MutableMap<Class<*>, Class<*>> = HashMap()

    /**
     * 将包装 `Class` 映射到对应的原生类型。
     */
    private val wrapperPrimitiveMap: MutableMap<Class<*>, Class<*>> = HashMap()

    /**
     * 为旧 MC 版本自动查找类（例如 oldName 填 EntityPlayer，
     * 我们会自动找到正确的 NMS 导入）；若使用 MC 1.17+ 则填写
     * 完整类路径，例如 net.minecraft.server.level.EntityPlayer，我们会改用它。
     *
     * @param oldName
     * @param fullName1_17
     * @return
     */
    @JvmStatic
    fun getNMSClass(oldName: String, fullName1_17: String): Class<*> {
        return if (MinecraftVersion.atLeast(V.v1_17)) lookupClass<Any>(
            fullName1_17
        ) else getNMSClass(oldName)
    }

    /**
     * 在 net.minecraft.server 包中查找类，自动添加
     * 版本
     *
     * @param name
     * @return
     */
    @Deprecated(
        """Minecraft 1.17+ 的路径名不同，
	              请改用 {@link #getNMSClass(String, String)}
	 
	  """
    )
    @JvmStatic
    fun getNMSClass(name: String): Class<*> {
        var version: String = Remain.getNmsVersion()
        if (!version.isEmpty()) version += "."
        return lookupClass<Any>(NMS.toString() + "." + version + name)
    }

    /**
     * 在 org.bukkit.craftbukkit 包中查找类，自动添加
     * 版本
     *
     * @param name
     * @return
     */
    @JvmStatic
    fun getOBCClass(name: String): Class<*> {
        var version: String = Remain.getNmsVersion()
        if (!version.isEmpty()) version += "."
        return lookupClass<Any>(CRAFTBUKKIT.toString() + "." + version + name)
    }

    /**
     * 返回给定 NMS 类名（如 EntityZombie）的构造器
     *
     * @param nmsClassPath
     * @param params
     * @return
     */
    @JvmStatic
    fun getConstructorNMS(nmsClassPath: String, vararg params: Class<*>): Constructor<*> {
        if (nmsClassPath == null) {
            throw NullPointerException("nmsClassPath is marked non-null but is null")
        }
        return getConstructor(
            getNMSClass(
                nmsClassPath
            ), *params
        )
    }

    /**
     * 返回给定全限定类路径的构造器，例如
     * top.brmc.boss.BossPlugin
     *
     * @param classPath
     * @param params
     * @return
     */
    @JvmStatic
    fun getConstructor(classPath: String, vararg params: Class<*>): Constructor<*> {
        if (classPath == null) {
            throw NullPointerException("classPath is marked non-null but is null")
        }
        val clazz: Class<*> = lookupClass<Any>(classPath)
        return getConstructor(clazz, *params)
    }

    /**
     * 返回给定类的构造器
     *
     * @param T
     * @param clazz
     * @param params
     * @return
     */
    @JvmStatic
    fun <T> getConstructor(clazz: Class<T>, vararg params: Class<*>): Constructor<T> {
        if (clazz == null) {
            throw NullPointerException("clazz is marked non-null but is null")
        }
        try {
            if (reflectionDataCache.containsKey(clazz)) return reflectionDataCache.get(
                clazz
            )!!.getConstructor(*params) as Constructor<T>
            var constructor: Constructor<T>
            try {
                constructor = clazz.getConstructor(*params)
            } catch (err: NoSuchMethodException) {
                constructor = clazz.getDeclaredConstructor(*params)
            }
            constructor.setAccessible(true)
            return constructor
        } catch (ex: ReflectiveOperationException) {
            throw FoException(ex, "Could not get constructor of " + clazz + " with parameters " + Common.join(params))
        }
    }

    /**
     * 获取字段内容
     *
     * @param T
     * @param instance
     * @param field
     * @return
     */
    @JvmStatic
    fun <T> getFieldContent(instance: Any, field: String): T {
        return getFieldContent<T>(instance.javaClass, field, instance)
    }

    /**
     * 获取字段内容
     *
     * @param T
     * @param clazz
     * @param field
     * @param instance
     * @return
     */
    @JvmStatic
    fun <T> getFieldContent(clazz: Class<*>, field: String, instance: Any?): T {
        var clazz: Class<*> = clazz
        val originalClassName: String = clazz.getName()
        do  // note: getDeclaredFields() fails if any of the fields are classes that cannot be loaded
            for (f in clazz.getDeclaredFields()) if (f.getName()
                    .equals(field)
            ) return getFieldContent(f, instance) as T
        while (!(clazz.getSuperclass().also { clazz = it }).isAssignableFrom(Any::class.java))
        throw ReflectionException("No such field " + field + " in " + originalClassName + " or its superclasses")
    }

    /**
     * 获取字段内容
     *
     * @param field
     * @param instance
     * @return
     */
    @JvmStatic
    fun getFieldContent(field: Field, instance: Any?): Any {
        try {
            field.setAccessible(true)
            return field.get(instance)
        } catch (e: ReflectiveOperationException) {
            throw ReflectionException(
                "Could not get field " + field.getName() + " in instance " + (if (instance != null) instance else field).javaClass
                    .getSimpleName()
            )
        }
    }

    /**
     * 获取类及其所有超类的字段
     *
     * @param clazz
     * @return
     */
    @JvmStatic
    fun getAllFields(clazz: Class<*>): Array<Field> {
        var clazz: Class<*> = clazz
        if (clazz == null) {
            throw NullPointerException("clazz is marked non-null but is null")
        }
        val list: MutableList<Field> = ArrayList()
        try {
            do list.addAll(Arrays.asList(*clazz.getDeclaredFields()))
            while (!(clazz.getSuperclass().also { clazz = it }).isAssignableFrom(Any::class.java))
        } catch (ex: NullPointerException) {
        }
        // Pass through - such as interfaces or object itself throw this
        return list.toTypedArray()
    }

    /**
     * 按名称获取类中的声明字段
     *
     * @param clazz
     * @param fieldName
     * @return
     */
    @JvmStatic
    fun getDeclaredField(clazz: Class<*>, fieldName: String): Field {
        try {
            if (reflectionDataCache.containsKey(clazz)) return reflectionDataCache.get(
                clazz
            )!!.getDeclaredField(fieldName)
            val field: Field = clazz.getDeclaredField(fieldName)
            field.setAccessible(true)
            return field
        } catch (ex: ReflectiveOperationException) {
            Remain.sneaky(ex)
        }
        throw ReflectionException("Could not find field " + fieldName + " in " + clazz)
    }

    /**
     * 将声明字段设为给定值
     *
     * @param instance
     * @param fieldName
     * @param fieldValue
     */
    @JvmStatic
    fun setDeclaredField(instance: Any, fieldName: String, fieldValue: Any) {
        if (instance == null) {
            throw NullPointerException("instance is marked non-null but is null")
        }
        val field: Field = getDeclaredField(instance.javaClass, fieldName)
        try {
            field.set(instance, fieldValue)
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }
    }

    /**
     * 获取静态字段内容的便捷方法。
     *
     * @param T
     * @param clazz
     * @param field
     * @return
     */
    @JvmStatic
    fun <T> getStaticFieldContent(clazz: Class<*>, field: String): T {
        if (clazz == null) {
            throw NullPointerException("clazz is marked non-null but is null")
        }
        return getFieldContent<T>(clazz, field, null)
    }

    /**
     * 将静态字段设为给定值
     *
     * @param clazz
     * @param fieldName
     * @param fieldValue
     */
    @JvmStatic
    fun setStaticField(clazz: Class<*>, fieldName: String, fieldValue: Any) {
        if (clazz == null) {
            throw NullPointerException("clazz is marked non-null but is null")
        }
        try {
            val field: Field = getDeclaredField(clazz, fieldName)
            field.set(null, fieldValue)
        } catch (t: Throwable) {
            throw FoException(t, "Could not set " + fieldName + " in " + clazz + " to " + fieldValue)
        }
    }

    /**
     * 获取类方法
     *
     * @param clazz
     * @param methodName
     * @param args
     * @return
     */
    @JvmStatic
    fun getMethod(clazz: Class<*>, methodName: String, vararg args: Class<*>): Method? {
        try {
            val method: Method = clazz.getMethod(methodName, *args)
            method.setAccessible(true)
            return method
        } catch (e: NoSuchMethodException) {
        }
        val methods: Array<Method> =
            methodCache.computeIfAbsent(clazz, { k -> clazz.getMethods() })
        for (method in methods) if (method.getName()
                .equals(methodName) && isClassListEqual(args, method.getParameterTypes())
        ) {
            method.setAccessible(true)
            return method
        }
        return null
    }

    // Compares class lists
    private fun isClassListEqual(first: Array<out Class<*>>, second: Array<out Class<*>>): Boolean {
        if (first.size != second.size) return false
        for (i in first.indices) if (first[i] !== second[i]) return false
        return true
    }

    /**
     * 获取类方法
     *
     * @param clazz
     * @param methodName
     * @return
     */
    @JvmStatic
    fun getMethod(clazz: Class<*>, methodName: String): Method? {
        for (method in clazz.getMethods()) if (method.getName()
                .equals(methodName) && method.getParameterCount() === 0
        ) {
            method.setAccessible(true)
            return method
        }
        for (method in clazz.getDeclaredMethods()) if (method.getName()
                .equals(methodName) && method.getParameterCount() === 0
        ) {
            method.setAccessible(true)
            return method
        }
        return null
    }

    /**
     * 获取声明的类方法
     *
     * @param clazz
     * @param methodName
     * @param args
     * @return
     */
    @JvmStatic
    fun getDeclaredMethod(clazz: Class<*>, methodName: String, vararg args: Class<*>): Method {
        var clazz: Class<*> = clazz
        val originalClass: Class<*> = clazz
        while (!clazz.equals(Any::class.java)) try {
            val method: Method = clazz.getDeclaredMethod(methodName, *args)
            method.setAccessible(true)
            return method
        } catch (ex: NoSuchMethodException) {
            clazz = clazz.getSuperclass()
        } catch (t: Throwable) {
            throw ReflectionException(
                t,
                "Error lookup up method " + methodName + " in class " + originalClass + " and her subclasses"
            )
        }
        throw ReflectionException(
            "Unable to find method " + methodName + (if (args != null) " with params " + Common.join(
                args
            ) else "") + " in class " + originalClass + " and her subclasses"
        )
    }

    /**
     * 调用静态方法
     *
     * @param T
     * @param clazz
     * @param methodName
     * @param params
     * @return
     */
    @JvmStatic
    fun <T> invokeStatic(clazz: Class<*>, methodName: String, vararg params: Any?): T {
        if (clazz == null) {
            throw NullPointerException("clazz is marked non-null but is null")
        }
        val method: Method? = getMethod(clazz, methodName)
        Valid.checkNotNull(method, "Method " + clazz + "." + methodName + "(" + Common.join(params.toList()) + ") not found!")
        return invokeStatic<T>(method!!, *params)
    }

    /**
     * 调用静态方法
     *
     * @param T
     * @param method
     * @param params
     * @return
     */
    @JvmStatic
    fun <T> invokeStatic(method: Method, vararg params: Any?): T {
        if (method == null) {
            throw NullPointerException("method is marked non-null but is null")
        }
        try {
            Valid.checkBoolean(
                Modifier.isStatic(method.getModifiers()),
                "Method " + method.getName() + " must be static to be invoked through invokeStatic with params: " + Common.join(
                    params.toList()
                )
            )
            return method.invoke(null, *params) as T
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException(
                ex,
                "Could not invoke static method " + method + " with params " + Common.join(
                    params.toList(),
                    ", "
                )
            )
        }
    }

    /**
     * 调用非静态方法
     *
     * @param T
     * @param methodName
     * @param instance
     * @param params
     * @return
     */
    @JvmStatic
    fun <T> invoke(methodName: String, instance: Any, vararg params: Any?): T {
        if (methodName == null) {
            throw NullPointerException("methodName is marked non-null but is null")
        }
        if (instance == null) {
            throw NullPointerException("instance is marked non-null but is null")
        }
        val args: MutableList<Class<*>> = ArrayList()
        for (param in params) args.add(param!!.javaClass)
        val method: Method? =
            getMethod(instance.javaClass, methodName, *args.toTypedArray())
        Valid.checkNotNull(
            method,
            "Unable to invoke " + methodName + "(" + Common.join(params.toList()) + ") because such method was not found in " + instance.javaClass
        )
        return invoke<T>(method!!, instance, *params)
    }

    /**
     * 调用非静态方法
     *
     * @param T
     * @param method
     * @param instance
     * @param params
     * @return
     */
    @JvmStatic
    fun <T> invoke(method: Method, instance: Any?, vararg params: Any?): T {
        Valid.checkNotNull(
            method,
            "Cannot invoke a null method for " + (if (instance == null) "static" else instance.javaClass
                .getSimpleName() + "") + " instance \'" + instance + "\' " + " with params " + Common.join(params.toList(), ", ")
        )
        try {
            return method.invoke(instance, *params) as T
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException(
                ex,
                "Could not invoke method " + method + " on instance " + instance + " with params " + Common.join(
                    params.toList(),
                    ", "
                )
            )
        }
    }

    /**
     * 按全路径名创建类的新实例
     *
     * @param T
     * @param classPath
     * @return
     */
    @JvmStatic
    fun <T> instantiate(classPath: String): T {
        val clazz: Class<T> = lookupClass<T>(classPath)
        return instantiate<T>(clazz)
    }

    /**
     * 创建类的新实例
     *
     * @param T
     * @param clazz
     * @return
     */
    @JvmStatic
    fun <T> instantiate(clazz: Class<T>): T {
        try {
            val constructor: Constructor<T>
            if (reflectionDataCache.containsKey(clazz)) constructor =
                (reflectionDataCache.get(clazz) as ReflectionData<T>).getDeclaredConstructor()
            else constructor = getConstructor(clazz)
            return constructor.newInstance()
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException(ex, "Could not make instance of: " + clazz)
        }
    }

    /**
     * 用参数创建给定 NMS 类的新实例，
     * 注意：不支持 Minecraft 1.17+
     *
     * @param T
     * @param nmsPath
     * @param params
     * @return
     */
    @JvmStatic
    fun <T> instantiateNMS(nmsPath: String, vararg params: Any?): T {
        return instantiate(
            getNMSClass(
                nmsPath
            ), *params
        ) as T
    }

    /**
     * 用参数创建类的新实例。
     *
     * @param T
     * @param clazz
     * @param params
     * @return
     */
    @JvmStatic
    fun <T> instantiate(clazz: Class<T>, vararg params: Any?): T {
        try {
            val classes: MutableList<Class<*>> = ArrayList()
            for (param in params) {
                Valid.checkNotNull(param, "Argument cannot be null when instatiating " + clazz)
                val paramClass: Class<*> = param!!.javaClass
                classes.add(if (paramClass.isPrimitive()) wrapperToPrimitive(paramClass)!! else paramClass)
            }
            val paramArr: Array<Class<*>> = classes.toTypedArray()
            val constructor: Constructor<T>
            if (reflectionDataCache.containsKey(clazz)) constructor =
                (reflectionDataCache.get(clazz) as ReflectionData<T>).getDeclaredConstructor(
                    *paramArr
                )
            else {
                classCache.put(clazz.getCanonicalName(), clazz)
                val data: ReflectionData<*> = reflectionDataCache.computeIfAbsent(
                    clazz,
                    { key: Class<*> -> ReflectionData<Any?>(key as Class<Any?>) })
                constructor = data.getDeclaredConstructor(*paramArr) as Constructor<T>
            }
            constructor.setAccessible(true)
            return constructor.newInstance(*params)
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException(ex, "Could not make instance of: " + clazz)
        }
    }

    /**
     * 尝试用给定构造器和参数创建新实例
     *
     * @param T
     * @param constructor
     * @param params
     * @return
     */
    @JvmStatic
    fun <T> instantiate(constructor: Constructor<T>, vararg params: Any?): T {
        try {
            constructor.setAccessible(true)
            return constructor.newInstance(*params)
        } catch (ex: ReflectiveOperationException) {
            throw FoException(
                ex,
                "Could not make new instance of " + constructor + " with params: " + Common.join(params.toList())
            )
        }
    }

    /**
     * 若给定绝对类路径可用则返回 true，
     * 可用于在旧 MC 版本上检查类，如 org.bukkit.entity.Phantom
     *
     * @param path
     * @return
     */
    @JvmStatic
    fun isClassAvailable(path: String): Boolean {
        try {
            if (classCache.containsKey(path)) return true
            Class.forName(path)
            return true
        } catch (t: Throwable) {
            return false
        }
    }

    /**
     * Class.forName 的包装
     *
     * @param T
     * @param path
     * @return
     */
    @JvmStatic
    fun <T> lookupClass(path: String): Class<T> {
        if (classCache.containsKey(path)) return classCache.get(
            path
        ) as Class<T>
        if (classNameGuard.contains(path)) {
            while (classNameGuard.contains(path)) {
                // Wait for other thread
            }
            return lookupClass<T>(path) // Re run method to see if the cached value now exists.
        }
        try {
            classNameGuard.add(path)
            val clazz: Class<*> = Class.forName(path)
            classCache.put(path, clazz)
            reflectionDataCache.computeIfAbsent(
                clazz,
                { key: Class<*> -> ReflectionData<Any?>(key as Class<Any?>) })
            return clazz as Class<T>
        } catch (ex: ClassNotFoundException) {
            throw ReflectionException("Could not find class: " + path)
        } finally {
            classNameGuard.remove(path)
        }
    }

    /**
     * 尝试按多个名称查找枚举，典型场景是
     * 多个 MC 版本中名称变了但枚举类没变。
     *
     * 注意：Material 类请使用我们专用的 CompMaterial，不要用本方法。
     *
     * @param T
     * @param enumClass
     * @param names
     * @return
     */
    @JvmStatic
    fun <T : Enum<T>> lookupLegacyEnum(enumClass: Class<T>, vararg names: String): T? {
        for (name in names) {
            val foundEnum: T? = lookupEnumSilent<T>(enumClass, name)
            if (foundEnum != null) return foundEnum
        }
        return null
    }

    /**
     * 尝试查找枚举，若未找到则抛出显示所有可用
     * 值的格式化错误
     *
     * 字段名会转大写，空格替换为下划线，甚至会
     * 加复数 S 以尝试检测正确的枚举
     *
     * 若已知给定类型只出现在新 MC 版本，我们可能返回 null
     * 而不是抛错。这是为了防止包含该枚举的默认配置
     * 在旧 MC 版本上加载时导致插件崩溃。
     *
     * @param E
     * @param enumType
     * @param name
     *
     * @return 该枚举，或带异常的错误，见上文
     */
    
    @JvmStatic
    fun <E> lookupEnum(enumType: Class<E>, name: String): E? {
        return lookupEnum<E>(
            enumType,
            name,
            enumType.getSimpleName() + " value \'" + name + "\' is not found on Minecraft " + MinecraftVersion.getFullVersion() + "! Available: {available}"
        )
    }

    /**
     * 尝试查找枚举，若未找到则抛出显示所有可用
     * 值的格式化错误。在 errMessage 中用 {available} 获取所有枚举值。
     *
     * 字段名会转大写，空格替换为下划线，甚至会
     * 加复数 S 以尝试检测正确的枚举
     *
     * 若已知给定类型只出现在新 MC 版本，我们可能返回 null
     * 而不是抛错。这是为了防止包含该枚举的默认配置
     * 在旧 MC 版本上加载时导致插件崩溃。
     *
     * @param E
     * @param enumType
     * @param name
     * @param errMessage
     *
     * @return 该枚举，或带异常的错误，见上文
     */
    @JvmStatic
    fun <E> lookupEnum(enumType: Class<E>, name: String, errMessage: String): E? {
        var name: String = name
        Valid.checkNotNull(enumType, "Type missing for " + name)
        Valid.checkNotNull(name, "Name missing for " + enumType)
        val rawName: String = name.uppercase().replace(" ", "_")
        // Some compatibility workaround for ChatControl, Boss, CoreArena and other plugins
        // having these values in their default config. This prevents
        // malfunction on plugin's first load, in case it is loaded on an older MC version.
        run {
            if (enumType === ChatColor::class.java && name.contains(ChatColor.COLOR_CHAR + "")) return ChatColor.getByChar(
                name.get(1)
            ) as E
            if (enumType === Biome::class.java) if (MinecraftVersion.atLeast(V.v1_13)) if (rawName.equals(
                    "ICE_MOUNTAINS", ignoreCase = true
                )
            ) name = "SNOWY_TAIGA"
            if (enumType === EntityType::class.java) {
                if ((MinecraftVersion.equals(V.v1_20) && MinecraftVersion.getSubversion() >= 5) || MinecraftVersion.newerThan(
                        V.v1_20
                    )
                ) {
                    if (rawName.equals("LIGHTNING")) name = "LIGHTNING_BOLT"
                    else if (rawName.equals("PRIMED_TNT")) name = "TNT"
                    else if (rawName.equals("FIREWORK")) name = "FIREWORK_ROCKET"
                    else if (rawName.equals("ENDER_CRYSTAL")) name = "END_CRYSTAL"
                } else {
                    if (rawName.equals("LIGHTNING_BOLT")) name = "LIGHTNING"
                    else if (rawName.equals("TNT")) name = "PRIMED_TNT"
                    else if (rawName.equals("FIREWORK_ROCKET")) name = "FIREWORK"
                    else if (rawName.equals("END_CRYSTAL")) name = "ENDER_CRYSTAL"
                }
                if (MinecraftVersion.atLeast(V.v1_16)) {
                    if (rawName.equals("PIG_ZOMBIE")) name = "ZOMBIFIED_PIGLIN"
                } else {
                    if (rawName.equals("ZOMBIFIED_PIGLIN")) name = "PIG_ZOMBIE"
                }
                if (MinecraftVersion.atLeast(V.v1_14)) if (rawName.equals("TIPPED_ARROW")) name = "ARROW"
                if (MinecraftVersion.olderThan(V.v1_16)) if (rawName.equals("ZOMBIFIED_PIGLIN")) name = "PIG_ZOMBIE"
                if (MinecraftVersion.olderThan(V.v1_9)) if (rawName.equals("TRIDENT")) name = "ARROW"
                else if (rawName.equals("DRAGON_FIREBALL")) name = "FIREBALL"
                if (MinecraftVersion.olderThan(V.v1_13)) if (rawName.equals("DROWNED")) name = "ZOMBIE"
                else if (rawName.equals("ZOMBIE_VILLAGER")) name = "ZOMBIE"
            }
            if (enumType === DamageCause::class.java) {
                if (MinecraftVersion.olderThan(V.v1_13)) if (rawName.equals("DRYOUT")) name = "CUSTOM"
                if (MinecraftVersion.olderThan(V.v1_11)) if (rawName.equals("ENTITY_SWEEP_ATTACK")) name =
                    "ENTITY_ATTACK"
                else if (rawName.equals("CRAMMING")) name = "CUSTOM"
                if (MinecraftVersion.olderThan(V.v1_9)) if (rawName.equals("FLY_INTO_WALL")) name = "SUFFOCATION"
                else if (rawName.equals("HOT_FLOOR")) name = "LAVA"
                if (rawName.equals("DRAGON_BREATH")) try {
                    DamageCause.valueOf("DRAGON_BREATH")
                } catch (t: Throwable) {
                    name = "ENTITY_ATTACK"
                }
            }
        }
        val oldName: String = name
        var result: E? = lookupEnumSilent<E>(enumType, name)
        // Try making the enum uppercased
        if (result == null) {
            name = name.uppercase()
            result = lookupEnumSilent<E>(enumType, name)
        }
        // Try replacing spaces with underscores
        if (result == null) {
            name = name.replace(" ", "_")
            result = lookupEnumSilent<E>(enumType, name)
        }
        // Try crunching all underscores (were spaces) all together
        if (result == null) result =
            lookupEnumSilent<E>(enumType, name.replace("_", ""))
        if (result == null) {
            // Return null for legacy types
            val legacyMap: MutableMap<String, V>? = legacyEnumTypes.get(enumType)
            if (legacyMap != null) {
                val since: V? = legacyMap.get(rawName)
                if (since != null && MinecraftVersion.olderThan(since)) return null
            }
            throw MissingEnumException(
                oldName,
                errMessage.replace("{available}", Common.join(enumType.getEnumConstants(), ", "))
            )
        }
        return result
    }

    /**
     * 不抛异常的 Enum.valueOf 包装
     *
     * @param E
     * @param enumClass
     * @param name
     * @return 该枚举，若不存在则为 null
     */
    @SuppressWarnings("rawtypes")
    @JvmStatic
    fun <E> lookupEnumSilent(enumClass: Class<E>, name: String): E? {
        try {
            if (enumClass === CompMaterial::class.java || enumClass === Material::class.java) {
                val material: CompMaterial? = CompMaterial.fromString(name)
                if (material != null) return if (enumClass === CompMaterial::class.java) material as E else material.getMaterial() as E
            }
            // Since we obfuscate our plugins, enum names are changed.
            // Therefore we look up a special fromKey method in some of our enums
            var hasKey: Boolean = false
            var method: Method? = null
            try {
                method = enumClass.getDeclaredMethod("fromKey", String::class.java)
                if (method != null && Modifier.isPublic(method.getModifiers()) && Modifier.isStatic(method.getModifiers())) hasKey = true
            } catch (t: Throwable) {
            }
            // Only invoke fromName from non-Bukkit API since this gives unexpected results
            if (method == null && !enumClass.getName().contains("org.bukkit")) try {
                method = enumClass.getDeclaredMethod("fromName", String::class.java)
                if (method != null && Modifier.isPublic(method.getModifiers()) && Modifier.isStatic(method.getModifiers())) hasKey = true
            } catch (t: Throwable) {
            }
            if (method == null) try {
                method = enumClass.getDeclaredMethod("valueOf", String::class.java)
                if (method != null && Modifier.isPublic(method.getModifiers()) && Modifier.isStatic(method.getModifiers())) hasKey = true
            } catch (t: NoSuchMethodException) {
            }
            if (hasKey) return method!!.invoke(null, name) as E
            if (enumClass.isEnum()) {
                val constants: Array<E>? = enumClass.getEnumConstants()
                if (constants != null) for (c in constants) if ((c as Enum<*>).name == name) return c
                throw IllegalArgumentException("No enum constant " + enumClass.canonicalName + "." + name)
            }
            return invokeStatic<E>(enumClass, "valueOf", name)
        } catch (ex: IllegalArgumentException) {
            return null
        } catch (ex: ReflectiveOperationException) {
            return null
        }
    }

    /**
     * 获取枚举名称，对枚举和接口类都有效。
     *
     * @param enumOrKeyed
     * @return
     */
    @JvmStatic
    fun getEnumName(enumOrKeyed: Any): String {
        return if (enumOrKeyed is Enum<*>) (enumOrKeyed as Enum<*>).name else invoke<String>(
            "name",
            enumOrKeyed
        )
    }

    /**
     * 获取枚举常量，对枚举和接口类都有效。
     *
     * @param T
     * @param enumOrKeyed
     * @return
     */
    @JvmStatic
    fun <T> getEnumValues(enumOrKeyed: Class<T>): Array<T> {
        return if (enumOrKeyed.isEnum()) enumOrKeyed.getEnumConstants()!! else invokeStatic<Array<T>>(
            enumOrKeyed,
            "values"
        )
    }

    /**
     * 获取调用本方法者的调用者堆栈方法，有助于
     * 调试
     *
     * @param skipMethods
     * @param count
     * @return
     */
    @JvmStatic
    fun getCallerMethods(skipMethods: Int, count: Int): String {
        val elements: Array<StackTraceElement> = Thread.currentThread().getStackTrace()
        val methods: StringBuilder = StringBuilder()
        var counted: Int = 0
        var i: Int = 2 + skipMethods
        while (i < elements.size && counted < count) {
            val el: StackTraceElement = elements[i]
            if (!el.getMethodName().equals("getCallerMethods") && el.getClassName().indexOf("java.lang.Thread") !== 0) {
                val clazz: Array<String> = el.getClassName().split(Regex("\\.")).toTypedArray()
                methods.append(clazz[if (clazz.size == 0) 0 else clazz.size - 1]).append("#").append(el.getLineNumber())
                    .append("-").append(el.getMethodName()).append("()").append(if (i + 1 == elements.size) "" else ".")
                counted++
            }
            i++
        }
        return methods.toString()
    }

    // ------------------------------------------------------------------------------------------
    // JavaPlugin related methods
    // ------------------------------------------------------------------------------------------
    /**
     * 返回插件中继承给定类的有序类集合
     *
     * @param plugin
     * @return
     */
    @JvmStatic
    fun getClasses(plugin: Plugin): MutableList<Class<*>> {
        val found: MutableList<Class<*>> = ArrayList()
        found.addAll(getClasses<Any>(plugin, null))
        return found
    }

    /**
     * 获取 Java 插件中的所有类
     *
     * @param T
     * @param plugin
     * @param extendingClass
     * @return
     */
    @JvmStatic
    fun <T> getClasses(plugin: Plugin, extendingClass: Class<T>?): TreeSet<Class<T>> {
        try {
            Valid.checkNotNull(plugin, "Plugin is null!")
            Valid.checkBoolean(
                JavaPlugin::class.java.isAssignableFrom(plugin.javaClass),
                "Plugin must be a JavaPlugin"
            )
            // Get the plugin .jar
            val getFileMethod: Method = JavaPlugin::class.java.getDeclaredMethod("getFile")
            getFileMethod.setAccessible(true)
            val pluginFile: File = getFileMethod.invoke(plugin) as File
            val classes: TreeSet<Class<T>> = TreeSet(compareBy { it.toString() })
            JarFile(pluginFile).use { jarFile ->
                val entries: Enumeration<JarEntry> = jarFile.entries()
                while (entries.hasMoreElements()) {
                    var name: String = entries.nextElement().getName()
                    if (name.endsWith(".class")) {
                        name = name.replaceFirst("\\.class", "").replace("/", ".")
                        var clazz: Class<*>? = null
                        try {
                            val loaded: Class<*> = Class.forName(name, false, SimplePlugin::class.java.getClassLoader())
                            clazz = loaded
                            if (extendingClass == null || (extendingClass.isAssignableFrom(loaded) && loaded !== extendingClass)) classes.add(
                                loaded as Class<T>
                            )
                        } catch (throwable: Throwable) {
                            if (extendingClass != null && (clazz != null && extendingClass.isAssignableFrom(clazz)) && clazz !== extendingClass) Common.log(
                                "Unable to load class \'" + name + "\' due to error: " + throwable
                            )
                            continue
                        }
                    }
                }
            }
            return classes
        } catch (`$ex`: Throwable) {
            throw `$ex`
        }
    }

    // ------------------------------------------------------------------------------------------
    // Misc
    // ------------------------------------------------------------------------------------------
    /**
     * 将指定包装类转换为对应的原生
     * 类。
     *
     * 本方法是 `primitiveToWrapper()` 的对应方法。
     * 若传入的类是原生类型的包装类，则返回
     * 该原生类型（例如 `Integer.class` 对应 `Integer.TYPE`）。
     * 对于其他类，或参数为 **null** 时，返回
     * **null**。
     *
     * @param cls 要转换的类，可为 **null**
     * @return 若 `cls` 是包装类则返回对应的原生类型，
     * 否则返回 **null**
     *
     * @author Apache Commons ClassUtils
     */
    @JvmStatic
    fun wrapperToPrimitive(cls: Class<*>): Class<*>? {
        return wrapperPrimitiveMap.get(cls)
    }

    init {
        val legacyEnums: MutableMap<Class<*>, MutableMap<String, V>> = HashMap()
        val entities: MutableMap<String, V> = HashMap()
        entities.put("TIPPED_ARROW", V.v1_9)
        entities.put("SPECTRAL_ARROW", V.v1_9)
        entities.put("SHULKER_BULLET", V.v1_9)
        entities.put("DRAGON_FIREBALL", V.v1_9)
        entities.put("SHULKER", V.v1_9)
        entities.put("AREA_EFFECT_CLOUD", V.v1_9)
        entities.put("LINGERING_POTION", V.v1_9)
        entities.put("POLAR_BEAR", V.v1_10)
        entities.put("HUSK", V.v1_10)
        entities.put("ELDER_GUARDIAN", V.v1_11)
        entities.put("WITHER_SKELETON", V.v1_11)
        entities.put("STRAY", V.v1_11)
        entities.put("DONKEY", V.v1_11)
        entities.put("MULE", V.v1_11)
        entities.put("EVOKER_FANGS", V.v1_11)
        entities.put("EVOKER", V.v1_11)
        entities.put("VEX", V.v1_11)
        entities.put("VINDICATOR", V.v1_11)
        entities.put("ILLUSIONER", V.v1_12)
        entities.put("PARROT", V.v1_12)
        entities.put("TURTLE", V.v1_13)
        entities.put("PHANTOM", V.v1_13)
        entities.put("TRIDENT", V.v1_13)
        entities.put("COD", V.v1_13)
        entities.put("SALMON", V.v1_13)
        entities.put("PUFFERFISH", V.v1_13)
        entities.put("TROPICAL_FISH", V.v1_13)
        entities.put("DROWNED", V.v1_13)
        entities.put("DOLPHIN", V.v1_13)
        entities.put("CAT", V.v1_14)
        entities.put("PANDA", V.v1_14)
        entities.put("PILLAGER", V.v1_14)
        entities.put("RAVAGER", V.v1_14)
        entities.put("TRADER_LLAMA", V.v1_14)
        entities.put("WANDERING_TRADER", V.v1_14)
        entities.put("FOX", V.v1_14)
        entities.put("BEE", V.v1_15)
        entities.put("HOGLIN", V.v1_16)
        entities.put("PIGLIN", V.v1_16)
        entities.put("STRIDER", V.v1_16)
        entities.put("ZOGLIN", V.v1_16)
        entities.put("PIGLIN_BRUTE", V.v1_16)
        entities.put("AXOLOTL", V.v1_17)
        entities.put("GLOW_ITEM_FRAME", V.v1_17)
        entities.put("GLOW_SQUID", V.v1_17)
        entities.put("GOAT", V.v1_17)
        entities.put("MARKER", V.v1_17)
        legacyEnums.put(EntityType::class.java, entities)
        val spawnReasons: MutableMap<String, V> = HashMap()
        spawnReasons.put("DROWNED", V.v1_13)
        legacyEnums.put(SpawnReason::class.java, spawnReasons)
        legacyEnumTypes = legacyEnums
        // Load wrappers
        primitiveWrapperMap.put(java.lang.Boolean.TYPE, Boolean::class.java)
        primitiveWrapperMap.put(java.lang.Byte.TYPE, Byte::class.java)
        primitiveWrapperMap.put(Character.TYPE, Character::class.java)
        primitiveWrapperMap.put(java.lang.Short.TYPE, Short::class.java)
        primitiveWrapperMap.put(Integer.TYPE, Integer::class.java)
        primitiveWrapperMap.put(java.lang.Long.TYPE, Long::class.java)
        primitiveWrapperMap.put(java.lang.Double.TYPE, Double::class.java)
        primitiveWrapperMap.put(java.lang.Float.TYPE, Float::class.java)
        primitiveWrapperMap.put(java.lang.Void.TYPE, java.lang.Void.TYPE)
        for (primitiveClass in primitiveWrapperMap.keys) {
            val wrapperClass: Class<*>? = primitiveWrapperMap.get(primitiveClass)
            if (wrapperClass != null && !primitiveClass.equals(wrapperClass)) wrapperPrimitiveMap.put(
                wrapperClass,
                primitiveClass
            )
        }
    }

    /* ------------------------------------------------------------------------------- */ /* Classes */ /* ------------------------------------------------------------------------------- */
    private class ReflectionData<T>(clazz: Class<T>) {
        private val clazz: Class<T>

        //private final Map<String, Collection<Method>> methodCache = new ConcurrentHashMap<>();
        private val constructorCache: MutableMap<Int, Constructor<*>> = ConcurrentHashMap()
        private val fieldCache: MutableMap<String, Field> = ConcurrentHashMap()
        private val fieldGuard: MutableCollection<String> = ConcurrentHashMap.newKeySet()
        private val constructorGuard: MutableCollection<Int> = ConcurrentHashMap.newKeySet()

        init {
            this.clazz = clazz
        }

        fun cacheConstructor(constructor: Constructor<T>) {
            val classes: MutableList<Class<*>> = ArrayList()
            for (param in constructor.getParameterTypes()) {
                Valid.checkNotNull(param, "Argument cannot be null when instatiating " + this.clazz)
                classes.add(param)
            }
            this.constructorCache.put(Arrays.hashCode(classes.toTypedArray()), constructor)
        }

        @Throws(NoSuchMethodException::class)
        fun getDeclaredConstructor(vararg paramTypes: Class<*>): Constructor<T> {
            val hashCode: Int = Arrays.hashCode(paramTypes)
            if (this.constructorCache.containsKey(hashCode)) return this.constructorCache.get(hashCode) as Constructor<T>
            if (this.constructorGuard.contains(hashCode)) {
                while (this.constructorGuard.contains(hashCode)) {
                } // Wait for other thread;

                return this.getDeclaredConstructor(*paramTypes)
            }
            this.constructorGuard.add(hashCode)
            try {
                val constructor: Constructor<T> = this.clazz.getDeclaredConstructor(*paramTypes)
                this.cacheConstructor(constructor)
                return constructor
            } finally {
                this.constructorGuard.remove(hashCode)
            }
        }

        @Throws(NoSuchMethodException::class)
        fun getConstructor(vararg paramTypes: Class<*>): Constructor<T> {
            val hashCode: Int = Arrays.hashCode(paramTypes)
            if (this.constructorCache.containsKey(hashCode)) return this.constructorCache.get(hashCode) as Constructor<T>
            if (this.constructorGuard.contains(hashCode)) {
                while (this.constructorGuard.contains(hashCode)) {
                    // Wait for other thread;
                }
                return this.getConstructor(*paramTypes)
            }
            this.constructorGuard.add(hashCode)
            try {
                val constructor: Constructor<T> = this.clazz.getConstructor(*paramTypes)
                this.cacheConstructor(constructor)
                return constructor
            } finally {
                this.constructorGuard.remove(hashCode)
            }
        }

        /*public void cacheMethod(final Method method) {
			methodCache.computeIfAbsent(method.getName(), unused -> ConcurrentHashMap.newKeySet()).add(method);
		}*/
        /*public Method getDeclaredMethod(final String name, final Class<?>... paramTypes) throws NoSuchMethodException {
			if (methodCache.containsKey(name)) {
				final Collection<Method> methods = methodCache.get(name);
		
				for (final Method method : methods)
					if (Arrays.equals(paramTypes, method.getParameterTypes()))
						return method;
			}
		
			final Method method = clazz.getDeclaredMethod(name, paramTypes);
		
			cacheMethod(method);
		
			return method;
		}*/
        fun cacheField(field: Field) {
            this.fieldCache.put(field.getName(), field)
        }

        @Throws(NoSuchFieldException::class)
        fun getDeclaredField(name: String): Field {
            if (this.fieldCache.containsKey(name)) return this.fieldCache.get(name)!!
            if (this.fieldGuard.contains(name)) {
                while (this.fieldGuard.contains(name)) {
                }
                return this.getDeclaredField(name)
            }
            this.fieldGuard.add(name)
            try {
                val field: Field = this.clazz.getDeclaredField(name)
                this.cacheField(field)
                return field
            } finally {
                this.fieldGuard.remove(name)
            }
        }
    }


    /**
     * 代表反射操作期间的异常
     */
    class ReflectionException : RuntimeException {
        constructor(message: String) : super(message)

        constructor(ex: Throwable, message: String) : super(message, ex)

        companion object {
            private const val serialVersionUID: Long = 1L
        }
    }


    /**
     * 代表从 [lookupEnum] 和
     * [lookupEnum] 方法获取枚举失败
     */
    class MissingEnumException : RuntimeException {
        private val enumName: String

        constructor(enumName: String, msg: String) : super(msg) {
            this.enumName = enumName
        }

        constructor(enumName: String, msg: String, ex: Exception) : super(msg, ex) {
            this.enumName = enumName
        }

        fun getEnumName(): String {
            return this.enumName
        }

        companion object {
            private const val serialVersionUID: Long = 1L
        }
    }
}
