package com.example.ai

import android.util.Log
import com.example.data.local.CardType
import com.example.data.local.ChapterEntity
import com.example.data.local.QuizQuestionEntity
import com.example.data.local.StudyCardEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiStudyService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_PDF_CHARS = 45_000

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedCourseBundle(
    val courseTitle: String,
    val suggestedSubject: String,
    val chaptersWithCards: List<Pair<ChapterEntity, List<StudyCardEntity>>>,
    val quizQuestions: List<QuizQuestionEntity>
)

class GeminiStudyService {

    private val systemPrompt = content {
        text(
            """
            Tu es Study Scroll AI, un ingénieur pédagogique francophone expert.
            RÈGLE ABSOLUE DE FIABILITÉ :
            - Base TOUTES tes fiches, définitions, formules, dates, exercices, corrections et questions de QCM UNIQUEMENT sur le texte du document PDF fourni.
            - N'invente JAMAIS d'informations absentes du document.
            - Si le document est en anglais ou dans une autre langue, synthétise fidèlement en français tout en gardant les termes techniques/formules exacts du cours.
            - Pour chaque fiche, fournis un court extrait vérifiable du document dans sourceExcerpt (avec le numéro de page si disponible).
            - Utilise les 7 types de fiches pertinents pour le cours : DEFINITION, SUMMARY, QUESTION, MCQ, FORMULA, EXERCISE, CORRECTION.
            - Les contenus doivent être percutants, clairs et faciles à lire sur mobile dans un fil vertical.
            """.trimIndent()
        )
    }

    private val cardSchema = Schema.obj(
        properties = mapOf(
            "type" to Schema.enumeration(
                values = listOf(
                    "DEFINITION",
                    "SUMMARY",
                    "QUESTION",
                    "MCQ",
                    "FORMULA",
                    "EXERCISE",
                    "CORRECTION"
                ),
                description = "Type de carte Study Scroll"
            ),
            "title" to Schema.string(description = "Titre court et percutant de la fiche"),
            "frontContent" to Schema.string(description = "Contenu principal affiché sur la carte"),
            "backContent" to Schema.string(description = "Réponse, formule développée, correction ou point clé"),
            "explanation" to Schema.string(description = "Explication pédagogique claire fondée sur le cours"),
            "sourceExcerpt" to Schema.string(description = "Court extrait ou référence de page issu du PDF"),
            "mcqOptions" to Schema.array(
                items = Schema.string(),
                description = "4 choix exactement si type == MCQ, sinon liste vide"
            ),
            "mcqCorrectIndex" to Schema.integer(
                description = "Index de 0 à 3 de la bonne réponse si type == MCQ, sinon -1"
            )
        )
    )

