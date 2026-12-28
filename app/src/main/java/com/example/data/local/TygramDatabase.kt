package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ChannelEntity::class,
        FeedPostEntity::class,
        ChatDialogEntity::class,
        ChatMessageEntity::class,
        DraftEntity::class,
        NotificationEntity::class,
        ChatFolderEntity::class,
        MediaMetadataEntity::class,
        SyncStateEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TygramDatabase : RoomDatabase() {
    abstract fun feedDao(): FeedDao
    abstract fun channelDao(): ChannelDao
    abstract fun chatDao(): ChatDao
    abstract fun userDao(): UserDao
    abstract fun notificationDao(): NotificationDao
    abstract fun syncDao(): SyncDao

    companion object {
        @Volatile
        private var INSTANCE: TygramDatabase? = null

        fun getInstance(context: Context): TygramDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TygramDatabase::class.java,
                    "tygram_local.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
