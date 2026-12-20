package com.zein.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ModrinthHit(
    val id: String,
    val title: String,
    val desc: String,
    val author: String,
    val downloads: Int
)

object ZeinBackend {

    fun instanceDir(ctx: Context, profileId: String): File =
        File(ctx.filesDir, "instances/$profileId").apply { mkdirs() }

    fun folderForType(ctx: Context, profileId: String, type: String): File {
        val sub = when (type) {
            "resourcepack" -> "resourcepacks"
            "shader" -> "shaderpacks"
            "world" -> "saves"
            else -> "mods"
        }
        return File(instanceDir(ctx, profileId), sub).apply { mkdirs() }
    }

    fun ensureZeinClientBundled(ctx: Context, profileId: String) {
        val modsDir = folderForType(ctx, profileId, "mod")
        val target = File(modsDir, "ZeinClient.jar")
        runCatching {
            ctx.assets.open("ZeinClient.jar").use { inp ->
                target.outputStream().use { out -> inp.copyTo(out) }
            }
        }
    }

    fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            setRequestProperty("User-Agent", "ZeinLauncher/1.0")
            connectTimeout = 12000
            readTimeout = 12000
        }
        if (conn.responseCode !in 200..299) throw RuntimeException("HTTP ${conn.responseCode}")
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    fun downloadBinary(urlStr: String, dest: File) {
        dest.parentFile?.mkdirs()
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            setRequestProperty("User-Agent", "ZeinLauncher/1.0")
            connectTimeout = 15000
            readTimeout = 30000
        }
        if (conn.responseCode !in 200..299) throw RuntimeException("HTTP ${conn.responseCode}")
        conn.inputStream.use { inp -> dest.outputStream().use { out -> inp.copyTo(out) } }
    }

    fun searchModrinth(query: String, projectType: String, mcVersion: String): List<ModrinthHit> {
        val facets = JSONArray().apply {
            put(JSONArray().put("project_type:$projectType"))
            if (projectType == "mod") put(JSONArray().put("categories:fabric"))
        }
        val url = "https://api.modrinth.com/v2/search?limit=16&query=${
            URLEncoder.encode(query, "UTF-8")
        }&facets=${URLEncoder.encode(facets.toString(), "UTF-8")}"

        val hits = JSONObject(httpGet(url)).getJSONArray("hits")
        val out = mutableListOf<ModrinthHit>()
        for (i in 0 until hits.length()) {
            val o = hits.getJSONObject(i)
            out.add(ModrinthHit(o.getString("project_id"), o.getString("title"), o.optString("description", ""), o.optString("author", "Unknown"), o.optInt("downloads", 0)))
        }
        return out
    }

    fun installModrinth(ctx: Context, profileId: String, projectId: String, projectType: String, mcVersion: String): String {
        val verUrl = if (projectType == "mod") {
            "https://api.modrinth.com/v2/project/$projectId/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%22$mcVersion%22%5D"
        } else {
            "https://api.modrinth.com/v2/project/$projectId/version?game_versions=%5B%22$mcVersion%22%5D"
        }
        var arr = JSONArray(httpGet(verUrl))
        if (arr.length() == 0) arr = JSONArray(httpGet("https://api.modrinth.com/v2/project/$projectId/version"))
        if (arr.length() == 0) throw RuntimeException("No downloadable files found")

        val fileObj = arr.getJSONObject(0).getJSONArray("files").getJSONObject(0)
        val fileName = fileObj.getString("filename")
        downloadBinary(fileObj.getString("url"), File(folderForType(ctx, profileId, projectType), fileName))
        return fileName
    }

    fun listInstalled(ctx: Context, profileId: String, type: String): List<File> {
        if (type == "mod") ensureZeinClientBundled(ctx, profileId)
        val dir = folderForType(ctx, profileId, type)
        return dir.listFiles()?.filter { it.isFile }?.sortedBy { it.name.lowercase() } ?: emptyList()
    }

    fun prepareProfileFiles(
        ctx: Context,
        profile: ZeinProfile,
        versions: List<McVersionItem>,
        onProgress: (Int, String) -> Unit,
        onLog: (String) -> Unit
    ) {
        val dir = instanceDir(ctx, profile.id)
        onProgress(15, "Installing built-in ZeinClient.jar...")
        ensureZeinClientBundled(ctx, profile.id)
        onLog("[ZEIN] Auto-installed built-in ZeinClient.jar")

        onProgress(35, "Checking Mojang manifest for ${profile.mcVersion}...")
        val match = versions.find { it.id == profile.mcVersion }
        if (match != null) {
            File(dir, "${profile.mcVersion}.json").writeText(httpGet(match.url))
            onLog("[MOJANG] Saved ${profile.mcVersion}.json")
        }

        if (profile.loader.equals("Fabric", true)) {
            onProgress(60, "Installing Fabric Loader & Fabric API...")
            runCatching {
                val loaders = JSONArray(httpGet("https://meta.fabricmc.net/v2/versions/loader/${profile.mcVersion}"))
                if (loaders.length() > 0) {
                    val loaderVer = loaders.getJSONObject(0).getJSONObject("loader").getString("version")
                    val fabProfile = httpGet("https://meta.fabricmc.net/v2/versions/loader/${profile.mcVersion}/$loaderVer/profile/json")
                    File(dir, "fabric-$loaderVer.json").writeText(fabProfile)
                    onLog("[FABRIC] Ready Fabric Loader $loaderVer")
                }
            }
            val modsDir = folderForType(ctx, profile.id, "mod")
            val hasFabApi = modsDir.listFiles()?.any { it.name.lowercase().startsWith("fabric-api") } == true
            if (!hasFabApi) {
                runCatching {
                    val fn = installModrinth(ctx, profile.id, "P7dR8mSH", "mod", profile.mcVersion)
                    onLog("[FABRIC] Auto-installed $fn")
                }
            }
        }
        onProgress(100, "Ready: ZeinClient.jar + ${listInstalled(ctx, profile.id, "mod").size} mods")
    }
}
