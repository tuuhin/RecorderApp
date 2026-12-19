package com.eva.recorderapp.navigation

import androidx.activity.ComponentActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class DeepLinkTestActivity : ComponentActivity() {

	@Inject
	lateinit var resolver: AppDeepLinkResolver
}
