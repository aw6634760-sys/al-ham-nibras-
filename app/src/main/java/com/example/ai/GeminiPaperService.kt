package com.example.ai

import android.util.Base64
import com.example.data.CheckingMode
import com.example.data.ExtractedQuestion
import com.example.data.GradedQuestion
import com.example.data.GroupedStudentGrading
import com.example.data.QuestionPaperBlueprint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

sealed class ApiOutcome<out T> {
    data class Success<T>(val data: T) : ApiOutcome<T>()
    data class Failure(val message: String) : ApiOutcome<Nothing>()
}

/**
 * Fast Gemini 2.5 Flash REST client using each teacher's OWN saved API key (BYOK).
 * Always passes `thinkingConfig: { thinkingBudget: 0 }` and compact JSON response format
 * for 3-4s Question Paper extraction and 10-15s auto-grouped grading.
 */
class GeminiPaperService {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val endpoint =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

    suspend fun testApiKey(rawKey: String): ApiOutcome<String> = withContext(Dispatchers.IO) {
        val apiKey = rawKey.trim()
        if (apiKey.length < 15) {
            return@withContext ApiOutcome.Failure("API key seems too short. Paste the full key from Google AI Studio.")
        }
        val body = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", "Reply with only: OK"))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.0)
                    put("maxOutputTokens", 8)
                    put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                }
            )
        }
        when (val res = postGemini(apiKey, body)) {
            is ApiOutcome.Success -> ApiOutcome.Success("API Key verified! Ready for fast checking.")
            is ApiOutcome.Failure -> res
        }
    }

    suspend fun extractQuestionPaper(
        rawKey: String,
        subject: String,
        imagePaths: List<String>,
        manualText: String
    ): ApiOutcome<QuestionPaperBlueprint> = withContext(Dispatchers.IO) {
        val apiKey = rawKey.trim()
        if (apiKey.isBlank()) {
            return@withContext ApiOutcome.Failure("Missing Gemini API Key. Open API Settings to add your key.")
        }
        if (imagePaths.isEmpty() && manualText.isBlank()) {
            return@withContext ApiOutcome.Failure("Please upload/capture a question paper or enter paper text.")
        }

        val prompt = """
            You are a fast exam question-paper reader for Al-Ham Nibras.
            Subject: $subject.
            STRICT SPEED RULE:
            - Automatically detect whether the paper is in "Urdu" or "English" medium.
            - Read the question paper quickly ONLY to identify question numbers, max marks, and what is briefly being asked (3-8 words max per question).
            - DO NOT solve the questions.
            - DO NOT rewrite the full questions.
            - DO NOT write answers or corrections.
            - Return compact JSON ONLY matching this exact schema:
            {
              "detectedMedium": "English" or "Urdu",
              "totalMaxMarks": number,
              "summary": "one short line describing paper scope",
              "questions": [
                {"questionNumber": "Q1", "maxMarks": 5, "topic": "short label"}
              ]
            }
        """.trimIndent()

        val parts = JSONArray().put(JSONObject().put("text", prompt))
        if (manualText.isNotBlank()) {
            parts.put(JSONObject().put("text", "Question paper text:\n$manualText"))
        }
        imagePaths.forEach { path ->
            val file = File(path)
            if (file.exists()) {
                val base64 = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", base64)
                        }
                    )
                )
            }
        }

        val payload = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.1)
                    put("responseMimeType", "application/json")
                    put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                }
            )
        }

        when (val res = postGemini(apiKey, payload)) {
            is ApiOutcome.Failure -> res
            is ApiOutcome.Success -> {
                val parsed = parseBlueprintJson(res.data)
                    ?: return@withContext ApiOutcome.Failure("Could not read structured questions. Try a clearer image or add text.")
                ApiOutcome.Success(parsed)
            }
        }
    }

    suspend fun groupAndCheckSheets(
        rawKey: String,
        subject: String,
        checkingMode: CheckingMode,
        blueprint: QuestionPaperBlueprint?,
        sheetPaths: List<String>,
        onBatchProgress: (currentBatch: Int, totalBatches: Int) -> Unit = { _, _ -> }
    ): ApiOutcome<List<GroupedStudentGrading>> = withContext(Dispatchers.IO) {
        val apiKey = rawKey.trim()
        if (apiKey.isBlank()) {
            return@withContext ApiOutcome.Failure("Missing Gemini API Key. Open API Settings to add your key.")
        }
        if (sheetPaths.isEmpty()) {
            return@withContext ApiOutcome.Failure("Please scan or upload at least one answer sheet.")
        }

        // Batch size keeps requests ultra-fast (10-15s) even for 20, 30, or 50+ sheets!
        val batchSize = 12
        val chunks = sheetPaths.chunked(batchSize)
        val mergedStudents = mutableListOf<GroupedStudentGrading>()
        var lastStudentName = ""
        var lastRollNumber = ""
        var globalSheetOffset = 0

        for ((batchIndex, chunk) in chunks.withIndex()) {
            onBatchProgress(batchIndex + 1, chunks.size)
            val outcome = gradeSingleBatch(
                apiKey = apiKey,
                subject = subject,
                checkingMode = checkingMode,
                blueprint = blueprint,
                sheetPaths = chunk,
                sheetStartNumber = globalSheetOffset + 1,
                previousStudentName = lastStudentName,
                previousRollNumber = lastRollNumber
            )
            when (outcome) {
                is ApiOutcome.Failure -> {
                    return@withContext if (mergedStudents.isNotEmpty()) {
                        // Return partial results only? Better to fail loudly with context so user retries
                        ApiOutcome.Failure("Batch ${batchIndex + 1}/${chunks.size} failed: ${outcome.message}")
                    } else {
                        outcome
                    }
                }
                is ApiOutcome.Success -> {
                    outcome.data.forEach { student ->
                        val prev = mergedStudents.lastOrNull()
                        val matchesPrev = prev != null &&
                            prev.studentName.equals(student.studentName, ignoreCase = true) &&
                            prev.rollNumber.equals(student.rollNumber, ignoreCase = true)
                        if (matchesPrev && prev != null) {
                            // Merge continuation sheets seamlessly across batches
                            val startNum = prev.sheetRangeLabel
                                .substringAfter("Sheet ")
                                .substringAfter("Sheets ")
                                .substringBefore("-")
                                .substringBefore("–")
                                .trim()
                            val endNum = student.sheetRangeLabel
                                .substringAfter("-")
                                .substringAfter("–")
                                .substringAfter("Sheet ")
                                .substringAfter("Sheets ")
                                .trim()
                            val combinedQuestions = prev.questions + student.questions
                            mergedStudents[mergedStudents.lastIndex] = prev.copy(
                                sheetCount = prev.sheetCount + student.sheetCount,
                                sheetRangeLabel = if (startNum.isNotBlank() && endNum.isNotBlank()) {
                                    "Sheets $startNum–$endNum"
                                } else {
                                    "${prev.sheetRangeLabel}, ${student.sheetRangeLabel}"
                                },
                                questions = combinedQuestions
                            )
                        } else {
                            mergedStudents.add(student)
                        }
                    }
                    mergedStudents.lastOrNull()?.let {
                        lastStudentName = it.studentName
                        lastRollNumber = it.rollNumber
                    }
                }
            }
            globalSheetOffset += chunk.size
        }

        if (mergedStudents.isEmpty()) {
            return@withContext ApiOutcome.Failure("No student answers detected on the sheets. Please check image clarity.")
        }
        ApiOutcome.Success(mergedStudents)
    }

    private fun gradeSingleBatch(
        apiKey: String,
        subject: String,
        checkingMode: CheckingMode,
        blueprint: QuestionPaperBlueprint?,
        sheetPaths: List<String>,
        sheetStartNumber: Int,
        previousStudentName: String,
        previousRollNumber: String
    ): ApiOutcome<List<GroupedStudentGrading>> {
        val modeRules = if (checkingMode == CheckingMode.STRICT) {
            "STRICT CHECKING: Enforce exact keywords, strict spelling/grammar, units, formulas, and step-by-step marking. Deduct marks for missing steps or spelling mistakes."
        } else {
            "NORMAL / FAIR NOTES CHECKING: Be lenient and concept-based, suitable for class tests and fair notes. Award credit when the core concept is understood."
        }

        val blueprintBlock = if (blueprint != null && blueprint.questions.isNotEmpty()) {
            buildString {
                appendLine("Reference Question Paper Blueprint (Medium: ${blueprint.detectedMedium}, Total Marks: ${blueprint.totalMaxMarks}):")
                blueprint.questions.forEach { q ->
                    appendLine("- ${q.questionNumber} (${q.maxMarks} marks): ${q.topic}")
                }
            }
        } else {
            "No question paper blueprint provided — detect question numbers and reasonable max marks directly from the student sheets."
        }

        val continuationHint = if (previousStudentName.isNotBlank()) {
            "CONTINUATION CONTEXT: The previous batch ended with student \"$previousStudentName\" (Roll: \"${previousRollNumber.ifBlank { "N/A" }}\"). If the first sheet here has NO new student name/roll number at the top, assign it to \"$previousStudentName\"."
        } else {
            "If the first sheet has no visible name, label it \"Student 1\"."
        }

        val sheetEndNumber = sheetStartNumber + sheetPaths.size - 1
        val prompt = """
            You are an ultra-fast, accurate exam sheet checker for Al-Ham Nibras.
            Subject: $subject.
            $modeRules
            $blueprintBlock
            $continuationHint

            Sheets provided in order are Sheet $sheetStartNumber through Sheet $sheetEndNumber.

            AUTOMATIC STUDENT GROUPING RULE:
            - Scan the TOP/HEADER of every sheet for a Student Name or Roll Number.
            - If a sheet starts with a new Student Name/Roll No, begin a new student group.
            - If subsequent sheets have NO new name, group them under the current student automatically.

            STRICT CONCISE GRADING RULE (NO REWRITING):
            - NEVER rewrite the question text.
            - NEVER rewrite the student's answer or write long theory/essays.
            - Auto-detect medium ("Urdu" or "English").
            - For each attempted question, output ONLY:
              1. questionNumber (e.g. "Q1", "Q2(a)")
              2. marksAwarded (number)
              3. maxMarks (number)
              4. remarks: STRICTLY 2 to 3 short concise lines in the detected medium (Urdu or English) explaining ONLY the exact mistake (e.g., spelling mistake, missing step/formula, incomplete point) and why marks were deducted. If full marks awarded, write 1-2 short lines confirming accuracy.

            Output strict JSON ONLY matching this exact schema:
            {
              "students": [
                {
                  "studentName": "string",
                  "rollNumber": "string",
                  "sheetStart": $sheetStartNumber,
                  "sheetEnd": $sheetEndNumber,
                  "detectedMedium": "English" or "Urdu",
                  "questions": [
                    {
                      "questionNumber": "Q1",
                      "marksAwarded": 3,
                      "maxMarks": 5,
                      "remarks": "short 2-3 line note"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parts = JSONArray().put(JSONObject().put("text", prompt))
        sheetPaths.forEachIndexed { idx, path ->
            val file = File(path)
            if (file.exists()) {
                val number = sheetStartNumber + idx
                parts.put(JSONObject().put("text", "--- Sheet #$number ---"))
                val base64 = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", base64)
                        }
                    )
                )
            }
        }

        val payload = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.15)
                    put("responseMimeType", "application/json")
                    put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                }
            )
        }

        return when (val res = postGemini(apiKey, payload)) {
            is ApiOutcome.Failure -> res
            is ApiOutcome.Success -> {
                val parsed = parseGradingJson(res.data, sheetStartNumber, sheetPaths.size)
                    ?: return ApiOutcome.Failure("AI returned unreadable grading JSON. Please retry.")
                ApiOutcome.Success(parsed)
            }
        }
    }

    private fun postGemini(apiKey: String, body: JSONObject): ApiOutcome<String> {
        return runCatching {
            val request = Request.Builder()
                .url(endpoint)
                .addHeader("x-goog-api-key", apiKey)
                .addHeader("Content-Type", "application/json")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMsg = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    val friendly = when (response.code) {
                        400, 403 -> apiMsg ?: "Invalid or restricted Gemini API Key. Check your key in API Settings."
                        429 -> "Rate limit reached on this API Key. Wait a moment and retry."
                        else -> apiMsg ?: "Gemini request failed (HTTP ${response.code})."
                    }
                    return@runCatching ApiOutcome.Failure(friendly)
                }

                val root = JSONObject(rawBody)
                val text = root.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                if (text.isBlank()) {
                    ApiOutcome.Failure("Empty response received from Gemini.")
                } else {
                    ApiOutcome.Success(stripMarkdownFences(text))
                }
            }
        }.getOrElse { err ->
            ApiOutcome.Failure(err.localizedMessage ?: "Network error contacting Gemini API.")
        }
    }

    private fun stripMarkdownFences(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("```")) {
            val firstNewLine = trimmed.indexOf('\n')
            val withoutOpen = if (firstNewLine >= 0) trimmed.substring(firstNewLine + 1) else trimmed
            return withoutOpen.removeSuffix("```").trim()
        }
        return trimmed
    }

    private fun parseBlueprintJson(raw: String): QuestionPaperBlueprint? {
        return runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("questions") ?: JSONArray()
            val questions = mutableListOf<ExtractedQuestion>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val marks = item.optDouble("maxMarks", 0.0).let { if (it.isNaN()) 0.0 else it }
                questions.add(
                    ExtractedQuestion(
                        questionNumber = item.optString("questionNumber", "Q${i + 1}").ifBlank { "Q${i + 1}" },
                        maxMarks = marks,
                        topic = item.optString("topic", "").trim()
                    )
                )
            }
            val sumMarks = questions.sumOf { it.maxMarks }
            val total = obj.optDouble("totalMaxMarks", sumMarks).let {
                if (it.isNaN() || it <= 0.0) sumMarks else it
            }
            QuestionPaperBlueprint(
                detectedMedium = normalizeMedium(obj.optString("detectedMedium", "English")),
                totalMaxMarks = total,
                questions = questions,
                summary = obj.optString("summary", "").trim()
            )
        }.getOrNull()
    }

    private fun parseGradingJson(
        raw: String,
        defaultStart: Int,
        batchSheetCount: Int
    ): List<GroupedStudentGrading>? {
        return runCatching {
            val obj = JSONObject(raw)
            val studentsArr = obj.optJSONArray("students") ?: return null
            val list = mutableListOf<GroupedStudentGrading>()
            for (i in 0 until studentsArr.length()) {
                val s = studentsArr.optJSONObject(i) ?: continue
                val qArr = s.optJSONArray("questions") ?: JSONArray()
                val graded = mutableListOf<GradedQuestion>()
                for (j in 0 until qArr.length()) {
                    val q = qArr.optJSONObject(j) ?: continue
                    val max = q.optDouble("maxMarks", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
                    val awarded = q.optDouble("marksAwarded", 0.0).let {
                        if (it.isNaN() || it < 0.0) 0.0 else if (max > 0.0) it.coerceAtMost(max) else it
                    }
                    graded.add(
                        GradedQuestion(
                            questionNumber = q.optString("questionNumber", "Q${j + 1}").ifBlank { "Q${j + 1}" },
                            marksAwarded = awarded,
                            maxMarks = max,
                            remarks = q.optString("remarks", "").trim()
                        )
                    )
                }
                val start = s.optInt("sheetStart", defaultStart)
                val end = s.optInt("sheetEnd", (defaultStart + batchSheetCount - 1).coerceAtLeast(start))
                val count = (end - start + 1).coerceAtLeast(1)
                val rangeLabel = if (start == end) "Sheet $start" else "Sheets $start–$end"
                list.add(
                    GroupedStudentGrading(
                        studentName = s.optString("studentName", "Student ${i + 1}").ifBlank { "Student ${i + 1}" },
                        rollNumber = s.optString("rollNumber", "").trim(),
                        sheetRangeLabel = rangeLabel,
                        sheetCount = count,
                        detectedMedium = normalizeMedium(s.optString("detectedMedium", "English")),
                        questions = graded
                    )
                )
            }
            list
        }.getOrNull()
    }

    private fun normalizeMedium(raw: String): String {
        return if (raw.contains("urdu", ignoreCase = true) || raw.contains("اردو")) "Urdu" else "English"
    }
}
