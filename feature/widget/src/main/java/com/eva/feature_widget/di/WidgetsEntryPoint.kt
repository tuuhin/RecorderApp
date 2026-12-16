package com.eva.feature_widget.di

import com.eva.feature_widget.recorder.repository.RecorderWidgetRepo
import com.eva.use_case.usecases.GetRecordingsOfCurrentAppUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetsEntryPoint {

    // entry point for recordings
	fun providesCurrentAppRecordings(): GetRecordingsOfCurrentAppUseCase

    // entry point for widgets repo
    fun providesRecorderWidgetRepo(): RecorderWidgetRepo
}
