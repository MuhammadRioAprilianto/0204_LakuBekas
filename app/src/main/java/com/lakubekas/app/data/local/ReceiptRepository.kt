package com.lakubekas.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.content.res.ResourcesCompat
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.data.model.Transaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** Berkas nota yang tersimpan di filesDir/receipts/. */
data class ReceiptFile(
    val name: String,
    val code: String,
    val sizeBytes: Long,
    val modifiedAt: Long,
)

/**
 * Nota transaksi PDF (SRS 3.13):
 * - REQ-FILE-04: dibuat dengan PdfDocument dan disimpan ke filesDir/receipts/<kode>.pdf
 * - REQ-FILE-05: dibaca ulang dengan PdfRenderer untuk pratinjau
 * - REQ-FILE-06: dapat dihapus dari menu "Dokumen Saya"
 */
class ReceiptRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dir = File(context.filesDir, "receipts")

    suspend fun create(trx: Transaction): ApiResult<ReceiptFile> = io {
        dir.mkdirs()
        val file = File(dir, "${trx.code}.pdf")
        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
            drawReceipt(page.canvas, trx)
            document.finishPage(page)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally {
            document.close()
        }
        ApiResult.Success(file.toReceipt())
    }

    suspend fun list(): ApiResult<List<ReceiptFile>> = io {
        val files = dir.listFiles { f -> f.isFile && f.extension == "pdf" }.orEmpty()
            .map { it.toReceipt() }
            .sortedByDescending { it.modifiedAt }
        ApiResult.Success(files)
    }

    fun exists(code: String): Boolean = File(dir, "$code.pdf").exists()

    /** File nota untuk dibagikan lewat FileProvider. */
    fun file(name: String): File? = safeFile(name)?.takeIf { it.exists() }

    suspend fun delete(name: String): ApiResult<Unit> = io {
        safeFile(name)?.delete()
        ApiResult.Success(Unit)
    }

    /** Membaca halaman PDF menjadi bitmap selebar [widthPx] (REQ-FILE-05). */
    suspend fun render(name: String, widthPx: Int): ApiResult<List<Bitmap>> = io {
        val file = safeFile(name)?.takeIf { it.exists() }
            ?: return@io ApiResult.Error(UiText.Res(R.string.receipt_not_found))
        val bitmaps = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                (0 until renderer.pageCount).map { index ->
                    renderer.openPage(index).use { page ->
                        val height = widthPx * page.height / page.width
                        Bitmap.createBitmap(widthPx, height, Bitmap.Config.ARGB_8888).also { bitmap ->
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }
                }
            }
        }
        ApiResult.Success(bitmaps)
    }

    // ---------------------------------------------------------------------------------------------

    private fun drawReceipt(canvas: android.graphics.Canvas, trx: Transaction) {
        val regular = font(R.font.urbanist_medium, Typeface.NORMAL)
        val bold = font(R.font.urbanist_extrabold, Typeface.BOLD)
        val ink = Color.rgb(16, 16, 16)
        val muted = Color.rgb(97, 97, 97)
        val line = Paint().apply { color = Color.rgb(224, 224, 224); strokeWidth = 1f }
        fun paint(size: Float, typeface: Typeface, color: Int = ink) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = size
            this.typeface = typeface
            this.color = color
        }

        val left = 32f
        val right = PAGE_WIDTH - 32f
        var y = 48f

        // Logo: lingkaran hitam berisi "LB" + nama aplikasi
        canvas.drawCircle(left + 18f, y - 6f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
        val logoText = paint(13f, bold, Color.WHITE).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("LB", left + 18f, y - 1.5f, logoText)
        canvas.drawText(appContext.getString(R.string.app_name), left + 46f, y - 8f, paint(16f, bold))
        canvas.drawText(appContext.getString(R.string.app_tagline), left + 46f, y + 6f, paint(9f, regular, muted))

        y += 40f
        canvas.drawText(appContext.getString(R.string.receipt_title), left, y, paint(20f, bold))
        y += 18f
        canvas.drawText(trx.code, left, y, paint(11f, regular, muted))
        y += 14f
        canvas.drawLine(left, y, right, y, line)
        y += 22f

        val label = paint(9.5f, regular, muted)
        val value = paint(10.5f, bold)
        val rows = listOf(
            R.string.receipt_date to DateFormats.dateTime(trx.createdAt),
            R.string.receipt_status to appContext.getString(Labels.transactionStatus(trx.status)),
            R.string.receipt_item to trx.product.title,
            R.string.receipt_condition to appContext.getString(Labels.condition(trx.product.condition)),
            R.string.receipt_seller to trx.seller.name,
            R.string.receipt_buyer to trx.buyer.name,
            R.string.receipt_handover to appContext.getString(Labels.handover(trx.handoverMethod)),
            R.string.receipt_payment to appContext.getString(Labels.payment(trx.paymentMethod)),
            R.string.receipt_schedule to DateFormats.dateTime(trx.meetingTime),
            R.string.receipt_address to trx.addressSnapshot,
        )
        val valueX = left + 110f
        rows.forEach { (labelRes, text) ->
            canvas.drawText(appContext.getString(labelRes), left, y, label)
            val lines = wrap(text, value, right - valueX)
            lines.forEachIndexed { index, part -> canvas.drawText(part, valueX, y + index * 14f, value) }
            y += 14f * lines.size + 8f
        }

        y += 6f
        canvas.drawLine(left, y, right, y, line)
        y += 28f
        canvas.drawText(appContext.getString(R.string.receipt_final_price), left, y, paint(11f, regular, muted))
        val price = paint(20f, bold).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(Formatters.rupiah(trx.finalPrice), right, y + 2f, price)
        y += 26f
        canvas.drawLine(left, y, right, y, line)

        var footerY = PAGE_HEIGHT - 70f
        val small = paint(8.5f, regular, muted)
        wrap(appContext.getString(R.string.receipt_disclaimer), small, right - left).forEach {
            canvas.drawText(it, left, footerY, small)
            footerY += 12f
        }
        canvas.drawText(
            appContext.getString(R.string.receipt_generated, DateFormats.dateTime(DateFormats.now())),
            left,
            footerY + 4f,
            small,
        )
    }

    /** Memecah teks panjang menjadi beberapa baris sesuai lebar yang tersedia. */
    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines += current
                current = word
            }
        }
        if (current.isNotEmpty()) lines += current
        return lines.ifEmpty { listOf("-") }
    }

    private fun font(resId: Int, fallbackStyle: Int): Typeface =
        runCatching { ResourcesCompat.getFont(appContext, resId) }.getOrNull()
            ?: Typeface.create(Typeface.DEFAULT, fallbackStyle)

    private fun File.toReceipt() = ReceiptFile(
        name = name,
        code = nameWithoutExtension,
        sizeBytes = length(),
        modifiedAt = lastModified(),
    )

    /** Mencegah nama file berisi path (misalnya ../) keluar dari folder receipts. */
    private fun safeFile(name: String): File? =
        if (name.matches(Regex("[A-Za-z0-9_.-]+\\.pdf"))) File(dir, name) else null

    private suspend fun <T> io(block: suspend () -> ApiResult<T>): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ApiResult.Error(UiText.Res(R.string.error_file_write))
        } catch (e: SecurityException) {
            ApiResult.Error(UiText.Res(R.string.error_file_write))
        }
    }

    companion object {
        /** Ukuran A5 dalam point (1/72 inci). */
        private const val PAGE_WIDTH = 420
        private const val PAGE_HEIGHT = 595
    }
}
