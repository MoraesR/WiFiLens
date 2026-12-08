package com.wifilens.core.data.di

import android.content.Context
import androidx.room.Room
import com.wifilens.core.data.db.WifiLensDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WifiLensDatabase =
        Room.databaseBuilder(context, WifiLensDatabase::class.java, WifiLensDatabase.NAME)
            // Sessoes sao dados de teste descartaveis: recriar o schema e preferivel a
            // carregar migracoes enquanto o modelo ainda esta mudando a cada epico.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
}
