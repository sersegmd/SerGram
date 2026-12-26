package com.sergram.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class SerGramRepository(private val context: Context) {

    fun loadFeatures(): List<FeatureItem> {
        val text = readAsset("features.json") ?: return emptyList()
        val array = JSONArray(text)
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    FeatureItem(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        status = obj.getString("status"),
                        details = obj.optString("details", ""),
                        category = obj.getString("category"),
                        origin = obj.getString("origin")
                    )
                )
            }
        }
    }

    fun loadChangelogs(): List<ChangelogRelease> {
        val text = readAsset("changelogs.json") ?: return emptyList()
        val array = JSONArray(text)
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    ChangelogRelease(
                        id = obj.getString("id"),
                        date = obj.getString("date"),
                        en = obj.getJSONArray("en").toStringList(),
                        uk = obj.getJSONArray("uk").toStringList()
                    )
                )
            }
        }
    }

    fun loadGrantsCatalog(): GrantsCatalog {
        val text = readAsset("grants.json")
            ?: return GrantsCatalog(1, emptyList(), emptyList(), emptyList(), emptyList())
        val obj = JSONObject(text)
        val grantsArr = obj.getJSONArray("grants")
        val grants = buildList(grantsArr.length()) {
            for (i in 0 until grantsArr.length()) {
                val g = grantsArr.getJSONObject(i)
                add(
                    GrantItem(
                        name = g.getString("name"),
                        scopes = g.optString("scopes", "none"),
                        tier = g.optString("tier", "neutral"),
                        tierWhenUnscoped = g.optString("tierWhenUnscoped", g.optString("tier", "neutral")),
                        description = g.optString("description", ""),
                        refusesTakeover = g.optBoolean("refusesTakeover", false),
                        values = g.optJSONArray("values")?.toStringList().orEmpty()
                    )
                )
            }
        }
        return GrantsCatalog(
            pluginApi = obj.optInt("pluginApi", 1),
            takeoverPrefixes = obj.optJSONArray("takeoverPrefixes")?.toStringList().orEmpty(),
            takeoverNames = obj.optJSONArray("takeoverNames")?.toStringList().orEmpty(),
            undeliverableUpdates = obj.optJSONArray("undeliverableUpdates")?.toStringList().orEmpty(),
            grants = grants
        )
    }

    fun loadRepoMeta(): RepoMeta {
        val text = readAsset("repo_meta.json")
            ?: return RepoMeta("13.4.6", 0, emptyList(), ScannerMeta("1.1.0", emptyMap()))
        val obj = JSONObject(text)
        val areasArr = obj.optJSONArray("patchAreas") ?: JSONArray()
        val areas = buildList(areasArr.length()) {
            for (i in 0 until areasArr.length()) {
                val a = areasArr.getJSONObject(i)
                add(PatchAreaStat(a.getString("area"), a.getInt("count")))
            }
        }
        val scannerObj = obj.optJSONObject("scanner") ?: JSONObject()
        val digests = linkedMapOf<String, String>()
        var version = "1.1.0"
        val keys = scannerObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = scannerObj.getString(k)
            if (k == "version") {
                version = v
            } else {
                digests[k] = v
            }
        }
        return RepoMeta(
            versionName = obj.optString("versionName", "13.4.6"),
            totalPatches = obj.optInt("totalPatches", 0),
            patchAreas = areas,
            scanner = ScannerMeta(version, digests)
        )
    }

    private fun readAsset(name: String): String? = runCatching {
        context.assets.open(name).bufferedReader().use { it.readText() }
    }.getOrNull()

    private fun JSONArray.toStringList(): List<String> = buildList(length()) {
        for (i in 0 until length()) {
            add(optString(i))
        }
    }
}
