package com.eva.billing.naivgation

import com.eva.navigation.ProFeature

sealed interface NavigateToProEvent<T> {

    data class OpenProFeature<T>(val key: T) : NavigateToProEvent<T>
    data class OpenFeatureExplainer<T>(val feature: ProFeature) : NavigateToProEvent<T>
}
