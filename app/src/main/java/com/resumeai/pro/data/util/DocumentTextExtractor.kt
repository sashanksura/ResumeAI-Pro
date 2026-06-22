package com.resumeai.pro.data.util

import android.content.Context
import android.net.Uri
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor
import java.util.zip.ZipInputStream

object DocumentTextExtractor {
    fun extractText(context: Context, uri: Uri): String {
        val contentResolver = context.contentResolver
        val mimeType = contentResolver.getType(uri) ?: ""
        val fileName = getFileName(context, uri) ?: ""
        
        return when {
            mimeType == "application/pdf" || fileName.endsWith(".pdf", ignoreCase = true) -> {
                extractTextFromPdf(context, uri)
            }
            mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" || 
            fileName.endsWith(".docx", ignoreCase = true) -> {
                extractTextFromDocx(context, uri)
            }
            else -> {
                // Try fallback raw text extraction
                extractTextFromRaw(context, uri)
            }
        }
    }

    private fun getFileName(context: Context, uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        result = cursor.getString(nameIndex)
                    }
                }
            } finally {
                cursor?.close()
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result
    }

    private fun extractTextFromPdf(context: Context, uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.use { inputStream ->
            val pdfReader = PdfReader(inputStream)
            val pdfDoc = PdfDocument(pdfReader)
            val numberOfPages = pdfDoc.numberOfPages
            val textBuilder = StringBuilder()
            for (i in 1..numberOfPages) {
                val pageText = PdfTextExtractor.getTextFromPage(pdfDoc.getPage(i))
                textBuilder.append(pageText).append("\n")
            }
            pdfDoc.close()
            pdfReader.close()
            textBuilder.toString().trim()
        } ?: throw Exception("Failed to open input stream for PDF")
    }

    private fun extractTextFromDocx(context: Context, uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.use { inputStream ->
            val zipInputStream = ZipInputStream(inputStream)
            var entry = zipInputStream.nextEntry
            var docXmlContent = ""
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    docXmlContent = zipInputStream.bufferedReader().use { it.readText() }
                    break
                }
                zipInputStream.closeEntry()
                entry = zipInputStream.nextEntry
            }
            zipInputStream.close()

            if (docXmlContent.isEmpty()) {
                throw Exception("Could not find word/document.xml inside DOCX file")
            }

            // Extract all <w:t>...</w:t> tags
            val textBuilder = StringBuilder()
            val regex = Regex("<w:t[^>]*>(.*?)</w:t>")
            val matches = regex.findAll(docXmlContent)
            for (match in matches) {
                val textSegment = match.groupValues[1]
                // Decode simple XML entities if any
                val decoded = textSegment
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .replace("&apos;", "'")
                textBuilder.append(decoded).append(" ")
            }
            textBuilder.toString().trim()
        } ?: throw Exception("Failed to open input stream for DOCX")
    }

    private fun extractTextFromRaw(context: Context, uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.use { inputStream ->
            inputStream.bufferedReader().use { it.readText() }
        } ?: throw Exception("Failed to read text from file")
    }
}
