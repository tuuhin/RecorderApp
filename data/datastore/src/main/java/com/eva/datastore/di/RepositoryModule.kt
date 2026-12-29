package com.eva.datastore.di

import com.eva.datastore.data.repository.AppearanceSettingsRepoImpl
import com.eva.datastore.data.repository.PreferencesSettingsRepoImpl
import com.eva.datastore.data.repository.PreferencesTelemetryConsentRepoImpl
import com.eva.datastore.data.repository.RecorderAudioSettingsRepoImpl
import com.eva.datastore.data.repository.RecorderFileSettingsRepoImpl
import com.eva.datastore.data.repository.RecordingsListPreferencesRepoImpl
import com.eva.datastore.data.repository.SpeechEnhancementSettingsRepoImpl
import com.eva.datastore.data.repository.TranscriptionSettingsRepoImpl
import com.eva.datastore.domain.DataStoreProvider
import com.eva.datastore.domain.repository.AppearanceSettingsRepository
import com.eva.datastore.domain.repository.PreferencesSettingsRepo
import com.eva.datastore.domain.repository.RecorderAudioSettingsRepo
import com.eva.datastore.domain.repository.RecorderFileSettingsRepo
import com.eva.datastore.domain.repository.RecordingListPreferencesRepo
import com.eva.datastore.domain.repository.SpeechEnhancementSettingsRepo
import com.eva.datastore.domain.repository.TranscriptionSettingsRepo
import com.eva.telemetry.domain.TelemetryConsentRepo
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

	@Provides
	@Singleton
	fun providesRecorderSettings(provider: DataStoreProvider): RecorderAudioSettingsRepo =
		RecorderAudioSettingsRepoImpl(provider.audioSettingsDataStore)

	@Provides
	@Singleton
	fun providesFileSettings(provider: DataStoreProvider): RecorderFileSettingsRepo =
		RecorderFileSettingsRepoImpl(provider.fileSettingsDataStore)

	@Provides
	@Singleton
	fun providesOnBoardingSettings(provider: DataStoreProvider): PreferencesSettingsRepo =
		PreferencesSettingsRepoImpl(provider.preferencesDataStore)

	@Provides
	@Singleton
    fun providesTelemetryConsentStorage(preferences: PreferencesSettingsRepo): TelemetryConsentRepo =
        PreferencesTelemetryConsentRepoImpl(preferences)

	@Provides
	@Singleton
	fun providesTranscriptionSettings(provider: DataStoreProvider): TranscriptionSettingsRepo =
		TranscriptionSettingsRepoImpl(provider.transcriptionsDataStore)

	@Provides
	@Singleton
	fun providesRecordingListSettings(provider: DataStoreProvider): RecordingListPreferencesRepo =
		RecordingsListPreferencesRepoImpl(provider.recordingsListSettingsDataStore)

    @Provides
    @Singleton
    fun providesSpeechEnhancementSettings(provider: DataStoreProvider): SpeechEnhancementSettingsRepo =
        SpeechEnhancementSettingsRepoImpl(provider.speechEnhancementSettingsDataStore)

    @Provides
    @Singleton
    fun providesAppearanceSettings(provider: DataStoreProvider): AppearanceSettingsRepository =
        AppearanceSettingsRepoImpl(provider.appearanceSettingsDataStore)
}
