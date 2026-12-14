package top.brmc.devlib.settings

import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Modifier
import java.util.ArrayList
import java.util.LinkedHashMap
import top.brmc.devlib.Common
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.collection.StrictList
import top.brmc.devlib.model.BoxedMessage
import top.brmc.devlib.model.IsInList
import top.brmc.devlib.model.SimpleSound
import top.brmc.devlib.model.SimpleTime
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.FileConfig.AccusativeHelper
import top.brmc.devlib.settings.FileConfig.TitleHelper

/**
 * 一种特殊的 [YamlConfig]，允许以静态方式访问配置。
 *
 * 只能在初始化期间加载或设置值。在你的类（以及内部类）中编写 "private static void init()"
 * 方法，我们会自动调用它！
 *
 * 类加载完成后就不能再设置值了！
 */
abstract class YamlStaticConfig protected constructor() {
    /**
     * 仅供内部使用：创建新的 [YamlConfig] 实例，并将其关联起来，
     * 以便通过反射加载字段。
     */
    init {
        TEMPORARY_INSTANCE = object : YamlConfig() {
            init {
                this@YamlStaticConfig.beforeLoad()
            }

            protected override fun saveComments(): Boolean {
                return this@YamlStaticConfig.saveComments()
            }

            protected override fun alwaysSaveOnLoad(): Boolean {
                return this@YamlStaticConfig.alwaysSaveOnLoad()
            }

            protected override fun getUncommentedSections(): MutableList<String> {
                return this@YamlStaticConfig.getUncommentedSections()
            }

            protected override fun onLoad() {
                this@YamlStaticConfig.loadViaReflection()
            }
        }
    }

    /**
     * 如果你需要在设置文件真正加载之前对其做任何修改，
     * 请调用此方法。
     */
    protected open fun beforeLoad() {
    }

    /**
     * 在通过反射扫描并调用此类之前执行代码
     *
     * 此方法在我们加载文件之后调用
     */
    protected open fun preLoad() {
    }

    /**
     * 在 [load] 中自动调用，你应在此调用
     * [YamlConfig] 的标准加载方法
     *
     * @throws Exception
     */
    @Throws(Exception::class)
    protected abstract fun onLoad()

    /**
     * 如果你有默认文件并希望保存其中的注释，则返回 true
     *
     * 用户编写的注释和用户填写的值都会丢失。
     *
     * 请参见 [getUncommentedSections]，将包含用户可创建映射的节写入其中，
     * 以避免丢失。
     *
     * @return
     */
    protected open fun saveComments(): Boolean {
        return true
    }

    /**
     * 若加载后总是应保存文件则返回 true。
     *
     * @return
     */
    protected open fun alwaysSaveOnLoad(): Boolean {
        return false
    }

    /**
     * 参见 [saveComments]
     *
     * @return
     */
    protected open fun getUncommentedSections(): MutableList<String> {
        return ArrayList()
    }

    /*
	 * Loads the class via reflection, scanning for "private static void init()" methods to run
	 */
    private fun loadViaReflection() {
        Valid.checkNotNull(
            TEMPORARY_INSTANCE,
            "Instance cannot be null " + getFileName()
        )
        Valid.checkNotNull(
            TEMPORARY_INSTANCE!!.defaults,
            "Default config cannot be null for " + getFileName()
        )

        try {
            this.preLoad()

            // Parent class if applicable.
            if (YamlStaticConfig::class.java.isAssignableFrom(
                    this.javaClass.getSuperclass()
                )
            ) {
                val superClass: Class<*> = this.javaClass.getSuperclass()

                this.invokeAll(superClass)
            }

            // The class itself.
            this.invokeAll(this.javaClass)
        } catch (t: Throwable) {
            var error: Throwable = t
            if (error is InvocationTargetException && error.cause != null) error = error.cause!!

            Remain.sneaky(error)
        }
    }

    /*
	 * Invoke all "private static void init()" methods in the class and its subclasses
	 */
    @Throws(Exception::class)
    private fun invokeAll(clazz: Class<*>) {
        this.invokeMethodsIn(clazz)

        // All sub-classes in superclass.
        for (subClazz in clazz.getDeclaredClasses()) this.invokeAll(subClazz)
    }

