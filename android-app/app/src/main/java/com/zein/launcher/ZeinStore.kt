package com.zein.launcher

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class ZeinAccount(val id: String, val name: String, val skinColor: String)
data class ZeinMod(val key: String, val title: String, val desc: String, var enabled: Boolean)
data class ZeinServer(val name: String, val ip: String)
data class McVersionItem(val id: String, val type: String, val url: String)

class ZeinStore(ctx: Context) {
    private val prefs: SharedPreferences = ctx.getSharedPreferences("zein_v3", Context.MODE_PRIVATE)

    var selectedVersion: String
        get() = prefs.getString("sel_ver", "26.4.1") ?: "26.4.1"
        set(v) = prefs.edit().putString("sel_ver", v).apply()

    var instanceName: String
        get() = prefs.getString("inst_name", "ZeinClient") ?: "ZeinClient"
        set(v) = prefs.edit().putString("inst_name", v).apply()

    var loaderType: String
        get() = prefs.getString("loader_type", "Fabric") ?: "Fabric"
        set(v) = prefs.edit().putString("loader_type", v).apply()

    var rendererName: String
        get() = prefs.getString("renderer", "ZeinGL") ?: "ZeinGL"
        set(v) = prefs.edit().putString("renderer", v).apply()

    var activeAccountId: String
        get() = prefs.getString("active_acc", "acc_1") ?: "acc_1"
        set(v) = prefs.edit().putString("active_acc", v).apply()

    var activeServerIp: String
        get() = prefs.getString("active_srv", "play.zeinmc.net") ?: "play.zeinmc.net"
        set(v) = prefs.edit().putString("active_srv", v).apply()

    var ramMb: Int
        get() = prefs.getInt("ram_mb", 2048)
        set(v) = prefs.edit().putInt("ram_mb", v).apply()

    var accentTheme: String
        get() = prefs.getString("accent", "Cyan") ?: "Cyan"
        set(v) = prefs.edit().putString("accent", v).apply()

    fun accentColors(): Pair<String, String> = when (accentTheme) {
        "Coral" -> "#F43F5E" to "#E11D48"
        "Emerald" -> "#10B981" to "#059669"
        "Gold" -> "#F59E0B" to "#D97706"
        else -> "#06B6D4" to "#10B981"
    }

    fun getAccounts(): MutableList<ZeinAccount> {
        val raw = prefs.getString("accounts", null)
        if (raw == null) {
            val def = mutableListOf(ZeinAccount("acc_1", "ZeinPlayer", "Frost"))
            saveAccounts(def)
            return def
        }
        val arr = JSONArray(raw)
        val list = mutableListOf<ZeinAccount>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(ZeinAccount(o.getString("id"), o.getString("name"), o.getString("skin")))
        }
        return if (list.isEmpty()) mutableListOf(ZeinAccount("acc_1", "ZeinPlayer", "Frost")) else list
    }

    fun saveAccounts(list: List<ZeinAccount>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply { put("id", it.id); put("name", it.name); put("skin", it.skinColor) })
        }
        prefs.edit().putString("accounts", arr.toString()).apply()
    }

    fun activeAccount(): ZeinAccount {
        val list = getAccounts()
        return list.find { it.id == activeAccountId } ?: list.first()
    }

    fun getMods(): MutableList<ZeinMod> {
        val defs = listOf(
            ZeinMod("hud", "Zein HUD", "FPS, Ping, at Coordinates overlay", true),
            ZeinMod("keystrokes", "Keystrokes", "WASD, Space, at CPS display", true),
            ZeinMod("sprint", "ToggleSprint", "Auto-sprint habang gumagalaw", true),
            ZeinMod("fullbright", "Fullbright", "Maliwanag sa madilim na caves", false),
            ZeinMod("zoom", "Zein Zoom", "Smooth optical zoom shortcut", false),
            ZeinMod("fps", "FPS Stabilizer", "Clean chunk & particle optimization", true)
        )
        defs.forEach { it.enabled = prefs.getBoolean("mod_${it.key}", it.enabled) }
        return defs.toMutableList()
    }

    fun setMod(key: String, on: Boolean) = prefs.edit().putBoolean("mod_$key", on).apply()

    fun getServers(): MutableList<ZeinServer> {
        val raw = prefs.getString("servers", null)
        if (raw == null) {
            val def = mutableListOf(
                ZeinServer("Zein SMP Official", "play.zeinmc.net"),
                ZeinServer("Zein Practice PvP", "pvp.zeinmc.net")
            )
            saveServers(def)
            return def
        }
        val arr = JSONArray(raw)
        val out = mutableListOf<ZeinServer>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(ZeinServer(o.getString("name"), o.getString("ip")))
        }
        return out
    }

    fun saveServers(list: List<ZeinServer>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().apply { put("name", it.name); put("ip", it.ip) }) }
        prefs.edit().putString("servers", arr.toString()).apply()
    }
}
