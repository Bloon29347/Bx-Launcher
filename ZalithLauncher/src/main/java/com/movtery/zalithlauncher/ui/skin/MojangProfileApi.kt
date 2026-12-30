package com.movtery.zalithlauncher.ui.skin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.movtery.zalithlauncher.utils.path.UrlManager
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/** Official Minecraft services calls for the skin and capes of a premium account. */
object MojangProfileApi {
    private const val PROFILE = "https://api.minecraftservices.com/minecraft/profile"

    class SessionExpiredException : IOException()
    data class Skin(val url: String, val slim: Boolean, val active: Boolean)
    data class Cape(val id: String, val name: String, val url: String, val active: Boolean)
    data class Profile(val skins: List<Skin>, val capes: List<Cape>)

    private val client by lazy { UrlManager.createOkHttpClient() }

    private fun send(token: String, builder: Request.Builder): String {
        val request = builder.header("Authorization", "Bearer $token").build()
        client.newCall(request).execute().use { response ->
            if (response.code == 401) throw SessionExpiredException()
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            return response.body?.string().orEmpty()
        }
    }

    private fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> =
        if (this == null) emptyList() else (0 until length()).map { transform(getJSONObject(it)) }

    private fun secure(url: String) = url.replaceFirst("http://", "https://")

    fun profile(token: String): Profile {
        val json = JSONObject(send(token, Request.Builder().url(PROFILE)))
        return Profile(
            json.optJSONArray("skins").mapObjects {
                Skin(secure(it.getString("url")), it.optString("variant") == "SLIM", it.optString("state") == "ACTIVE")
            },
            json.optJSONArray("capes").mapObjects {
                Cape(it.getString("id"), it.optString("alias"), secure(it.getString("url")), it.optString("state") == "ACTIVE")
            }
        )
    }

    fun uploadSkin(token: String, png: ByteArray, slim: Boolean) {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("variant", if (slim) "slim" else "classic")
            .addFormDataPart("file", "skin.png", png.toRequestBody("image/png".toMediaType()))
            .build()
        send(token, Request.Builder().url("$PROFILE/skins").post(body))
    }

    /** Equips a cape, or hides it when [capeId] is null. */
    fun setCape(token: String, capeId: String?) {
        val builder = Request.Builder().url("$PROFILE/capes/active")
        if (capeId == null) builder.delete()
        else builder.put(JSONObject().put("capeId", capeId).toString().toRequestBody("application/json".toMediaType()))
        send(token, builder)
    }

    fun image(url: String): Bitmap? {
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.byteStream()?.let { BitmapFactory.decodeStream(it) }
        }
    }
}
