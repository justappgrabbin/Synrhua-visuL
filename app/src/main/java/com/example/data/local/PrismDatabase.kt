package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PersonalWordEntity::class,
        ClipboardItemEntity::class,
        KnowledgeDocEntity::class,
        DiscoveryNodeEntity::class,
        DiscoveryEdgeEntity::class,
        VisualRecipeEntity::class,
        MacroEntity::class,
        MacroLogEntity::class,
        NeuralExperienceEntity::class,
        AppPrivacyRuleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PrismDatabase : RoomDatabase() {
    abstract fun prismDao(): PrismDao

    companion object {
        @Volatile
        private var INSTANCE: PrismDatabase? = null

        fun getInstance(context: Context): PrismDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PrismDatabase::class.java,
                    "prism_keys_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
