package io.github.iwillcodesomething.deleter

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/**
 * Tanı paketini paylaşma penceresine dosya olarak veren küçük sağlayıcı.
 * Dışa açık değildir; yalnızca paylaşım sırasında verilen geçici okuma izniyle, yalnızca tek bir
 * dosyayı (maskeli tanı paketi) okutur. Yazma, silme, listeleme yoktur.
 */
class PaketSaglayici : ContentProvider() {
    companion object {
        const val KLASOR = "tani"
        const val DOSYA = "deleter-tani-paketi.txt"

        fun uri(c: Context): Uri = Uri.parse("content://${c.packageName}.paket/$DOSYA")
    }

    private fun dosya(uri: Uri): File {
        if (uri.lastPathSegment != DOSYA) throw FileNotFoundException(uri.toString())
        val c = context ?: throw FileNotFoundException(uri.toString())
        val f = File(File(c.filesDir, KLASOR), DOSYA)
        if (!f.exists()) throw FileNotFoundException(uri.toString())
        return f
    }

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String = "text/plain"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw SecurityException("Yalnızca okunur.")
        return ParcelFileDescriptor.open(dosya(uri), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val f = dosya(uri)
        val sutunlar = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val c = MatrixCursor(sutunlar)
        c.addRow(sutunlar.map { s ->
            when (s) {
                OpenableColumns.DISPLAY_NAME -> DOSYA
                OpenableColumns.SIZE -> f.length()
                else -> null
            }
        }.toTypedArray())
        return c
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
