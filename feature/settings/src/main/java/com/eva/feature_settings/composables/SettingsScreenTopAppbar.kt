package com.eva.feature_settings.composables

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenTopAppbar(
    modifier: Modifier = Modifier,
    navigation: @Composable () -> Unit,
    title: String? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {


}
