package com.example.di

import com.example.data.SettingsManager
import com.example.data.SharedPreferencesSettingsManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsModule {

    @Binds
    @Singleton
    abstract fun bindSettingsManager(
        impl: SharedPreferencesSettingsManager
    ): SettingsManager
}
