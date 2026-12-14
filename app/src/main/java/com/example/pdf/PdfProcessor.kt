package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

data class PdfExtractionResult(
    val fileName: String,
    val localPdfPath: String,
    val pageCount: Int,
    val usedOcr: Boolean,
    val ocrPagesCount: Int,
    val fullText: String,
    val detectedHeadings: List<String>,
    val detectedDefinitionsCount: Int,
    val detectedFormulasCount: Int,
    val detectedDatesCount: Int
)

class PdfProcessor(private val context: Context) {

    @Volatile
    private var pdfBoxInitialized = false

    private fun ensurePdfBoxInitialized() {
        if (!pdfBoxInitialized) {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfBoxInitialized = true
        }
    }

    suspend fun importAndExtract(
        uri: Uri,
        forceOcr: Boolean = false,
        onProgress: (currentPage: Int, totalPages: Int, statusMessage: String) -> Unit = { _, _, _ -> }
    ): PdfExtractionResult = withContext(Dispatchers.IO) {
        ensurePdfBoxInitialized()

        val displayName = resolveDisplayName(uri) ?: "cours_${System.currentTimeMillis()}.pdf"
        val pdfDir = File(context.filesDir, "pdfs").apply { mkdirs() }
        val localFile = File(pdfDir, "course_${System.currentTimeMillis()}.pdf")

        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(localFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Impossible d'ouvrir le fichier PDF sélectionné.")

        if (localFile.length() == 0L) {
            localFile.delete()
            throw IllegalStateException("Le fichier PDF sélectionné est vide.")
        }

        val pageTexts = mutableListOf<String>()
        var totalPages = 0
        var ocrPagesCount = 0

        val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        try {
            PDDocument.load(localFile).use { document ->
                if (document.isEncrypted) {
                    throw IllegalStateException("Ce PDF est protégé par mot de passe et ne peut pas être lu.")
                }
                totalPages = document.numberOfPages
                if (totalPages <= 0) {
                    throw IllegalStateException("Ce PDF ne contient aucune page.")
                }

                val stripper = PDFTextStripper()
                var pfd: ParcelFileDescriptor? = null
                var renderer: PdfRenderer? = null

                try {
                    for (pageNum in 1..totalPages) {
                        onProgress(pageNum, totalPages, "Extraction page $pageNum/$totalPages...")

                        val rawText = if (forceOcr) {
                            ""
                        } else {
                            stripper.startPage = pageNum
                            stripper.endPage = pageNum
                            stripper.getText(document).orEmpty().trim()
                        }

                        val meaningfulChars = rawText.count { it.isLetterOrDigit() }
                        if (meaningfulChars < 40 || forceOcr) {
                            onProgress(pageNum, totalPages, "OCR sur la page scannée $pageNum/$totalPages...")
                            if (renderer == null) {
                                pfd = ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
                                renderer = PdfRenderer(pfd)
                            }
                            val ocrText = runOcrOnPage(renderer, pageNum - 1, textRecognizer)
                            if (ocrText.isNotBlank()) {
                                ocrPagesCount++
                                val combined = if (rawText.isNotBlank() && ocrText != rawText) {
                                    "$rawText\n$ocrText"
                                } else {
                                    ocrText
                                }
                                pageTexts.add("[Page $pageNum - OCR]\n$combined")
                            } else if (rawText.isNotBlank()) {
                                pageTexts.add("[Page $pageNum]\n$rawText")
                            }
                        } else {
                            pageTexts.add("[Page $pageNum]\n$rawText")
                        }
                    }
                } finally {
                    runCatching { renderer?.close() }
                    runCatching { pfd?.close() }
                }
            }
        } finally {
            runCatching { textRecognizer.close() }
        }

        val fullText = pageTexts.joinToString("\n\n").trim()
        if (fullText.count { it.isLetterOrDigit() } < 20) {
            throw IllegalStateException(
                "Aucun texte lisible n'a pu être extrait de ce document (même avec l'OCR)."
            )
        }

        val analysis = analyzeStructure(fullText)

        PdfExtractionResult(
            fileName = displayName,
            localPdfPath = localFile.absolutePath,
            pageCount = totalPages,
            usedOcr = ocrPagesCount > 0,
            ocrPagesCount = ocrPagesCount,
            fullText = fullText,
            detectedHeadings = analysis.headings,
            detectedDefinitionsCount = analysis.definitionsCount,
            detectedFormulasCount = analysis.formulasCount,
            detectedDatesCount = analysis.datesCount
        )
    }

    private suspend fun runOcrOnPage(
        renderer: PdfRenderer,
        pageIndex: Int,
        recognizer: com.google.mlkit.vision.text.TextRecognizer
    ): String {
        if (pageIndex < 0 || pageIndex >= renderer.pageCount) return ""
        val page = renderer.openPage(pageIndex)
        var bitmap: Bitmap? = null
        return try {
            val scale = min(2.0f, 1800f / maxOf(page.width, page.height, 1).toFloat())
            val width = maxOf(1, (page.width * scale).toInt())
            val height = maxOf(1, (page.height * scale).toInt())
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(inputImage).await()
            result.text.trim()
        } catch (_: Exception) {
            ""
        } finally {
            page.close()
            bitmap?.recycle()
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) return cursor.getString(idx)
                    }
                }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private data class StructuralAnalysis(
        val headings: List<String>,
        val definitionsCount: Int,
        val formulasCount: Int,
        val datesCount: Int
    )

    private fun analyzeStructure(text: String): StructuralAnalysis {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val headingRegex = Regex(
            "^(?:chapitre|partie|section|module|leçon|thème|titre|\\d+\\.|[IVX]+\\.)\\s+.{3,80}$",
            RegexOption.IGNORE_CASE
        )
        val definitionRegex = Regex(
            "\\b(?:définition|on appelle|désigne|est défini|signifie|se définit)\\b",
            RegexOption.IGNORE_CASE
        )
        val formulaRegex = Regex("(?:[=∑∫√±≈≠≤≥]|\\b[a-zA-Z]\\s*=\\s*[^\\n]{2,})")
        val dateRegex = Regex("\\b(?:1[0-9]{3}|20[0-2][0-9])\\b")

        val headings = lines.filter { line ->
            !line.startsWith("[Page ") && (
                headingRegex.matches(line) ||
                    (line.length in 5..60 && line == line.uppercase() && line.any { it.isLetter() })
                )
        }.distinct().take(12)

        return StructuralAnalysis(
            headings = headings,
            definitionsCount = lines.count { definitionRegex.containsMatchIn(it) },
            formulasCount = lines.count { formulaRegex.containsMatchIn(it) },
            datesCount = dateRegex.findAll(text).map { it.value }.distinct().count()
        )
    }
}
