package com.nutrigpt.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Api {
    suspend fun request(base:String, token:String, data:JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val url=URL(base.trimEnd('/')+"/analyze")
        require(url.protocol=="https" || (url.protocol=="http" && url.host in setOf("127.0.0.1","localhost","10.0.2.2"))) { "HTTPS veya USB yerel bağlantısı kullan." }
        require(token.isNotBlank()){ "Sunucu erişim kodunu gir." }
        val conn=url.openConnection() as HttpURLConnection
        try {
            conn.instanceFollowRedirects=false; conn.requestMethod="POST"; conn.connectTimeout=10000; conn.readTimeout=90000; conn.doOutput=true
            conn.setRequestProperty("Content-Type","application/json; charset=UTF-8"); conn.setRequestProperty("Authorization","Bearer $token")
            conn.outputStream.use{it.write(data.toString().toByteArray(Charsets.UTF_8))}
            val status=conn.responseCode
            val body=(if(status in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use{it.readText()} ?: "{}"
            val result=JSONObject(body)
            check(status in 200..299){result.optString("error","Sunucu hatası: $status")}
            result
        } finally {conn.disconnect()}
    }
}
