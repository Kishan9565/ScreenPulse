package com.screenpulse.core.di

import android.content.Context
import androidx.room.Room
import com.screenpulse.data.local.dao.AppLimitDao
import com.screenpulse.data.local.dao.FocusSessionDao
import com.screenpulse.data.local.dao.UsageDao
import com.screenpulse.data.local.database.ScreenPulseDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideScreenPulseDatabase(
        @ApplicationContext context: Context
    ): ScreenPulseDatabase {
        return Room.databaseBuilder(
            context,
            ScreenPulseDatabase::class.java,
            ScreenPulseDatabase.DATABASE_NAME
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    @Singleton
    fun provideUsageDao(db: ScreenPulseDatabase): UsageDao = db.usageDao

    @Provides
    @Singleton
    fun provideAppLimitDao(db: ScreenPulseDatabase): AppLimitDao = db.appLimitDao

    @Provides
    @Singleton
    fun provideFocusSessionDao(db: ScreenPulseDatabase): FocusSessionDao = db.focusSessionDao
}