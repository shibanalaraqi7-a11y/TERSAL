package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        ContactEntity::class,
        ChatEntity::class,
        GroupMemberEntity::class,
        MessageEntity::class,
        StatusStoryEntity::class,
        CallLogEntity::class,
        SupportMessageEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TirsalDatabase : RoomDatabase() {
    abstract fun tirsalDao(): TirsalDao

    companion object {
        @Volatile
        private var INSTANCE: TirsalDatabase? = null

        fun getInstance(context: Context): TirsalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TirsalDatabase::class.java,
                    "tirsal_encrypted_vault.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
