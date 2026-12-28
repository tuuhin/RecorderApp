package com.eva.feature_recordings.rename.viewmodels

import dagger.assisted.AssistedFactory

@AssistedFactory
internal interface RenameViewmodelFactory {

    fun create(recordingId: Long): RenameDialogViewModel
}
