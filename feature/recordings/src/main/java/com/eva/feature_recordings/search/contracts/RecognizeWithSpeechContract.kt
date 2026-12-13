package com.eva.feature_recordings.search.contracts

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.result.contract.ActivityResultContract
import com.eva.ui.R
import java.util.Locale

internal class RecognizeWithSpeechContract : ActivityResultContract<Unit, List<String>>() {

    override fun createIntent(context: Context, input: Unit): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH)
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH,
            )
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 2)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                context.getString(R.string.voice_search_prompt),
            )
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): List<String> {
        return intent?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.filterNotNull() ?: emptyList()
    }
}
