package com.movtery.zalithlauncher.gdworld

import org.json.JSONArray
import org.json.JSONObject

internal data class GdProfile(
    val id: String,
    val title: String,
    val directory: String,
    val minecraft: String,
    val loader: String,
    val address: String
) {
    // Preserve the original test installation, including local worlds.
    val versionName: String
        get() {
            val base = "GDWorld-$minecraft-$loader"
            return if (directory == "GDWorldTest") base else "$base-${id.replace("-", "").lowercase()}"
        }

    companion object {
        private val version = Regex("[a-zA-Z0-9._-]+")
        private val uuid = Regex("[a-fA-F0-9]{32}")

        fun available(profiles: JSONArray): List<GdProfile> =
            (0 until profiles.length()).mapNotNull { profiles.optJSONObject(it)?.let(::parse) }

        private fun parse(profile: JSONObject): GdProfile? {
            val args = profile.optJSONArray("clientArgs") ?: return null
            val index = (0 until args.length() - 1).firstOrNull {
                args.optString(it) == "--fml.neoForgeVersion"
            } ?: return null
            val loader = args.optString(index + 1)
            val mc = profile.optString("version")
            val id = profile.optString("uuid")
            val directory = profile.optString("dir")
            if (!uuid.matches(id.replace("-", "")) || directory.isBlank() ||
                !version.matches(mc) || !version.matches(loader)) return null

            val servers = profile.optJSONArray("servers") ?: return null
            val entries = (0 until servers.length()).mapNotNull { servers.optJSONObject(it) }
            val server = entries.firstOrNull { it.optBoolean("isDefault") } ?: entries.firstOrNull() ?: return null
            val host = server.optString("serverAddress")
            val port = server.optInt("serverPort")
            if (host.isBlank() || port !in 1..65535) return null
            return GdProfile(id, profile.optString("title").ifBlank { directory }, directory, mc, loader, "$host:$port")
        }
    }
}
