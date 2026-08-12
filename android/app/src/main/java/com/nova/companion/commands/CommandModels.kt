package com.nova.companion.commands

import org.json.JSONObject

/**
 * Data representation of an incoming command from NOVA Backend.
 */
data class AndroidCommandData(
    val id: String,
    val tool: String,
    val arguments: Map<String, String> = emptyMap(),
    val createdAt: Long = 0,
    val expiresAt: Long = 0
) {
    companion object {
        fun fromJson(jsonStr: String): AndroidCommandData? {
            return try {
                val json = JSONObject(jsonStr)
                val id = json.optString("id", "")
                val tool = json.optString("tool", "")
                val createdAt = json.optLong("createdAt", 0)
                val expiresAt = json.optLong("expiresAt", 0)

                val argsMap = mutableMapOf<String, String>()
                val argsObj = json.optJSONObject("arguments")
                if (argsObj != null) {
                    val keys = argsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        argsMap[key] = argsObj.optString(key, "")
                    }
                }

                if (id.isEmpty() || tool.isEmpty()) null
                else AndroidCommandData(id, tool, argsMap, createdAt, expiresAt)
            } catch (e: Exception) {
                null
            }
        }
    }
}

/**
 * Data representation of execution result returned to NOVA Backend.
 */
data class AndroidCommandResultData(
    val id: String,
    val success: Boolean,
    val tool: String,
    val message: String
) {
    fun toJson(): String {
        val json = JSONObject()
        json.put("id", id)
        json.put("success", success)
        json.put("tool", tool)
        json.put("message", message)
        return json.toString()
    }
}
