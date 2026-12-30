package io.github.rahilanw4r.momo.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `task_steps` (
                `id` TEXT NOT NULL,
                `taskId` TEXT NOT NULL,
                `stepIndex` INTEGER NOT NULL,
                `toolId` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `argumentsJson` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `outputSummary` TEXT,
                `errorReason` TEXT,
                `verified` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`taskId`) REFERENCES `agent_tasks`(`id`) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_steps_taskId` ON `task_steps` (`taskId`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `approval_requests` (
                `id` TEXT NOT NULL,
                `taskId` TEXT NOT NULL,
                `stepId` TEXT NOT NULL,
                `toolId` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `argumentsJson` TEXT NOT NULL,
                `riskLevel` TEXT NOT NULL,
                `actionFingerprint` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `reason` TEXT NOT NULL,
                `expiresAt` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `decidedAt` INTEGER,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`taskId`) REFERENCES `agent_tasks`(`id`) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_approval_requests_taskId` ON `approval_requests` (`taskId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_approval_requests_status` ON `approval_requests` (`status`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `task_audit_events` (
                `id` TEXT NOT NULL,
                `taskId` TEXT NOT NULL,
                `stepId` TEXT,
                `status` TEXT NOT NULL,
                `message` TEXT NOT NULL,
                `timestamp` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`taskId`) REFERENCES `agent_tasks`(`id`) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_audit_events_taskId` ON `task_audit_events` (`taskId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_audit_events_timestamp` ON `task_audit_events` (`timestamp`)")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `agent_tasks` ADD COLUMN `ownerId` TEXT")
        db.execSQL("ALTER TABLE `agent_tasks` ADD COLUMN `leaseExpiresAt` INTEGER")
        db.execSQL("ALTER TABLE `agent_tasks` ADD COLUMN `attemptCount` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `agent_tasks` ADD COLUMN `providerId` TEXT")
    }
}

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        ProviderConfigEntity::class,
        AgentTaskEntity::class,
        TaskStepEntity::class,
        ApprovalRequestEntity::class,
        TaskAuditEventEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class MomoDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun providerConfigDao(): ProviderConfigDao
    abstract fun agentTaskDao(): AgentTaskDao
    abstract fun taskStepDao(): TaskStepDao
    abstract fun approvalRequestDao(): ApprovalRequestDao
    abstract fun taskAuditEventDao(): TaskAuditEventDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MomoDatabase =
        Room.databaseBuilder(context, MomoDatabase::class.java, "momo.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

    @Provides fun provideConversationDao(db: MomoDatabase): ConversationDao = db.conversationDao()
    @Provides fun provideMessageDao(db: MomoDatabase): MessageDao = db.messageDao()
    @Provides fun provideProviderConfigDao(db: MomoDatabase): ProviderConfigDao = db.providerConfigDao()
    @Provides fun provideAgentTaskDao(db: MomoDatabase): AgentTaskDao = db.agentTaskDao()
    @Provides fun provideTaskStepDao(db: MomoDatabase): TaskStepDao = db.taskStepDao()
    @Provides fun provideApprovalRequestDao(db: MomoDatabase): ApprovalRequestDao = db.approvalRequestDao()
    @Provides fun provideTaskAuditEventDao(db: MomoDatabase): TaskAuditEventDao = db.taskAuditEventDao()
}
