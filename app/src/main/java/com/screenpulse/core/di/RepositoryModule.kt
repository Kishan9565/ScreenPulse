package com.screenpulse.core.di

import com.screenpulse.data.repository.AppLimitRepositoryImpl
import com.screenpulse.data.repository.FocusRepositoryImpl
import com.screenpulse.data.repository.UsageRepositoryImpl
import com.screenpulse.domain.repository.AppLimitRepository
import com.screenpulse.domain.repository.FocusRepository
import com.screenpulse.domain.repository.UsageRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindUsageRepository(
        usageRepositoryImpl: UsageRepositoryImpl
    ): UsageRepository

    @Binds
    @Singleton
    abstract fun bindAppLimitRepository(
        appLimitRepositoryImpl: AppLimitRepositoryImpl
    ): AppLimitRepository

    @Binds
    @Singleton
    abstract fun bindFocusRepository(
        focusRepositoryImpl: FocusRepositoryImpl
    ): FocusRepository
}