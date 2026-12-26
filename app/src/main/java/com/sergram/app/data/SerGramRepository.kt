package com.sergram.app.data

import android.content.Context
import org.json.JSONArray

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
                        category = obj.getString("category")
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

    fun loadPermissions(): List<PermissionItem> {
        val text = readAsset("permissions.json") ?: return emptyList()
        val array = JSONArray(text)
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    PermissionItem(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        tier = obj.getString("tier"),
                        description = obj.optString("description", "")
                    )
                )
            }
        }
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
