package dev.komix.app.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.komix.app.data.SampleDocument
import dev.komix.core.model.CameraKeyframe
import dev.komix.core.model.CameraTour
import dev.komix.core.model.RectPt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareExporterTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun pngAndPdfShareFilesArePreparedAndExposedByFileProvider() {
        val page = SampleDocument.create()

        val png = ShareExporter.preparePng(context, page)
        val pdf = ShareExporter.preparePdf(context, page)

        assertTrue("PNG size=${png.length()}", png.length() > 100)
        assertTrue("PDF size=${pdf.length()}", pdf.length() > 100)
        val intent = ShareExporter.shareFile(context, png, ShareExporter.PNG_MIME)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals(ShareExporter.PNG_MIME, intent.type)
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        assertTrue(uri.toString().startsWith("content://"))
        assertTrue(uri.toString().contains("fileprovider"))
        png.delete()
        pdf.delete()
    }
}
