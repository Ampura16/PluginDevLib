package top.brmc.devlib.remain.nbt

import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Proxy
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Function
import top.brmc.devlib.remain.nbt.NBTTarget.Type

open class ProxyBuilder<T : NBTProxy>(nbt: ReadWriteNBT, target: Class<T>) : InvocationHandler {
    private val target: Class<T>
    private val nbt: ReadWriteNBT
    private var readOnly: Boolean = false

    init {
        if (!target.isInterface()) throw NbtApiException("A proxy can only be built from an interface! Check the wiki for examples.")
        this.target = target
        this.nbt = nbt
    }

    fun readOnly(): ProxyBuilder<T> {
        this.readOnly = true
        return this
    }

    fun build(): T {
        val inst: T =
            Proxy.newProxyInstance(this.javaClass.getClassLoader(), arrayOf<Class<*>>(this.target), this) as T
        inst.init()
        return inst
    }

    @Throws(Throwable::class)
    override fun invoke(proxy: Any?, method: Method, args: Array<Any?>?): Any? {
        METHOD_CACHE.computeIfAbsent(
            method,
            { m -> createFunction(proxy as NBTProxy, m) })
        return METHOD_CACHE.get(method)!!.apply(
            Arguments(
                this.target,
                proxy as NBTProxy,
                this.readOnly,
                this.nbt,
                args
            )
        )
    }

    private class Arguments(
        target: Class<*>,
        proxy: NBTProxy,
        readOnly: Boolean,
        nbt: ReadWriteNBT,
        args: Array<Any?>?
    ) {
        var target: Class<*>
        var proxy: NBTProxy
        var nbt: ReadWriteNBT
        var args: Array<Any?>?
        var readOnly: Boolean

        init {
            this.target = target
            this.proxy = proxy
            this.nbt = nbt
            this.args = args
            this.readOnly = readOnly
        }
    }

