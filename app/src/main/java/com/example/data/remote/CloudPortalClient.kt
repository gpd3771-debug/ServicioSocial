package com.example.data.remote

import com.example.BuildConfig
import com.example.data.compression.LzString
import com.example.data.model.Alumno
import com.example.data.model.CloudDb
import com.example.data.model.Evidencia
import com.example.data.model.EvidenciaEstado
import com.example.data.model.PortalUrlHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

class MissingApiKeysException(message: String) : IOException(message)

class CloudPortalClient(private val httpClient: OkHttpClient) {

    private val binId: String get() = BuildConfig.JSONBIN_BIN_ID
    private val jsonBinUrl: String get() = "https://api.jsonbin.io/v3/b/$binId"

    private fun requireJsonBinKey(): String {
        val key = BuildConfig.JSONBIN_MASTER_KEY.trim()
        if (key.isEmpty() || key == "MY_JSONBIN_MASTER_KEY") {
            throw MissingApiKeysException(
                "Falta configurar JSONBIN_MASTER_KEY en el panel de Secrets de AI Studio."
            )
        }
        return key
    }

    private fun requireImgBbKey(): String {
        val key = BuildConfig.IMGBB_API_KEY.trim()
        if (key.isEmpty() || key == "MY_IMGBB_API_KEY") {
            throw MissingApiKeysException(
                "Falta configurar IMGBB_API_KEY en el panel de Secrets de AI Studio."
            )
        }
        return key
    }

    fun hasConfiguredKeys(): Boolean {
        val jb = BuildConfig.JSONBIN_MASTER_KEY.trim()
        val ib = BuildConfig.IMGBB_API_KEY.trim()
        return jb.isNotEmpty() && jb != "MY_JSONBIN_MASTER_KEY" &&
            ib.isNotEmpty() && ib != "MY_IMGBB_API_KEY"
    }

