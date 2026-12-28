package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.ChannelEqState
import com.example.audio.ChannelSourceType
import com.example.audio.ChannelState
import com.example.audio.MasterState
import com.example.audio.SavedScene
import com.example.audio.ToneWaveType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.sceneDataStore by preferencesDataStore(name = "nadadesk_scenes")

/**
 * Local DataStore persistence for saved analog mixer console scenes (including
 * every channel's 3-band EQ, gain, pan, aux send, fader, mute/solo, and master bus).
 */
class ScenePreferences(private val context: Context) {
    private val scenesKey = stringPreferencesKey("saved_scenes_json")

    val savedScenes: Flow<List<SavedScene>> = context.sceneDataStore.data.map { prefs ->
        val raw = prefs[scenesKey] ?: return@map emptyList()
        decodeScenes(raw)
    }

    suspend fun saveScenes(scenes: List<SavedScene>) {
        val encoded = encodeScenes(scenes)
        context.sceneDataStore.edit { prefs ->
            prefs[scenesKey] = encoded
        }
    }

    private fun encodeScenes(scenes: List<SavedScene>): String {
        val root = JSONArray()
        scenes.forEach { scene ->
            val obj = JSONObject()
            obj.put("id", scene.id)
            obj.put("name", scene.name)
            val chArr = JSONArray()
            scene.channels.forEach { ch ->
                val c = JSONObject()
                c.put("id", ch.id)
                c.put("number", ch.number)
                c.put("name", ch.name)
                c.put("source", ch.source.name)
                c.put("gainDb", ch.gainDb.toDouble())
                c.put("eqHighDb", ch.eq.highDb.toDouble())
                c.put("eqMidDb", ch.eq.midDb.toDouble())
                c.put("eqLowDb", ch.eq.lowDb.toDouble())
                c.put("eqBypass", ch.eq.bypassed)
                c.put("pan", ch.pan.toDouble())
                c.put("aux", ch.auxSend.toDouble())
                c.put("fader", ch.fader.toDouble())
                c.put("muted", ch.muted)
                c.put("solo", ch.solo)
                chArr.put(c)
            }
            obj.put("channels", chArr)
            val m = JSONObject()
            m.put("fader", scene.master.fader.toDouble())
            m.put("satEnabled", scene.master.saturationEnabled)
            m.put("satDrive", scene.master.saturationDrive.toDouble())
            m.put("reverb", scene.master.reverbReturn.toDouble())
            m.put("bpm", scene.master.bpm)
            m.put("toneType", scene.master.toneType.name)
            obj.put("master", m)
            root.put(obj)
        }
        return root.toString()
    }

    private fun decodeScenes(raw: String): List<SavedScene> {
        return try {
            val root = JSONArray(raw)
            buildList {
                for (i in 0 until root.length()) {
                    val obj = root.getJSONObject(i)
                    val chArr = obj.getJSONArray("channels")
                    val channels = buildList {
                        for (j in 0 until chArr.length()) {
                            val c = chArr.getJSONObject(j)
                            val source = runCatching {
                                ChannelSourceType.valueOf(c.getString("source"))
                            }.getOrDefault(ChannelSourceType.DRUM)
                            add(
                                ChannelState(
                                    id = c.getInt("id"),
                                    number = c.getInt("number"),
                                    name = c.getString("name"),
                                    source = source,
                                    gainDb = c.optDouble("gainDb", 0.0).toFloat(),
                                    eq = ChannelEqState(
                                        highDb = c.optDouble("eqHighDb", 0.0).toFloat(),
                                        midDb = c.optDouble("eqMidDb", 0.0).toFloat(),
                                        lowDb = c.optDouble("eqLowDb", 0.0).toFloat(),
                                        bypassed = c.optBoolean("eqBypass", false),
                                    ),
                                    pan = c.optDouble("pan", 0.0).toFloat(),
                                    auxSend = c.optDouble("aux", 0.1).toFloat(),
                                    fader = c.optDouble("fader", 0.78).toFloat(),
                                    muted = c.optBoolean("muted", false),
                                    solo = c.optBoolean("solo", false),
                                )
                            )
                        }
                    }
                    val m = obj.getJSONObject("master")
                    val tone = runCatching {
                        ToneWaveType.valueOf(m.optString("toneType", ToneWaveType.PINK_NOISE.name))
                    }.getOrDefault(ToneWaveType.PINK_NOISE)
                    add(
                        SavedScene(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            channels = channels,
                            master = MasterState(
                                fader = m.optDouble("fader", 0.78).toFloat(),
                                saturationEnabled = m.optBoolean("satEnabled", true),
                                saturationDrive = m.optDouble("satDrive", 0.3).toFloat(),
                                reverbReturn = m.optDouble("reverb", 0.4).toFloat(),
                                bpm = m.optInt("bpm", 112),
                                toneType = tone,
                            ),
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