    /*
	 * Invoke all "private static void init()" methods in the class
	 */
    @Throws(Exception::class)
    private fun invokeMethodsIn(clazz: Class<*>) {
        val instance: SimplePlugin = SimplePlugin.getInstance()

        for (method in clazz.getDeclaredMethods()) {
            // After each invocation check if the invoication broke the plugin and ignore

            if (!instance.isEnabled()) return

            val mod: Int = method.getModifiers()

            if (method.getName().equals("init")) {
                Valid.checkBoolean(
                    Modifier.isPrivate(mod) &&
                            Modifier.isStatic(mod) && method.getReturnType() === Void.TYPE && method.getParameterTypes().size === 0,
                    "Method '" + method.getName() + "' in " + clazz + " must be 'private static void init()'"
                )

                method.setAccessible(true)
                method.invoke(null)
            }
        }

        this.checkFields(clazz)
    }

    /*
	 * Safety check whether all fields have been set
	 */
    @Throws(Exception::class)
    private fun checkFields(clazz: Class<*>) {
        if (clazz === YamlStaticConfig::class.java) return

        for (field in clazz.getDeclaredFields()) {
            field.setAccessible(true)

            if (Modifier.isPublic(field.getModifiers())) Valid.checkBoolean(
                !field.getType().isPrimitive(),
                "Field '" + field.getName() + "' in " + clazz + " must not be primitive!"
            )

            var result: Any? = null
            try {
                result = field.get(null)
            } catch (ex: NullPointerException) {
            }
            Valid.checkNotNull(
                result,
                "Null " + field.getType().getSimpleName() + " field '" + field.getName() + "' in " + clazz
            )
        }
    }

    // -----------------------------------------------------------------------------------------------------
    // Delegate methods
    // -----------------------------------------------------------------------------------------------------
    protected fun loadConfiguration(internalPath: String) {
        TEMPORARY_INSTANCE!!.loadConfiguration(
            internalPath,
            internalPath
        )
    }

    protected fun loadConfiguration(from: String, to: String) {
        TEMPORARY_INSTANCE!!.loadConfiguration(from, to)
    }