    suspend fun fetchCloudDb(): CloudDb = withContext(Dispatchers.IO) {
        val masterKey = requireJsonBinKey()
        val request = Request.Builder()
            .url("$jsonBinUrl/latest")
            .get()
            .header("X-Master-Key", masterKey)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Error al leer JSONbin (${response.code}): $bodyStr")
            }
            val root = JSONObject(bodyStr)
            val record = root.optJSONObject("record") ?: JSONObject()
            parseRecord(record)
        }
    }

    suspend fun saveCloudDb(db: CloudDb) = withContext(Dispatchers.IO) {
        val masterKey = requireJsonBinKey()
        val compact = serializeCompact(db)
        val compressed = LzString.compressToUTF16(compact.toString())
        val payload = JSONObject().put("z", compressed).toString()

        val request = Request.Builder()
            .url(jsonBinUrl)
            .put(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Content-Type", "application/json")
            .header("X-Master-Key", masterKey)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Error al guardar en JSONbin (${response.code}): $bodyStr")
            }
        }
    }

    suspend fun uploadImageToImgBb(imageFile: File): String = withContext(Dispatchers.IO) {
        val apiKey = requireImgBbKey()
        val fileBody = imageFile.asRequestBody("image/jpeg".toMediaType())
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("image", imageFile.name, fileBody)
            .build()

        val request = Request.Builder()
            .url("https://api.imgbb.com/1/upload?key=$apiKey")
            .post(multipart)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Error al subir imagen a ImgBB (${response.code})")
            }
            val json = JSONObject(bodyStr)
            if (!json.optBoolean("success", false)) {
                throw IOException("ImgBB rechazó la imagen")
            }
            val data = json.optJSONObject("data")
                ?: throw IOException("Respuesta inválida de ImgBB")
            data.optString("url").takeIf { it.isNotBlank() }
                ?: throw IOException("ImgBB no devolvió URL de imagen")
        }
    }

    private fun parseRecord(record: JSONObject): CloudDb {
        val compressed = record.optString("z", "")
        if (compressed.isNotEmpty()) {
            val decompressed = LzString.decompressFromUTF16(compressed)
            if (decompressed.isNullOrBlank()) {
                return CloudDb(mutableMapOf(), mutableListOf())
            }
            val compact = JSONObject(decompressed)
            val alumnosMap = mutableMapOf<String, Alumno>()
            val aObj = compact.optJSONObject("a")
            if (aObj != null) {
                val keys = aObj.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val arr = aObj.optJSONArray(id) ?: continue
                    val nombre = arr.optString(0, "")
                    val apPat = arr.optString(1, "")
                    val apMat = arr.optString(2, "")
                    val grado = arr.optString(3, "")
                    val seccion = arr.optString(4, "")
                    val correo = arr.optString(5, "")
                    val foto = PortalUrlHelper.expandirFotoURL(arr.optString(6, ""))
                    alumnosMap[id] = Alumno(
                        id = id,
                        nombre = nombre,
                        apellidoPaterno = apPat,
                        apellidoMaterno = apMat,
                        nombreCompleto = "$nombre $apPat $apMat".trim(),
                        grado = grado,
                        seccion = seccion,
                        correo = correo,
                        fotoPerfil = foto
                    )
                }
            }

            val estados = listOf(
                EvidenciaEstado.PENDIENTE,
                EvidenciaEstado.APROBADA,
                EvidenciaEstado.RECHAZADA
            )
            val evidenciasList = mutableListOf<Evidencia>()
            val eArr = compact.optJSONArray("e")
            if (eArr != null) {
                for (i in 0 until eArr.length()) {
                    val arr = eArr.optJSONArray(i) ?: continue
                    val estadoIdx = arr.optInt(5, 0)
                    evidenciasList.add(
                        Evidencia(
                            id = arr.optString(0, ""),
                            alumnoId = arr.optString(1, ""),
                            fecha = arr.optString(2, ""),
                            descripcion = arr.optString(3, ""),
                            foto = PortalUrlHelper.expandirFotoURL(arr.optString(4, "")),
                            estado = estados.getOrElse(estadoIdx) { EvidenciaEstado.PENDIENTE },
                            horasAsignadas = arr.optInt(6, 0),
                            observaciones = arr.optString(7, ""),
                            evaluadoPor = arr.optString(8, ""),
                            timestamp = arr.optLong(9, 0L)
                        )
                    )
                }
            }
            return CloudDb(alumnosMap, evidenciasList)
        }

        // Legacy uncompressed fallback
        val alumnosMap = mutableMapOf<String, Alumno>()
        val alumnosObj = record.optJSONObject("alumnos")
        if (alumnosObj != null) {
            val keys = alumnosObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val obj = alumnosObj.optJSONObject(id) ?: continue
                val nombre = obj.optString("nombre", "")
                val apPat = obj.optString("apellidoPaterno", "")
                val apMat = obj.optString("apellidoMaterno", "")
                alumnosMap[id] = Alumno(
                    id = id,
                    nombre = nombre,
                    apellidoPaterno = apPat,
                    apellidoMaterno = apMat,
                    nombreCompleto = obj.optString("nombreCompleto", "$nombre $apPat $apMat".trim()),
                    grado = obj.optString("grado", ""),
                    seccion = obj.optString("seccion", ""),
                    correo = obj.optString("correo", ""),
                    fotoPerfil = PortalUrlHelper.expandirFotoURL(obj.optString("fotoPerfil", ""))
                )
            }
        }

        val evidenciasList = mutableListOf<Evidencia>()
        val evArr = record.optJSONArray("evidencias")
        if (evArr != null) {
            for (i in 0 until evArr.length()) {
                val obj = evArr.optJSONObject(i) ?: continue
                evidenciasList.add(
                    Evidencia(
                        id = obj.optString("id", ""),
                        alumnoId = obj.optString("alumnoId", ""),
                        fecha = obj.optString("fecha", ""),
                        descripcion = obj.optString("descripcion", ""),
                        foto = PortalUrlHelper.expandirFotoURL(obj.optString("foto", "")),
                        estado = EvidenciaEstado.fromRaw(obj.optString("estado", "pendiente")),
                        horasAsignadas = obj.optInt("horasAsignadas", 0),
                        observaciones = obj.optString("observaciones", ""),
                        evaluadoPor = obj.optString("evaluadoPor", ""),
                        timestamp = obj.optLong("timestamp", 0L)
                    )
                )
            }
        }
        return CloudDb(alumnosMap, evidenciasList)
    }

    private fun serializeCompact(db: CloudDb): JSONObject {
        val aObj = JSONObject()
        for ((id, al) in db.alumnos) {
            val arr = JSONArray().apply {
                put(al.nombre)
                put(al.apellidoPaterno)
                put(al.apellidoMaterno)
                put(al.grado)
                put(al.seccion)
                put(al.correo)
                put(PortalUrlHelper.acortarFotoURL(al.fotoPerfil))
            }
            aObj.put(id, arr)
        }

        val eArr = JSONArray()
        for (ev in db.evidencias) {
            val estadoIdx = when (ev.estado) {
                EvidenciaEstado.PENDIENTE -> 0
                EvidenciaEstado.APROBADA -> 1
                EvidenciaEstado.RECHAZADA -> 2
            }
            val arr = JSONArray().apply {
                put(ev.id)
                put(ev.alumnoId)
                put(ev.fecha)
                put(ev.descripcion)
                put(PortalUrlHelper.acortarFotoURL(ev.foto))
                put(estadoIdx)
                put(ev.horasAsignadas)
                put(ev.observaciones)
                put(ev.evaluadoPor)
                put(ev.timestamp)
            }
            eArr.put(arr)
        }

        return JSONObject().apply {
            put("a", aObj)
            put("e", eArr)
        }
    }
}
