package com.eva.feature_transcriptions.viewmodel

import dagger.assisted.AssistedFactory

@AssistedFactory
internal interface TranscriptionsViewmodelFactory {

    fun create(audioId: Long): TranscriptionsViewModel
}
