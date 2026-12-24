package com.hiddenvision.ai.di

import android.content.Context
import androidx.room.Room
import com.hiddenvision.ai.data.local.HiddenVisionDatabase
import com.hiddenvision.ai.data.local.ScanDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HiddenVisionDatabase =
        Room.databaseBuilder(
            context,
            HiddenVisionDatabase::class.java,
            HiddenVisionDatabase.DATABASE_NAME
        )
            .addMigrations(HiddenVisionDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideScanDao(database: HiddenVisionDatabase): ScanDao = database.scanDao()
}
