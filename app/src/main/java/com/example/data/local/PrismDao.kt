package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PrismDao {
    // Personal Words
    @Query("SELECT * FROM personal_words ORDER BY frequency DESC, lastUsedAt DESC")
    fun observePersonalWords(): Flow<List<PersonalWordEntity>>

    @Query("SELECT * FROM personal_words")
    suspend fun getAllPersonalWords(): List<PersonalWordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonalWord(word: PersonalWordEntity)

    @Query("DELETE FROM personal_words WHERE word = :word")
    suspend fun deletePersonalWord(word: String)

    @Query("DELETE FROM personal_words")
    suspend fun clearPersonalWords()

    // Clipboard
    @Query("SELECT * FROM clipboard_items ORDER BY pinned DESC, createdAt DESC LIMIT 100")
    fun observeClipboard(): Flow<List<ClipboardItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboard(item: ClipboardItemEntity)

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteClipboard(id: Long)

    @Query("DELETE FROM clipboard_items WHERE pinned = 0")
    suspend fun clearUnpinnedClipboard()

    // Knowledge Docs
    @Query("SELECT * FROM knowledge_docs ORDER BY indexedAt DESC")
    fun observeKnowledgeDocs(): Flow<List<KnowledgeDocEntity>>

    @Query("SELECT * FROM knowledge_docs")
    suspend fun getAllKnowledgeDocs(): List<KnowledgeDocEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKnowledgeDoc(doc: KnowledgeDocEntity)

    @Query("DELETE FROM knowledge_docs WHERE id = :id")
    suspend fun deleteKnowledgeDoc(id: String)

    // Discovery Graph
    @Query("SELECT * FROM discovery_nodes ORDER BY updatedAt DESC")
    fun observeDiscoveryNodes(): Flow<List<DiscoveryNodeEntity>>

    @Query("SELECT * FROM discovery_edges ORDER BY createdAt DESC")
    fun observeDiscoveryEdges(): Flow<List<DiscoveryEdgeEntity>>

    @Query("SELECT * FROM discovery_nodes")
    suspend fun getAllDiscoveryNodes(): List<DiscoveryNodeEntity>

    @Query("SELECT * FROM discovery_edges")
    suspend fun getAllDiscoveryEdges(): List<DiscoveryEdgeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscoveryNode(node: DiscoveryNodeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscoveryEdge(edge: DiscoveryEdgeEntity)

    @Query("DELETE FROM discovery_nodes WHERE id = :id")
    suspend fun deleteDiscoveryNode(id: String)

    // Visual Recipes
    @Query("SELECT * FROM visual_recipes ORDER BY updatedAt DESC")
    fun observeVisualRecipes(): Flow<List<VisualRecipeEntity>>

    @Query("SELECT * FROM visual_recipes")
    suspend fun getAllVisualRecipes(): List<VisualRecipeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVisualRecipe(recipe: VisualRecipeEntity)

    @Query("DELETE FROM visual_recipes WHERE id = :id")
    suspend fun deleteVisualRecipe(id: String)

    // Macros
    @Query("SELECT * FROM macros ORDER BY createdAt DESC")
    fun observeMacros(): Flow<List<MacroEntity>>

    @Query("SELECT * FROM macros WHERE enabled = 1")
    suspend fun getEnabledMacros(): List<MacroEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMacro(macro: MacroEntity)

    @Query("DELETE FROM macros WHERE id = :id")
    suspend fun deleteMacro(id: String)

    @Query("SELECT * FROM macro_logs ORDER BY executedAt DESC LIMIT 50")
    fun observeMacroLogs(): Flow<List<MacroLogEntity>>

    @Insert
    suspend fun insertMacroLog(log: MacroLogEntity)

    // Neural Experiences
    @Query("SELECT * FROM neural_experiences ORDER BY timestamp DESC LIMIT 100")
    fun observeNeuralExperiences(): Flow<List<NeuralExperienceEntity>>

    @Insert
    suspend fun insertNeuralExperience(exp: NeuralExperienceEntity)

    @Query("DELETE FROM neural_experiences")
    suspend fun clearNeuralExperiences()

    // App Privacy Rules
    @Query("SELECT * FROM app_privacy_rules")
    fun observePrivacyRules(): Flow<List<AppPrivacyRuleEntity>>

    @Query("SELECT * FROM app_privacy_rules WHERE packageName = :pkg LIMIT 1")
    suspend fun getPrivacyRule(pkg: String): AppPrivacyRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrivacyRule(rule: AppPrivacyRuleEntity)
}
