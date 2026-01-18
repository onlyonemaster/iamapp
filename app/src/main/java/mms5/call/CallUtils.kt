package mms5.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import java.lang.reflect.InvocationTargetException
import java.util.concurrent.Executor
import java.util.concurrent.Executors

class CallUtils {

    fun endCall(context: Context?): Boolean {
        var callSuccess = false
        if (context == null) {
            return false
        }
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                if (context.checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED) {
                    val manager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                    return manager.endCall()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            if (Build.VERSION.SDK_INT > 28) {
                return false
            }
        }
        callSuccess = try {
            val iTelephony: ITelephony = getTelephonyService(context) ?: return false
            iTelephony.endCall()
        } catch (e: Exception) {
            killCall(context)
            e.printStackTrace()
            return false
        }
        if (!callSuccess) {
            val eS: Executor = Executors.newSingleThreadExecutor()
            eS.execute { disconnectCall() }
            callSuccess = true
        }
        return callSuccess
    }

    private fun getTelephonyService(context: Context): ITelephony? {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val clazz: Class<*>
        try {
            clazz = Class.forName(telephonyManager.javaClass.name)
            val method = clazz.getDeclaredMethod("getITelephony")
            method.isAccessible = true
            return method.invoke(telephonyManager) as ITelephony
        } catch (e: ClassNotFoundException) {
            e.printStackTrace()
        } catch (e: NoSuchMethodException) {
            e.printStackTrace()
        } catch (e: IllegalArgumentException) {
            e.printStackTrace()
        } catch (e: IllegalAccessException) {
            e.printStackTrace()
        } catch (e: InvocationTargetException) {
            e.printStackTrace()
        }
        return null
    }

    private fun disconnectCall(): Boolean {
        val runtime = Runtime.getRuntime()
        try {
            runtime.exec("service call phone 5 \n")
        } catch (exc: java.lang.Exception) {
            exc.printStackTrace()
            return false
        }
        return true
    }

    fun killCall(context: Context): Boolean {
        try {
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

            val classTelephony = Class.forName(telephonyManager.javaClass.name)
            val methodGetITelephony = classTelephony.getDeclaredMethod("getITelephony")

            methodGetITelephony.isAccessible = true

            val telephonyInterface = methodGetITelephony.invoke(telephonyManager)

            val telephonyInterfaceClass = Class.forName(telephonyInterface.javaClass.name)
            val methodEndCall = telephonyInterfaceClass.getDeclaredMethod("endCall")

            methodEndCall.invoke(telephonyInterface)
        } catch (ex: java.lang.Exception) { // Many things can go wrong with reflection calls
            ex.printStackTrace()
            return false
        }
        return true
    }

}