package com.myaistudio.app

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object AiApiClient {
    fun send(
        context: Context,
        server: String,
        path: String,
        imageUris: List<Uri>,
        prompt: String,
        accessToken: String
    ): JSONObject {
        val boundary = "----MyAIStudio${UUID.randomUUID()}"
        val connection = (URL(server.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30000
            readTimeout = 240000
            doOutput = true
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("x-app-token", accessToken)
        }

        try {
            DataOutputStream(connection.outputStream).use { output ->
                writeField(output, boundary, "prompt", prompt)
                imageUris.forEachIndexed { index, uri ->
                    val field = if (path.endsWith("/enhance") || path.endsWith("/animate")) "image" else "images"
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val extension = when (mime) {
                        "image/png" -> "png"
                        "image/webp" -> "webp"
                        else -> "jpg"
                    }
                    val name = "photo_${index + 1}.$extension"
                    output.writeBytes("--$boundary\r\n")
                    output.writeBytes("Content-Disposition: form-data; name=\"$field\"; filename=\"$name\"\r\n")
                    output.writeBytes("Content-Type: $mime\r\n\r\n")
                    context.contentResolver.openInputStream(uri)?.use { input -> input.copyTo(output) }
                        ?: throw IllegalStateException("Не удалось прочитать фотографию")
                    output.writeBytes("\r\n")
                }
                output.writeBytes("--$boundary--\r\n")
                output.flush()
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            val json = JSONObject(body)
            if (status !in 200..299) throw IllegalStateException(json.optString("error", "Ошибка AI-сервера ($status)"))
            return json
        } finally {
            connection.disconnect()
        }
    }

    private fun writeField(output: DataOutputStream, boundary: String, name: String, value: String) {
        output.writeBytes("--$boundary\r\n")
        output.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
        output.write(value.toByteArray(Charsets.UTF_8))
        output.writeBytes("\r\n")
    }
}
