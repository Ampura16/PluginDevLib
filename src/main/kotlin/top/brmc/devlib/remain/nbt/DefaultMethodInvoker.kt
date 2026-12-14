package top.brmc.devlib.remain.nbt

import java.lang.invoke.MethodHandles.Lookup
import java.lang.reflect.Constructor
import java.lang.reflect.InvocationHandler
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.util.Arrays

internal object DefaultMethodInvoker {
    private var invokeDefaultMethod: Method? = null

    init {
        try {
            val m = InvocationHandler::class.java.getDeclaredMethod(
                "invokeDefault",
                Any::class.java, Method::class.java, Array<Any>::class.java
            )
            m.setAccessible(true)
            invokeDefaultMethod = m
        } catch (e: NoSuchMethodException) {
            // we are in java 8, use the fallback
        } catch (e: SecurityException) {
        }
    }

    /**
     * 使用反射来访问反射，因为有些环境仍在使用 java 8。
     *
     * @param target
     * @param method
     * @param args
     * @return
     */
    @JvmStatic
    fun invokeDefault(srcInt: Class<*>?, target: Any?, method: Method?, args: Array<Any?>?): Any {
        val invoker = invokeDefaultMethod
        if (invoker != null) try {
            return invoker.invoke(
                null,
                target,
                method,
                args
            )
        } catch (e: IllegalAccessException) {
            throw NbtApiException(
                ("Error while trying to invoke a default method for Java 9+. " + target + " "
                        + method + " " + Arrays.toString(args)), e
            )
        } catch (e: IllegalArgumentException) {
            throw NbtApiException(
                ("Error while trying to invoke a default method for Java 9+. " + target + " "
                        + method + " " + Arrays.toString(args)), e
            )
        } catch (e: InvocationTargetException) {
            throw NbtApiException(
                ("Error while trying to invoke a default method for Java 9+. " + target + " "
                        + method + " " + Arrays.toString(args)), e
            )
        }
        else try {
            val constructor: Constructor<Lookup> = Lookup::class.java.getDeclaredConstructor(Class::class.java)
            constructor.setAccessible(true)
            return constructor.newInstance(srcInt).`in`(srcInt).unreflectSpecial(method, srcInt).bindTo(target)
                .invokeWithArguments(args)
        } catch (e: Throwable) {
            throw NbtApiException(
                ("Error while trying to invoke a default method for Java 8. " + target + " "
                        + method + " " + Arrays.toString(args)), e
            )
        }
    }
}
