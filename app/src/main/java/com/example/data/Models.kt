package com.example.data

import org.json.JSONArray
import org.json.JSONObject

enum class UserRole {
    SUPER_ADMIN,
    TEACHER
}

enum class AppTab(val label: String) {
    ADMIN("Admin"),
    SETUP("Paper Setup"),
    CHECKING("Check Sheets"),
    RESULTS("Results")
}

enum class CheckingMode(val title: String, val subtitle: String) {
    STRICT(
        title = "Strict Checking",
        subtitle = "Exact keywords, spelling, grammar & step-by-step marks"
    ),
    NORMAL(
        title = "Normal / Fair Notes",
        subtitle = "Lenient concept-based marking for class tests & fair notes"
    )
}

object PaperSubjects {
    val all = listOf(
        "English",
        "Urdu",
        "Mathematics",
        "Physics",
        "Chemistry",
        "Biology",
        "Islamiat",
        "Pakistan Studies",
        "Computer Science",
        "General Science",
        "Other"
    )
}

data class ExtractedQuestion(
    val questionNumber: String,
    val maxMarks: Double,
    val topic: String
)

data class QuestionPaperBlueprint(
    val detectedMedium: String,
    val totalMaxMarks: Double,
    val questions: List<ExtractedQuestion>,
    val summary: String = ""
) {
    fun toJson(): String {
        val arr = JSONArray()
        questions.forEach { q ->
            arr.put(
                JSONObject().apply {
                    put("questionNumber", q.questionNumber)
                    put("maxMarks", q.maxMarks)
                    put("topic", q.topic)
                }
            )
        }
        return JSONObject().apply {
            put("detectedMedium", detectedMedium)
            put("totalMaxMarks", totalMaxMarks)
            put("summary", summary)
            put("questions", arr)
        }.toString()
    }

    companion object {
        fun fromJson(raw: String): QuestionPaperBlueprint? {
            if (raw.isBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val arr = obj.optJSONArray("questions") ?: JSONArray()
                val list = mutableListOf<ExtractedQuestion>()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    list.add(
                        ExtractedQuestion(
                            questionNumber = item.optString("questionNumber", "Q${i + 1}"),
                            maxMarks = item.optDouble("maxMarks", 0.0).let {
                                if (it.isNaN()) 0.0 else it
                            },
                            topic = item.optString("topic", "")
                        )
                    )
                }
                val sumMarks = list.sumOf { it.maxMarks }
                val total = obj.optDouble("totalMaxMarks", sumMarks).let {
                    if (it.isNaN() || it <= 0.0) sumMarks else it
                }
                QuestionPaperBlueprint(
                    detectedMedium = obj.optString("detectedMedium", "English"),
                    totalMaxMarks = total,
                    questions = list,
                    summary = obj.optString("summary", "")
                )
            }.getOrNull()
        }
    }
}

data class GradedQuestion(
    val questionNumber: String,
    val marksAwarded: Double,
    val maxMarks: Double,
    val remarks: String
)

object GradedQuestionJson {
    fun encode(items: List<GradedQuestion>): String {
        val arr = JSONArray()
        items.forEach { q ->
            arr.put(
                JSONObject().apply {
                    put("questionNumber", q.questionNumber)
                    put("marksAwarded", q.marksAwarded)
                    put("maxMarks", q.maxMarks)
                    put("remarks", q.remarks)
                }
            )
        }
        return arr.toString()
    }

    fun decode(raw: String): List<GradedQuestion> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        GradedQuestion(
                            questionNumber = obj.optString("questionNumber", "Q${i + 1}"),
                            marksAwarded = obj.optDouble("marksAwarded", 0.0).let {
                                if (it.isNaN()) 0.0 else it
                            },
                            maxMarks = obj.optDouble("maxMarks", 0.0).let {
                                if (it.isNaN()) 0.0 else it
                            },
                            remarks = obj.optString("remarks", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

data class GroupedStudentGrading(
    val studentName: String,
    val rollNumber: String,
    val sheetRangeLabel: String,
    val sheetCount: Int,
    val detectedMedium: String,
    val questions: List<GradedQuestion>
)

fun formatMarks(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", value)
    }
}

fun isUrduText(text: String): Boolean {
    return text.any { ch -> ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' }
}
