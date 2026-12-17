package com.dusk0382.cecosesolaprecios.data.remote

import android.content.Context
import com.dusk0382.cecosesolaprecios.data.remote.dto.GraphqlEnvelope
import com.dusk0382.cecosesolaprecios.data.remote.dto.PreciosRepoDto
import com.dusk0382.cecosesolaprecios.data.remote.dto.validar
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/** Clientes HTTP con kotlinx-serialization puro, sin Retrofit. */
class HttpClients(context: Context, val jsonFormat: Json) {

    /** Cache HTTP en disco, compartida por mirror e imágenes (Coil usa `fast`). */
    private val cacheHttp = Cache(context.cacheDir.resolve("http_cache"), 32L * 1024 * 1024)

    /** Cliente rápido para mirror e imágenes. */
    val fast = OkHttpClient.Builder()
        .cache(cacheHttp)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        // Sin callTimeout, una conexión colgada espera los 10 min de WorkManager.
        .callTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /** La API oficial tarda 7–40 s; sin reintentos agresivos. */
    val slow: OkHttpClient = fast.newBuilder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()
}

/** Código HTTP visible para que el worker distinga 5xx/red de 404 permanente. */
class HttpStatusException(val code: Int, val url: String) :
    java.io.IOException("HTTP $code en $url")

class RepoApi(private val client: HttpClients) {

    fun getPrecios(): PreciosRepoDto {
        val request = Request.Builder().url(URL).get().build()
        return client.fast.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw HttpStatusException(resp.code, URL)
            val body = resp.body?.string()
                ?: throw java.io.IOException("HTTP ${resp.code} con cuerpo vacío en $URL")
            client.jsonFormat.decodeFromString(PreciosRepoDto.serializer(), body).validar()
        }
    }

    companion object {
        const val URL = "https://raw.githubusercontent.com/dusk0382/cecosesola-data/main/precios.json"
    }
}

class OfficialApi(private val client: HttpClients) {

    /** Devuelve `data.downloadFile`; lanza si falla y el worker decide si reintentar. */
    fun downloadFile(): String {
        val body = GraphQL_BODY.toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(URL).post(body).build()
        return client.slow.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw HttpStatusException(resp.code, URL)
            val text = resp.body?.string()
                ?: throw java.io.IOException("HTTP ${resp.code} con cuerpo vacío en $URL")
            client.jsonFormat.decodeFromString(GraphqlEnvelope.serializer(), text)
                .data?.downloadFile
                ?: throw java.io.IOException("el envelope vino sin data.downloadFile")
        }
    }

    companion object {
        const val URL = "https://kana.imk.cecosesola.coop/graphql"
        const val GraphQL_BODY = """{"query":"query { downloadFile }"}"""
    }
}