    companion object {
        private val METHOD_CACHE: MutableMap<Method, Function<Arguments, Any?>> =
            ConcurrentHashMap()

        @SuppressWarnings("rawtypes")
        private fun createFunction(
            proxy: NBTProxy,
            method: Method
        ): Function<Arguments, Any?> {
            if ("toString".equals(method.getName()) && method.getParameterCount() === 0 && method.getReturnType() === String::class.java) return Function { arguments -> arguments.nbt.toString() }
            if (method.isDefault()) return Function { arguments ->
                DefaultMethodInvoker.invokeDefault(
                    arguments.target, arguments.proxy, method,
                    arguments.args
                )
            }
            val action: Type? = getAction(method)
            if (action === Type.SET) {
                val fieldName: String =
                    getNBTName(proxy.getCasing(), method)
                return Function { arguments ->
                    if (arguments.readOnly) throw NbtApiException("Tried calling a set method on a read only object.")
                    setNBT(
                        arguments.nbt,
                        arguments.proxy,
                        fieldName,
                        arguments.args!![0]
                    )
                }
            }
            if (action === Type.GET) {
                val retType: Class<*> = method.getReturnType()
                val fieldName: String =
                    getNBTName(proxy.getCasing(), method)
                // Allow stacking of proxies
                if (retType.isInterface() && NBTProxy::class.java.isAssignableFrom(retType)) return Function { arguments ->
                    if (arguments.nbt.hasTag(fieldName) && arguments.nbt.getType(fieldName) !== NBTType.NBTTagCompound) throw NbtApiException(
                        ("Tried getting a '" + retType + "' proxy from the field '" + fieldName
                                + "', but it's not a TagCompound!")
                    )
                    ProxyBuilder<NBTProxy>(
                        arguments.nbt.getOrCreateCompound(fieldName),
                        retType as Class<NBTProxy>
                    ).build()
                }
                if (retType === ProxyList::class.java) {
                    val parameterType: Class<*> = (method.getGenericReturnType() as ParameterizedType)
                        .getActualTypeArguments()[0] as Class<*>
                    if (parameterType != null && parameterType.isInterface()
                        && NBTProxy::class.java.isAssignableFrom(parameterType)
                    ) return Function { arguments ->
                        ProxiedList<NBTProxy>(
                            arguments.nbt.getCompoundList(fieldName)!!,
                            parameterType as Class<NBTProxy>
                        )
                    }
                }
                val handler: NBTHandler<Any>? = proxy.getHandler(retType) as NBTHandler<Any>?
                if (handler != null) return Function { arguments -> handler.get(arguments.nbt, fieldName) }
                return Function { arguments -> arguments.nbt.getOrNull(fieldName, retType) }
            }
            if (action === Type.HAS) {
                val fieldName: String =
                    getNBTName(proxy.getCasing(), method)
                return Function { arguments -> arguments.nbt.hasTag(fieldName) }
            }
            throw IllegalArgumentException(
                ("The method '" + method.getName() + "' in '" + method.getDeclaringClass().getName()
                        + "' can not be handled by the NBT-API. Please check the Wiki for examples!")
            )
        }

        private fun getAction(method: Method): Type? {
            val target: NBTTarget? = method.getAnnotation(NBTTarget::class.java)
            if (target != null) {
                if (target.type === Type.HAS && method.getParameterCount() === 0 && method.getReturnType() === Boolean::class.javaPrimitiveType!!) return Type.HAS
                if (target.type === Type.GET && method.getParameterCount() === 0) return Type.GET
                if (target.type === Type.SET && method.getParameterCount() === 1) return Type.SET
            }
            if (method.getName().startsWith("set") && method.getParameterCount() === 1) return Type.SET
            if (method.getName().startsWith("get") && method.getParameterCount() === 0) return Type.GET
            if (method.getName()
                    .startsWith("has") && method.getParameterCount() === 0 && method.getReturnType() === Boolean::class.javaPrimitiveType!!
            ) return Type.HAS
            return null
        }

        private fun getNBTName(casing: Casing, method: Method): String {
            val target: NBTTarget? = method.getAnnotation(NBTTarget::class.java)
            if (target != null) return target.value
            return casing.convertString(method.getName().substring(3))
        }

        private fun setNBT(nbt: ReadWriteNBT, proxy: NBTProxy, key: String, value: Any?): Any? {
            // welcome to the "I wish we all could use java 17" method. Thanks, legacy mc
            // versions
            if (value == null) nbt.removeKey(key)
            else if (value is Boolean) nbt.setBoolean(key, value as Boolean)
            else if (value is Byte) nbt.setByte(key, value as Byte)
            else if (value is Short) nbt.setShort(key, value as Short)
            else if (value is Integer) nbt.setInteger(key, value.toInt())
            else if (value is Long) nbt.setLong(key, value as Long)
            else if (value is Float) nbt.setFloat(key, value as Float)
            else if (value is Double) nbt.setDouble(key, value as Double)
            else if (value is ByteArray) nbt.setByteArray(key, value as ByteArray)
            else if (value is IntArray) nbt.setIntArray(key, value as IntArray)
            else if (value is LongArray) nbt.setLongArray(key, value as LongArray)
            else if (value is String) nbt.setString(key, value as String)
            else if (value is UUID) nbt.setUUID(key, value as UUID)
            else if (value.javaClass.isEnum()) nbt.setEnum(key, value as Enum<*>)
            else {
                val handler: NBTHandler<Any>? = proxy.getHandler(value.javaClass) as NBTHandler<Any>?
                if (handler != null) handler.set(nbt, key, value)
                else {
                    for (nbth in proxy.getHandlers()) if (nbth.fuzzyMatch(value)) {
                        nbth.set(nbt, key, value)
                        return null
                    }
                    throw IllegalArgumentException(
                        ("Tried setting an object of type '" + value.javaClass.getName()
                                + "'. This is not a supported NBT value. Please check the Wiki for examples!")
                    )
                }
            }
            return null
        }
    }
}
