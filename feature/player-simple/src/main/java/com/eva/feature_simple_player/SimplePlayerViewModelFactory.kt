package com.eva.feature_simple_player

import dagger.assisted.AssistedFactory

@AssistedFactory
internal interface SimplePlayerViewModelFactory {

    fun create(mediaURI: String): SimplePlayerViewModel
}
