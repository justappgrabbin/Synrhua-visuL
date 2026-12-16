package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "personal_words")
data class PersonalWordEntity(
    @PrimaryKey val word: String,
    val frequency: Int = 1,
    val acceptedCount: Int = 0,
    val rejectedCount: Int = 0,
    val intentionalExpression: Boolean = false,
    val preferredContext: String = "general",
    val meaningNote: String = "",
    val languageTag: String = "en",
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "clipboard_items")
data class ClipboardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val sourcePackage: String = "",
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "knowledge_docs")
data class KnowledgeDocEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String = "Local User",
    val date: String = "2026-12-15",
    val sourceType: String, // local_file, github, drive, web, research, dictionary
    val sourceLocation: String,
    val content: String,
    val tagsCsv: String = "",
    val indexedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "discovery_nodes")
data class DiscoveryNodeEntity(
    @PrimaryKey val id: String,
    val kind: String, // concept, word, morpheme, math, pattern, claim, source, visual_recipe
    val label: String,
    val summary: String,
    val domain: String,
    val verificationStatus: String, // verified, provisional, experimental, disputed
    val provenance: String,
    val assumptions: String = "",
    val revisionCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "discovery_edges")
data class DiscoveryEdgeEntity(
    @PrimaryKey val id: String,
    val fromId: String,
    val toId: String,
    val relation: String,
    val evidence: String,
    val strength: Double = 0.5,
    val status: String = "observed",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "visual_recipes")
data class VisualRecipeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val promptSource: String,
    val recipeJson: String,
    val svgPreview: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "macros")
data class MacroEntity(
    @PrimaryKey val id: String,
    val name: String,
    val triggerAbbrev: String = "",
    val voiceTrigger: String = "",
    val stepsJson: String,
    val requiresNetwork: Boolean = false,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "macro_logs")
data class MacroLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val macroId: String,
    val macroName: String,
    val status: String,
    val outputPreview: String,
    val executedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "neural_experiences")
data class NeuralExperienceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appCategory: String,
    val promptText: String,
    val responseText: String,
    val chosenAction: String,
    val reward: Double,
    val tdError: Double,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_privacy_rules")
data class AppPrivacyRuleEntity(
    @PrimaryKey val packageName: String,
    val learningEnabled: Boolean = true,
    val watcherEnabled: Boolean = true,
    val clipboardEnabled: Boolean = true,
    val networkResearchAllowed: Boolean = false
)
