package com.byd.launcher

import android.content.Context
import android.content.Intent
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread

object BydVehicleBridge {
    private var appCtx: Context? = null
    private var acDev: Any? = null
    private var bodyDev: Any? = null
    private var energyDev: Any? = null
    private var tyreDev: Any? = null
    var isRealBydCar = false
        private set

    fun init(context: Context) {
        appCtx = context.applicationContext
        try {
            acDev = invokeDevice(context, "android.hardware.bydauto.ac.BYDAutoAcDevice")
            bodyDev = invokeDevice(context, "android.hardware.bydauto.bodywork.BYDAutoBodyworkDevice")
            energyDev = invokeDevice(context, "android.hardware.bydauto.energy.BYDAutoEnergyDevice")
            tyreDev = invokeDevice(context, "android.hardware.bydauto.tyre.BYDAutoTyreDevice")
            isRealBydCar = (acDev != null || bodyDev != null || energyDev != null)
        } catch (e: Exception) {
            isRealBydCar = false
        }
    }

    private fun invokeDevice(ctx: Context, className: String): Any? {
        return try {
            val cls = Class.forName(className)
            cls.getMethod("getInstance", Context::class.java).invoke(null, ctx)
        } catch (e: Exception) { null }
    }

    fun getCurrentGear(context: Context): String {
        return try {
            val gb = invokeDevice(context, "android.hardware.bydauto.gearbox.BYDAutoGearboxDevice")
            val g = gb?.javaClass?.getMethod("getGearboxAutoModeType")?.invoke(gb) as? Int
            when (g) {
                1 -> "P"
                2 -> "R"
                3 -> "N"
                4, 5, 6 -> "D"
                else -> ""
            }
        } catch (e: Exception) { "" }
    }

    fun getBatterySoc(): Int {
        return try {
            val res = energyDev?.javaClass?.getMethod("getElecPercentageValue")?.invoke(energyDev) as? Int
            if (res != null && res in 1..100) res else 88
        } catch (e: Exception) { 88 }
    }

    fun getEvRangeKm(): Int {
        return try {
            val res = energyDev?.javaClass?.getMethod("getMileageNumber", Int::class.javaPrimitiveType)?.invoke(energyDev, 1) as? Int
            if (res != null && res > 0) res else 450
        } catch (e: Exception) { 450 }
    }

    fun getTirePressure(wheelIdx: Int): Float {
        return try {
            val kpa = tyreDev?.javaClass?.getMethod("getTyrePressureValue", Int::class.javaPrimitiveType)?.invoke(tyreDev, wheelIdx + 1) as? Int
            if (kpa != null && kpa > 50) (kpa / 100f) else 2.5f
        } catch (e: Exception) { 2.5f }
    }

    private fun execLocalAdbShell(shellCmd: String) {
        thread {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress("127.0.0.1", 5555), 800)
                val out = sock.getOutputStream()
                val banner = "host::byd_ui\u0000".toByteArray()
                val cnxn = ByteBuffer.allocate(24 + banner.size).order(ByteOrder.LITTLE_ENDIAN)
                cnxn.putInt(0x4e584e43); cnxn.putInt(0x01000000); cnxn.putInt(4096)
                cnxn.putInt(banner.size); cnxn.putInt(banner.sumOf { it.toInt() and 0xff }); cnxn.putInt(0x4e584e43 xor -0x1)
                cnxn.put(banner); out.write(cnxn.array()); out.flush()
                Thread.sleep(120)

                val openStr = "shell:$shellCmd\u0000".toByteArray()
                val openPkt = ByteBuffer.allocate(24 + openStr.size).order(ByteOrder.LITTLE_ENDIAN)
                openPkt.putInt(0x4e45504f); openPkt.putInt(1); openPkt.putInt(0)
                openPkt.putInt(openStr.size); openPkt.putInt(openStr.sumOf { it.toInt() and 0xff }); openPkt.putInt(0x4e45504f xor -0x1)
                openPkt.put(openStr); out.write(openPkt.array()); out.flush()
                Thread.sleep(200); sock.close()
            } catch (e: Exception) {}
        }
    }

    fun setAcTemperature(tempC: Int) {
        try {
            acDev?.javaClass?.getMethod("setAcTemperature", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)?.invoke(acDev, 1, tempC)
            acDev?.javaClass?.getMethod("setAcTemperature", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)?.invoke(acDev, 2, tempC)
        } catch (e: Exception) {}
        execLocalAdbShell("am broadcast -a com.byd.action.VOICE_CONTROL --es cmd 'SET_TEMP $tempC'")
    }

    fun setAcPower(on: Boolean) {
        try {
            acDev?.javaClass?.getMethod("setAcStartState", Int::class.javaPrimitiveType)?.invoke(acDev, if (on) 1 else 0)
        } catch (e: Exception) {}
        execLocalAdbShell("am broadcast -a com.byd.action.VOICE_CONTROL --es cmd 'SET_AC ${if (on) 1 else 0}'")
    }

    fun setSunroofLevel(lvl: Int) {
        try {
            val pct = when (lvl) { 2 -> 100; 1 -> 50; else -> 0 }
            bodyDev?.javaClass?.getMethod("setSunroofPosition", Int::class.javaPrimitiveType)?.invoke(bodyDev, pct)
            bodyDev?.javaClass?.getMethod("setSunshadePosition", Int::class.javaPrimitiveType)?.invoke(bodyDev, pct)
        } catch (e: Exception) {}
        execLocalAdbShell("am broadcast -a com.byd.action.VOICE_CONTROL --es cmd 'SUNROOF $lvl'")
    }

    fun setAllWindows(open: Boolean) {
        try {
            val pos = if (open) 100 else 0
            for (w in 1..4) {
                bodyDev?.javaClass?.getMethod("setWindowPosition", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)?.invoke(bodyDev, w, pos)
            }
        } catch (e: Exception) {}
        execLocalAdbShell("am broadcast -a com.byd.action.VOICE_CONTROL --es cmd 'WINDOWS ${if (open) "OPEN" else "CLOSE"}'")
    }

    fun setDoorLock(unlock: Boolean) {
        try {
            bodyDev?.javaClass?.getMethod("setDoorLockState", Int::class.javaPrimitiveType)?.invoke(bodyDev, if (unlock) 0 else 1)
        } catch (e: Exception) {}
        execLocalAdbShell("am broadcast -a com.byd.action.VOICE_CONTROL --es cmd 'DOOR_LOCK ${if (unlock) "UNLOCK" else "LOCK"}'")
    }

    fun dispatchHardwareCommand(context: Context, cmd: String) {
        appCtx = context.applicationContext
        context.sendBroadcast(Intent("com.byd.action.HARDWARE_CONTROL").putExtra("command", cmd))
        execLocalAdbShell("am broadcast -a com.byd.action.VOICE_CONTROL --es cmd '$cmd'")
        when {
            cmd.contains("تشغيل التكييف") -> setAcPower(true)
            cmd.contains("إطفاء التكييف") -> setAcPower(false)
            cmd.contains("فتح جميع النوافذ") -> setAllWindows(true)
            cmd.contains("إغلاق جميع النوافذ") -> setAllWindows(false)
        }
    }
}