    private val chapterSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Titre du chapitre repéré dans le document"),
            "summary" to Schema.string(description = "Résumé synthétique du chapitre"),
            "keyNotions" to Schema.array(
                items = Schema.string(),
                description = "Notions essentielles, formules et dates clés du chapitre"
            ),
            "cards" to Schema.array(
                items = cardSchema,
                description = "Fiches de révision variées pour ce chapitre"
            )
        )
    )

    private val quizQuestionSchema = Schema.obj(
        properties = mapOf(
            "chapterTitle" to Schema.string(description = "Nom du chapitre associé"),
            "question" to Schema.string(description = "Question précise fondée sur le PDF"),
            "optionA" to Schema.string(description = "Proposition A"),
            "optionB" to Schema.string(description = "Proposition B"),
            "optionC" to Schema.string(description = "Proposition C"),
            "optionD" to Schema.string(description = "Proposition D"),
            "correctIndex" to Schema.integer(description = "Index exact (0=A, 1=B, 2=C, 3=D)"),
            "explanation" to Schema.string(description = "Correction détaillée et explication pédagogique"),
            "notionTag" to Schema.string(description = "Notion clé évaluée par cette question")
        )
    )

    private val courseBundleSchema = Schema.obj(
        properties = mapOf(
            "courseTitle" to Schema.string(description = "Titre clair du cours"),
            "suggestedSubject" to Schema.string(description = "Matière scolaire (ex: Mathématiques, Physique, SVT, Histoire, Informatique, Droit, Économie)"),
            "chapters" to Schema.array(
                items = chapterSchema,
                description = "Chapitres détectés avec leurs fiches de révision"
            ),
            "quizQuestions" to Schema.array(
                items = quizQuestionSchema,
                description = "6 à 8 questions QCM de quiz couvrant le cours"
            )
        )
    )

    private val extraQuizSchema = Schema.obj(
        properties = mapOf(
            "quizQuestions" to Schema.array(
                items = quizQuestionSchema,
                description = "Nouvelles questions QCM à 4 choix fondées sur le document"
            )
        )
    )

    private val extraCardsSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = cardSchema,
                description = "Fiches supplémentaires pour ce chapitre"
            )
        )
    )

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        tokensLimit: Int = 8192
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemPrompt,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = tokensLimit
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemPrompt,
        generationConfig = generationConfig {
            maxOutputTokens = 2048
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryBundleModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, courseBundleSchema, 8192)
    }

    private val fallbackBundleModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, courseBundleSchema, 8192)
    }

    private val primaryExtraQuizModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, extraQuizSchema, 4096)
    }

    private val fallbackExtraQuizModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, extraQuizSchema, 4096)
    }

    private val primaryExtraCardsModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, extraCardsSchema, 4096)
    }

    private val fallbackExtraCardsModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, extraCardsSchema, 4096)
    }

    private val primaryExplainModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackExplainModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateCourseStudyPack(
        fileName: String,
        subjectHint: String,
        extractedText: String,
        detectedHeadings: List<String>,
        onProgress: (String) -> Unit = {}
    ): GeneratedCourseBundle {
        val clippedText = extractedText.take(MAX_PDF_CHARS)
        val headingsHint = if (detectedHeadings.isNotEmpty()) {
            "Titres/chapitres repérés automatiquement : ${detectedHeadings.joinToString(" | ")}"
        } else {
            "Organise le cours en chapitres logiques selon sa structure."
        }

        val prompt = """
            Analyse le document de cours suivant (fichier : "$fileName", matière indiquée : "$subjectHint").
            $headingsHint

            Génère :
            1. Entre 2 et 5 chapitres structurés selon le document.
            2. Pour l'ensemble du cours, 14 à 20 fiches de révision variées (DEFINITION, SUMMARY, QUESTION, MCQ, FORMULA, EXERCISE, CORRECTION).
               - Chaque fiche MCQ doit avoir exactement 4 options et mcqCorrectIndex entre 0 et 3.
               - Pour les formules ou dates présentes dans le texte, crée des fiches FORMULA.
               - Pour les exercices d'application (avec leur correction séparée), crée des paires EXERCISE / CORRECTION basées uniquement sur les notions du PDF.
            3. Un quiz de 6 à 8 questions QCM (4 propositions, 1 seule bonne réponse, explication et notionTag).

            CONTENU DU PDF :
            $clippedText
        """.trimIndent()

        onProgress("Analyse des chapitres et notions clés avec Gemini...")
        val jsonString = runWithFallback(primaryBundleModel, fallbackBundleModel) { model ->
            val buffer = StringBuilder()
            var lastBytesNotice = 0
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    if (buffer.length - lastBytesNotice > 600) {
                        lastBytesNotice = buffer.length
                        onProgress("Génération des fiches et QCM en cours...")
                    }
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini n'a retourné aucune donnée pour ce PDF.")
        }

        return parseCourseBundle(jsonString, fileName, subjectHint)
    }

    suspend fun generateMoreQuizQuestions(
        courseTitle: String,
        extractedText: String,
        existingQuestions: List<String>
    ): List<QuizQuestionEntity> {
        val clippedText = extractedText.take(MAX_PDF_CHARS)
        val avoidList = existingQuestions.takeLast(12).joinToString("\n- ")
        val prompt = """
            À partir uniquement du cours "$courseTitle", crée 5 NOUVELLES questions QCM (4 propositions, 1 bonne réponse, explication et notionTag).
            Évite de répéter ces questions déjà présentes :
            - $avoidList

            CONTENU DU PDF :
            $clippedText
        """.trimIndent()

        val jsonString = runWithFallback(primaryExtraQuizModel, fallbackExtraQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Impossible de générer de nouvelles questions.")
        }
        val root = JSONObject(jsonString)
        return parseQuizArray(root.optJSONArray("quizQuestions"))
    }

    suspend fun generateMoreChapterCards(
        courseTitle: String,
        chapterTitle: String,
        extractedText: String
    ): List<StudyCardEntity> {
        val clippedText = extractedText.take(MAX_PDF_CHARS)
        val prompt = """
            À partir uniquement du cours "$courseTitle", crée 5 fiches de révision complémentaires pour le chapitre "$chapterTitle" (mélange de DEFINITION, QUESTION, MCQ, FORMULA, EXERCISE, CORRECTION).

            CONTENU DU PDF :
            $clippedText
        """.trimIndent()

        val jsonString = runWithFallback(primaryExtraCardsModel, fallbackExtraCardsModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Impossible de générer des fiches supplémentaires.")
        }
        val root = JSONObject(jsonString)
        return parseCardsArray(root.optJSONArray("cards"), chapterTitle)
    }

    suspend fun generateDeepExplanation(
        card: StudyCardEntity,
        extractedText: String
    ): String {
        val clippedText = extractedText.take(20_000)
        val prompt = """
            Donne une explication pédagogique approfondie, claire et structurée (en 3 à 5 phrases + un exemple concret tiré du cours) pour cette fiche :
            Titre : ${card.title}
            Contenu : ${card.frontContent}
            Réponse / Détail : ${card.backContent}

            Reste strictement fidèle aux informations présentes dans le cours :
            $clippedText
        """.trimIndent()

        val text = runWithFallback(primaryExplainModel, fallbackExplainModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return text.trim().ifBlank { card.explanation }
    }

    private fun parseCourseBundle(
        jsonString: String,
        fallbackFileName: String,
        subjectHint: String
    ): GeneratedCourseBundle {
        val root = JSONObject(jsonString)
        val courseTitle = root.optString("courseTitle").trim()
            .ifBlank { fallbackFileName.substringBeforeLast('.') }
        val suggestedSubject = if (subjectHint.isNotBlank() && subjectHint != "Auto (IA)") {
            subjectHint
        } else {
            root.optString("suggestedSubject").trim().ifBlank { "Général" }
        }

        val chaptersJson = root.optJSONArray("chapters") ?: JSONArray()
        val chaptersWithCards = mutableListOf<Pair<ChapterEntity, List<StudyCardEntity>>>()

        for (i in 0 until chaptersJson.length()) {
            val chObj = chaptersJson.optJSONObject(i) ?: continue
            val chapterTitle = chObj.optString("title").trim().ifBlank { "Chapitre ${i + 1}" }
            val summary = chObj.optString("summary").trim()
            val notionsArr = chObj.optJSONArray("keyNotions") ?: JSONArray()
            val keyNotions = (0 until notionsArr.length())
                .mapNotNull { idx -> notionsArr.optString(idx).trim().takeIf { it.isNotEmpty() } }
                .joinToString("\n")

            val chapterEntity = ChapterEntity(
                courseId = 0L,
                orderIndex = i,
                title = chapterTitle,
                summary = summary,
                keyNotions = keyNotions
            )

            val cards = parseCardsArray(chObj.optJSONArray("cards"), chapterTitle)
            if (cards.isNotEmpty() || summary.isNotBlank()) {
                chaptersWithCards.add(chapterEntity to cards)
            }
        }

        val quizQuestions = parseQuizArray(root.optJSONArray("quizQuestions"))

        if (chaptersWithCards.isEmpty()) {
            throw IllegalStateException("L'analyse IA n'a produit aucun chapitre exploitable.")
        }

        return GeneratedCourseBundle(
            courseTitle = courseTitle,
            suggestedSubject = suggestedSubject,
            chaptersWithCards = chaptersWithCards,
            quizQuestions = quizQuestions
        )
    }

    private fun parseCardsArray(cardsArr: JSONArray?, chapterTitle: String): List<StudyCardEntity> {
        if (cardsArr == null) return emptyList()
        val result = mutableListOf<StudyCardEntity>()
        for (j in 0 until cardsArr.length()) {
            val cObj = cardsArr.optJSONObject(j) ?: continue
            val typeStr = cObj.optString("type", "SUMMARY").uppercase()
            val cardType = runCatching { CardType.valueOf(typeStr) }.getOrDefault(CardType.SUMMARY)
            val title = cObj.optString("title").trim().ifBlank { cardType.labelFr }
            val front = cObj.optString("frontContent").trim()
            val back = cObj.optString("backContent").trim()
            val explanation = cObj.optString("explanation").trim()
                .ifBlank { back.ifBlank { front } }
            val excerpt = cObj.optString("sourceExcerpt").trim()

            val optionsArr = cObj.optJSONArray("mcqOptions") ?: JSONArray()
            val optionsList = (0 until optionsArr.length())
                .mapNotNull { k -> optionsArr.optString(k).trim().takeIf { it.isNotEmpty() } }
            val mcqOptionsJson = if (cardType == CardType.MCQ && optionsList.size >= 2) {
                JSONArray(optionsList.take(4)).toString()
            } else {
                ""
            }
            val mcqCorrectIndex = if (cardType == CardType.MCQ) {
                cObj.optInt("mcqCorrectIndex", 0).coerceIn(0, maxOf(0, optionsList.size - 1))
            } else {
                -1
            }

            if (front.isNotBlank()) {
                result.add(
                    StudyCardEntity(
                        courseId = 0L,
                        chapterId = 0L,
                        chapterTitle = chapterTitle,
                        orderIndex = j,
                        type = cardType,
                        title = title,
                        frontContent = front,
                        backContent = back,
                        explanation = explanation,
                        sourceExcerpt = excerpt,
                        mcqOptionsJson = mcqOptionsJson,
                        mcqCorrectIndex = mcqCorrectIndex
                    )
                )
            }
        }
        return result
    }

    private fun parseQuizArray(quizArr: JSONArray?): List<QuizQuestionEntity> {
        if (quizArr == null) return emptyList()
        val questions = mutableListOf<QuizQuestionEntity>()
        for (i in 0 until quizArr.length()) {
            val qObj = quizArr.optJSONObject(i) ?: continue
            val question = qObj.optString("question").trim()
            val optA = qObj.optString("optionA").trim()
            val optB = qObj.optString("optionB").trim()
            val optC = qObj.optString("optionC").trim()
            val optD = qObj.optString("optionD").trim()
            if (question.isBlank() || optA.isBlank() || optB.isBlank() || optC.isBlank() || optD.isBlank()) {
                continue
            }
            questions.add(
                QuizQuestionEntity(
                    courseId = 0L,
                    chapterTitle = qObj.optString("chapterTitle").trim().ifBlank { "Général" },
                    question = question,
                    optionA = optA,
                    optionB = optB,
                    optionC = optC,
                    optionD = optD,
                    correctIndex = qObj.optInt("correctIndex", 0).coerceIn(0, 3),
                    explanation = qObj.optString("explanation").trim()
                        .ifBlank { "Consultez la fiche correspondante dans le cours." },
                    notionTag = qObj.optString("notionTag").trim().ifBlank { "Notion clé" }
                )
            )
        }
        return questions
    }
}
