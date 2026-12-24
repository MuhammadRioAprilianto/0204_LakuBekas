package com.lakubekas.app.data.local

import android.content.Context
import android.net.Uri
import com.lakubekas.app.R
import com.lakubekas.app.core.file.ImageCompressor
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.util.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.UUID

/** Isi draf iklan yang disimpan sebagai file JSON (REQ-FILE-01). Foto berupa nama file di drafts/img/. */
@Serializable
data class AdDraft(
    val id: String,
    val savedAt: Long,
    val title: String = "",
    val categoryId: Int? = null,
    val categoryName: String? = null,
    val condition: String? = null,
    val price: String = "",
    val isNegotiable: Boolean = true,
    val description: String = "",
    val cityName: String = "",
    val photos: List<String> = emptyList(),
)

/**
 * Draf iklan di penyimpanan internal (SRS 3.13):
 * - filesDir/drafts/<id>.json berisi data formulir
 * - filesDir/drafts/img/ berisi salinan foto (sudah dikompresi)
 * Maksimal 10 draf. Semua operasi berjalan di Dispatchers.IO (REQ-FILE-08).
 */
class DraftRepository(context: Context, private val json: Json) {

    private val appContext = context.applicationContext
    private val dir = File(context.filesDir, "drafts")
    private val imgDir = File(dir, "img")

    /** REQ-FILE-02: daftar draf, terbaru di atas. */
    suspend fun list(): ApiResult<List<AdDraft>> = io {
        val drafts = dir.listFiles { file -> file.isFile && file.extension == "json" }
            .orEmpty()
            .mapNotNull { file -> runCatching { json.decodeFromString(AdDraft.serializer(), file.readText()) }.getOrNull() }
            .sortedByDescending { it.savedAt }
        ApiResult.Success(drafts)
    }

    suspend fun get(id: String): ApiResult<AdDraft> = io {
        val file = draftFile(id)
        if (!file.exists()) {
            ApiResult.Error(UiText.Res(R.string.draft_not_found))
        } else {
            ApiResult.Success(json.decodeFromString(AdDraft.serializer(), file.readText()))
        }
    }

    /**
     * Menyimpan draf baru atau menimpa draf [AdDraft.id] yang sudah ada.
     * @param photoUris foto di formulir (content://, file:// kamera, atau file draf yang sudah tersimpan)
     */
    suspend fun save(draft: AdDraft, photoUris: List<String>, isNew: Boolean): ApiResult<AdDraft> = io {
        if (isNew && countDrafts() >= MAX_DRAFTS) {
            return@io ApiResult.Error(UiText.Res(R.string.draft_limit, listOf(MAX_DRAFTS)))
        }
        imgDir.mkdirs()
        val previous = if (isNew) emptyList() else readPhotos(draft.id)
        val names = photoUris.map { uri ->
            draftPhotoName(uri) ?: ImageCompressor.compress(appContext, Uri.parse(uri), imgDir).name
        }
        val saved = draft.copy(photos = names, savedAt = System.currentTimeMillis())
        draftFile(saved.id).writeText(json.encodeToString(AdDraft.serializer(), saved))
        // Foto lama yang tidak dipakai lagi dihapus
        previous.filterNot { it in names }.forEach { File(imgDir, it).delete() }
        ApiResult.Success(saved)
    }

    /** REQ-FILE-03: hapus draf beserta fotonya. */
    suspend fun delete(id: String): ApiResult<Unit> = io {
        readPhotos(id).forEach { File(imgDir, it).delete() }
        draftFile(id).delete()
        ApiResult.Success(Unit)
    }

    /** URI file foto draf untuk ditampilkan atau diunggah. */
    fun photoUri(name: String): String = Uri.fromFile(File(imgDir, name)).toString()

    fun newId(): String = UUID.randomUUID().toString()

    private fun countDrafts(): Int = dir.listFiles { file -> file.extension == "json" }?.size ?: 0

    private fun readPhotos(id: String): List<String> =
        runCatching { json.decodeFromString(AdDraft.serializer(), draftFile(id).readText()).photos }.getOrDefault(emptyList())

    /** Nama file bila [uri] sudah menunjuk ke foto di drafts/img/ (tidak perlu disalin ulang). */
    private fun draftPhotoName(uri: String): String? {
        val parsed = Uri.parse(uri)
        if (parsed.scheme != "file") return null
        val file = File(parsed.path ?: return null)
        return if (file.parentFile?.canonicalPath == imgDir.canonicalPath && file.exists()) file.name else null
    }

    private fun draftFile(id: String): File {
        require(id.matches(Regex("[A-Za-z0-9-]+"))) { "id draf tidak valid" }
        return File(dir, "$id.json")
    }

    private suspend fun <T> io(block: suspend () -> ApiResult<T>): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            dir.mkdirs()
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ApiResult.Error(UiText.Res(R.string.error_file_write))
        } catch (e: IllegalArgumentException) {
            ApiResult.Error(UiText.Res(R.string.draft_not_found))
        } catch (e: SecurityException) {
            ApiResult.Error(UiText.Res(R.string.error_image_read))
        }
    }

    companion object {
        const val MAX_DRAFTS = 10
    }
}
