package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "kent_rubrics",
    indices = [
        Index(value = ["chapter"]),
        Index(value = ["rubricText"]),
        Index(value = ["source"])
    ]
)
data class RubricEntity(
    @PrimaryKey val id: Long,
    val chapter: String,
    val rubricText: String,
    val source: String? = "Kent",
    val remediesJson: String // Serialized map of abbreviation -> grade
)

data class SelectedRubric(
    val id: Long,
    val chapter: String,
    val rubricText: String,
    val remedies: Map<String, Int> = emptyMap(),
    val evaluationGrade: String = "+", // "+", "++", "+++"
    val symptomType: String = "Physical General", // Mental General, Mental Particular, Physical General, Physical Particular
    val isEliminating: Boolean = false
) {
    val weight: Int
        get() = when (evaluationGrade.trim()) {
            "+++" -> 3
            "++" -> 2
            else -> 1
        }

    val shortType: String
        get() = when (symptomType) {
            "Mental General" -> "MG"
            "Mental Particular" -> "MP"
            "Physical General" -> "PG"
            else -> "PP"
        }
}
