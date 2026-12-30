package io.github.rahilanw4r.momo.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        ProviderConfigEntity::class,
        AgentTaskEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MomoDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun providerConfigDao(): ProviderConfigDao
    abstract fun agentTaskDao(): AgentTaskDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MomoDatabase =
        Room.databaseBuilder(context, MomoDatabase::class.java, "momo.db")
            .build()

    @Provides
    fun provideConversationDao(db: MomoDatabase): ConversationDao = db.conversationDao()

    @Provides
    fun provideMessageDao(db: MomoDatabase): MessageDao = db.messageDao()

    @Provides
    fun provideProviderConfigDao(db: MomoDatabase): ProviderConfigDao = db.providerConfigDao()

    @Provides
    fun provideAgentTaskDao(db: MomoDatabase): AgentTaskDao = db.agentTaskDao()
}
