package com.zein.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class MsDeviceCode(
    val userCode: String,
    val deviceCode: String,
    val verifyUri: String,
    val intervalSec: Int
)

object ZeinAuth {

    private fun postJson(urlStr: String, body: String, bearer: String? = null): Pair<Int, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ZeinLauncher/1.0")
            if (bearer != null) setRequestProperty("Authorization", "Bearer $bearer")
            connectTimeout = 15000
            readTimeout = 15000
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        return code to text
    }

    private fun postForm(urlStr: String, params: Map<String, String>): Pair<Int, String> {
        val encoded = params.entries.joinToString("&") {
            "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}"
        }
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("User-Agent", "ZeinLauncher/1.0")
            connectTimeout = 15000
            readTimeout = 15000
        }
        conn.outputStream.use { it.write(encoded.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        return code to text
    }

    private fun getJson(urlStr: String, bearer: String): Pair<Int, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            setRequestProperty("Authorization", "Bearer $bearer")
            setRequestProperty("User-Agent", "ZeinLauncher/1.0")
            connectTimeout = 15000
            readTimeout = 15000
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
    }

    fun createOffline(username: String): ZeinAccount {
        val clean = username.trim()
        if (clean.length !in 3..16) throw RuntimeException("Username must be 3-16 characters")
        val uid = UUID.nameUUIDFromBytes("OfflinePlayer:$clean".toByteArray(Charsets.UTF_8)).toString()
        return ZeinAccount("off_${System.currentTimeMillis()}", clean, "offline", uid, "0", "Classic")
    }

    fun signInElyBy(ctx: Context, userOrEmail: String, password: String, twoFactor: String): ZeinAccount {
        val passWith2Fa = if (twoFactor.isNotBlank()) "$password:${twoFactor.trim()}" else password
        val payload = JSONObject().apply {
            put("username", userOrEmail.trim())
            put("password", passWith2Fa)
            put("clientToken", UUID.randomUUID().toString())
            put("requestUser", true)
        }.toString()

        val (code, text) = postJson("https://authserver.ely.by/auth/authenticate", payload)
        if (code !in 200..299) {
            val errMsg = runCatching { JSONObject(text).optString("errorMessage", text) }.getOrDefault("Auth failed ($code)")
            throw RuntimeException(errMsg.ifBlank { "Ely.by login failed ($code)" })
        }

        val root = JSONObject(text)
        val token = root.getString("accessToken")
        val profile = root.getJSONObject("selectedProfile")
        val name = profile.getString("name")
        val uuid = profile.getString("id")
        val accId = "ely_${uuid.take(10)}_${System.currentTimeMillis()}"

        runCatching {
            ZeinBackend.downloadBinary("https://skinsystem.ely.by/skins/$name.png", File(ctx.filesDir, "skins/$accId.png"))
        }
        return ZeinAccount(accId, name, "elyby", uuid, token, "Emerald")
    }

    fun requestMicrosoftDeviceCode(clientId: String): MsDeviceCode {
        val cid = clientId.trim()
        if (cid.isEmpty()) throw RuntimeException("Enter your Azure App Client ID first.")
        val (code, text) = postForm(
            "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode",
            mapOf("client_id" to cid, "scope" to "XboxLive.signin offline_access")
        )
        if (code !in 200..299) {
            val msg = runCatching { JSONObject(text).optString("error_description", text) }.getOrDefault("HTTP $code")
            throw RuntimeException(msg)
        }
        val o = JSONObject(text)
        return MsDeviceCode(
            o.getString("user_code"),
            o.getString("device_code"),
            o.optString("verification_uri", "https://www.microsoft.com/link"),
            o.optInt("interval", 5).coerceAtLeast(3)
        )
    }

    fun completeMicrosoftLogin(ctx: Context, clientId: String, deviceCode: String, intervalSec: Int): ZeinAccount {
        var msAccessToken: String? = null
        for (attempt in 0 until 45) {
            Thread.sleep(intervalSec * 1000L)
            val (code, text) = postForm(
                "https://login.microsoftonline.com/consumers/oauth2/v2.0/token",
                mapOf(
                    "client_id" to clientId.trim(),
                    "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
                    "device_code" to deviceCode
                )
            )
            val o = JSONObject(text)
            if (code in 200..299 && o.has("access_token")) {
                msAccessToken = o.getString("access_token")
                break
            }
            val err = o.optString("error", "")
            if (err != "authorization_pending" && err != "slow_down") {
                throw RuntimeException(o.optString("error_description", err.ifBlank { "Token error" }))
            }
        }
        val msa = msAccessToken ?: throw RuntimeException("Microsoft sign-in timed out.")

        // Xbox Live
        val xblBody = JSONObject().apply {
            put("Properties", JSONObject().apply {
                put("AuthMethod", "RPS")
                put("SiteName", "user.auth.xboxlive.com")
                put("RpsTicket", "d=$msa")
            })
            put("RelyingParty", "http://auth.xboxlive.com")
            put("TokenType", "JWT")
        }.toString()
        val (xCode, xText) = postJson("https://user.auth.xboxlive.com/user/authenticate", xblBody)
        if (xCode !in 200..299) throw RuntimeException("Xbox Live auth failed ($xCode)")
        val xRoot = JSONObject(xText)
        val xblToken = xRoot.getString("Token")
        val uhs = xRoot.getJSONObject("DisplayClaims").getJSONArray("xui").getJSONObject(0).getString("uhs")

        // XSTS
        val xstsBody = JSONObject().apply {
            put("Properties", JSONObject().apply {
                put("SandboxId", "RETAIL")
                put("UserTokens", JSONArray().put(xblToken))
            })
            put("RelyingParty", "rp://api.minecraftservices.com/")
            put("TokenType", "JWT")
        }.toString()
        val (sCode, sText) = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", xstsBody)
        if (sCode !in 200..299) throw RuntimeException("XSTS failed ($sCode)")
        val xstsToken = JSONObject(sText).getString("Token")

        // Minecraft Login
        val mcBody = JSONObject().apply { put("identityToken", "XBL3.0 x=$uhs;$xstsToken") }.toString()
        val (mCode, mText) = postJson("https://api.minecraftservices.com/authentication/login_with_xbox", mcBody)
        if (mCode !in 200..299) {
            throw RuntimeException("Minecraft API rejected ($mCode): Azure App ID must be approved by Mojang.")
        }
        val mcAccess = JSONObject(mText).getString("access_token")

        val (pCode, pText) = getJson("https://api.minecraftservices.com/minecraft/profile", mcAccess)
        if (pCode !in 200..299) throw RuntimeException("No Minecraft Java license on this Microsoft account ($pCode)")
        val pObj = JSONObject(pText)
        val name = pObj.getString("name")
        val uuid = pObj.getString("id")
        val accId = "ms_${uuid.take(10)}"

        runCatching {
            val skinUrl = pObj.optJSONArray("skins")?.optJSONObject(0)?.optString("url")
            if (!skinUrl.isNullOrBlank()) ZeinBackend.downloadBinary(skinUrl, File(ctx.filesDir, "skins/$accId.png"))
        }
        return ZeinAccount(accId, name, "microsoft", uuid, mcAccess, "Cyan")
    }
}