    companion object {
        /**
         * 表示 "null"，在加载没有内部来源路径的配置时
         * 可作为便捷的简写使用。
         */
        @JvmField
        val NO_DEFAULT: String? = null

        /**
         * 我们在此存储的临时 [YamlConfig] 实例，用于从中获取值
         */
        private var TEMPORARY_INSTANCE: YamlConfig? = null

        // -----------------------------------------------------------------------------------------------------
        // Main
        // -----------------------------------------------------------------------------------------------------
        /**
         * 加载给定的静态配置类
         *
         * @param clazz
         */
        @JvmStatic
        fun load(clazz: Class<out YamlStaticConfig>) {
            try {
                val config: YamlStaticConfig = clazz.newInstance()

                config.onLoad()

                TEMPORARY_INSTANCE = null
            } catch (t: Throwable) {
                Common.throwError(t, "Failed to load static settings " + clazz)
            }
        }

        @JvmStatic
        protected fun set(path: String, value: Any?) {
            TEMPORARY_INSTANCE!!.set(path, value)
        }

        @JvmStatic
        protected fun isSet(path: String): Boolean {
            return TEMPORARY_INSTANCE!!.isSet(path)
        }

        @JvmStatic
        protected fun isSetDefault(path: String): Boolean {
            return TEMPORARY_INSTANCE!!.isSetDefault(path)
        }

        @JvmStatic
        protected fun move(fromRelative: String, toAbsolute: String) {
            TEMPORARY_INSTANCE!!.move(fromRelative, toAbsolute)
        }

        /**
         * @param pathPrefix
         */
        @Deprecated(
            """已重命名，请改用 {@link #setPathPrefix(String)}
	  """
        )
        @JvmStatic
        protected fun pathPrefix(pathPrefix: String?) {
            setPathPrefix(pathPrefix)
        }

        @JvmStatic
        protected fun setPathPrefix(pathPrefix: String?) {
            TEMPORARY_INSTANCE!!.setPathPrefix(pathPrefix)
        }

        @JvmStatic
        protected fun getPathPrefix(): String? {
            return TEMPORARY_INSTANCE!!.getPathPrefix()
        }

        @JvmStatic
        protected fun getFileName(): String {
            return TEMPORARY_INSTANCE!!.getFileName()
        }

        /**
         * @return
         */
        @Deprecated(
            """为我们一些旧插件准备的难看的变通方案，请勿使用
	 
	  """
        )
        @JvmStatic
        protected fun getInstance(): YamlConfig {
            return TEMPORARY_INSTANCE!!
        }

        // -----------------------------------------------------------------------------------------------------
        // Config manipulators
        // -----------------------------------------------------------------------------------------------------
        @JvmStatic
        protected fun getMaterialList(path: String): MutableList<CompMaterial> {
            return TEMPORARY_INSTANCE!!.getMaterialList(path)
        }

        @JvmStatic
        protected fun getCommandList(path: String): StrictList<String> {
            return TEMPORARY_INSTANCE!!.getCommandList(path)
        }

        @JvmStatic
        protected fun getStringList(path: String): MutableList<String> {
            return TEMPORARY_INSTANCE!!.getStringList(path)
        }

        @JvmStatic
        protected fun <E> getSet(path: String, typeOf: Class<E>): MutableSet<E> {
            return TEMPORARY_INSTANCE!!.getSet(path, typeOf)
        }

        @JvmStatic
        protected fun <E> getList(path: String, listType: Class<E>): MutableList<E> {
            return TEMPORARY_INSTANCE!!.getList(path, listType)
        }

        @JvmStatic
        protected fun getMapList(path: String): MutableList<SerializedMap> {
            return TEMPORARY_INSTANCE!!.getMapList(path)
        }

        @JvmStatic
        protected fun <K, V> getMapList(
            path: String,
            keyType: Class<K>,
            setType: Class<V>,
            setDeserializerParams: Any
        ): MutableMap<K, MutableList<V>> {
            return TEMPORARY_INSTANCE!!.getMapList(
                path,
                keyType,
                setType,
                setDeserializerParams
            )
        }

        @JvmStatic
        protected fun <E> getIsInList(path: String, listType: Class<E>): IsInList<E> {
            return TEMPORARY_INSTANCE!!.getIsInList(path, listType)
        }

        @JvmStatic
        protected fun getBoolean(path: String): Boolean {
            return TEMPORARY_INSTANCE!!.getBoolean(path)!!
        }

        @JvmStatic
        protected fun getString(path: String): String {
            return TEMPORARY_INSTANCE!!.getString(path)!!
        }

        @JvmStatic
        protected fun getInteger(path: String): Int {
            return TEMPORARY_INSTANCE!!.getInteger(path)!!
        }

        @JvmStatic
        protected fun getDouble(path: String): Double {
            return TEMPORARY_INSTANCE!!.getDouble(path)!!
        }

        @JvmStatic
        protected fun getSound(path: String): SimpleSound {
            return TEMPORARY_INSTANCE!!.getSound(path)!!
        }

        @JvmStatic
        protected fun getCasus(path: String): AccusativeHelper {
            return TEMPORARY_INSTANCE!!.getAccusativePeriod(path)!!
        }

        @JvmStatic
        protected fun getTitle(path: String): TitleHelper {
            return TEMPORARY_INSTANCE!!.getTitle(path)!!
        }

        @JvmStatic
        protected fun getTime(path: String): SimpleTime {
            return TEMPORARY_INSTANCE!!.getTime(path)!!
        }

        @JvmStatic
        protected fun getPercentage(path: String): Double {
            return TEMPORARY_INSTANCE!!.getPercentage(path)!!
        }

        @JvmStatic
        protected fun getMaterial(path: String): CompMaterial {
            return TEMPORARY_INSTANCE!!.getMaterial(path)!!
        }

        @JvmStatic
        protected fun getBoxedMessage(path: String): BoxedMessage {
            return TEMPORARY_INSTANCE!!.getBoxedMessage(path)!!
        }

        @JvmStatic
        protected fun <E> get(path: String, typeOf: Class<E>): E {
            return TEMPORARY_INSTANCE!!.get(path, typeOf)!!
        }

        @JvmStatic
        protected fun getObject(path: String): Any? {
            return TEMPORARY_INSTANCE!!.getObject(path)
        }

        @JvmStatic
        protected fun getMap(path: String): SerializedMap {
            return TEMPORARY_INSTANCE!!.getMap(path)
        }

        @JvmStatic
        protected fun <Key, Value> getMap(
            path: String,
            keyType: Class<Key>,
            valueType: Class<Value>
        ): LinkedHashMap<Key, Value> {
            return TEMPORARY_INSTANCE!!.getMap(
                path,
                keyType,
                valueType
            )
        }
    }
}
