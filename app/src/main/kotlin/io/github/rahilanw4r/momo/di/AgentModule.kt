package io.github.rahilanw4r.momo.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.rahilanw4r.momo.agent.core.ApprovalManager
import io.github.rahilanw4r.momo.agent.core.CalculatorTool
import io.github.rahilanw4r.momo.agent.core.DefaultExecutionPolicy
import io.github.rahilanw4r.momo.agent.core.DefaultToolRegistry
import io.github.rahilanw4r.momo.agent.core.ExecutionPolicy
import io.github.rahilanw4r.momo.agent.core.TaskRepository
import io.github.rahilanw4r.momo.agent.core.TextTransformTool
import io.github.rahilanw4r.momo.agent.core.ToolRegistry
import io.github.rahilanw4r.momo.data.RoomApprovalManager
import io.github.rahilanw4r.momo.data.RoomTaskRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AgentModule {

    @Provides
    @Singleton
    fun provideToolRegistry(): ToolRegistry = DefaultToolRegistry().apply {
        register(CalculatorTool())
        register(TextTransformTool())
    }

    @Provides
    @Singleton
    fun provideExecutionPolicy(): ExecutionPolicy = DefaultExecutionPolicy()

    @Provides
    @Singleton
    fun provideApprovalManager(impl: RoomApprovalManager): ApprovalManager = impl

    @Provides
    @Singleton
    fun provideTaskRepository(impl: RoomTaskRepository): TaskRepository = impl
}
