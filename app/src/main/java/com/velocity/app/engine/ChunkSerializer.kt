package com.velocity.app.engine

import com.velocity.app.data.model.ChunkProgress
import com.velocity.app.data.model.ChunkState
import org.json.JSONArray
import org.json.JSONObject

object ChunkSerializer {
    fun encodeChunks(chunks: List<ChunkProgress>): String {
        val arr = JSONArray()
        for (c in chunks) {
            val obj = JSONObject()
            obj.put("i", c.index)
            obj.put("s", c.startByte)
            obj.put("e", c.endByte)
            obj.put("d", c.downloadedBytes)
            obj.put("st", c.state.name)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeChunks(json: String): List<ChunkProgress> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val state = runCatching {
                        ChunkState.valueOf(obj.optString("st", ChunkState.PENDING.name))
                    }.getOrDefault(ChunkState.PENDING)
                    add(
                        ChunkProgress(
                            index = obj.optInt("i", i),
                            startByte = obj.optLong("s", 0L),
                            endByte = obj.optLong("e", -1L),
                            downloadedBytes = obj.optLong("d", 0L),
                            state = state
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeHeaders(headers: Map<String, String>): String {
        val obj = JSONObject()
        headers.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    fun decodeHeaders(json: String): Map<String, String> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optString(k))
                }
            }
        }.getOrDefault(emptyMap())
    }
}
