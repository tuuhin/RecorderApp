@file:OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)

package com.eva.recorder.data.service

import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.bookmarks.domain.provider.RecordingBookmarksProvider
import com.eva.datastore.domain.repository.TranscriptionSettingsRepo
import com.eva.foundation.result.Resource
import com.eva.foundation.time.roundToClosestSeconds
import com.eva.foundation.time.toDuration
import com.eva.notifications.domain.NotificationConstants
import com.eva.recorder.R
import com.eva.recorder.data.VoiceRecorderManager
import com.eva.recorder.domain.RecorderWidgetInteractor
import com.eva.recorder.domain.models.RecordedPoint
import com.eva.recorder.domain.models.RecorderAction
import com.eva.recorder.domain.models.RecorderState
import com.eva.transcribe_core.domain.models.TranscriptionResult
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.provider.RecordingsTranscriptionProvider
import com.eva.use_case.usecases.BluetoothScoUseCase
import com.eva.use_case.usecases.PhoneStateObserverUseCase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime


@AndroidEntryPoint
internal class VoiceRecorderService : LifecycleService() {

    @Inject
    lateinit var voiceRecorder: VoiceRecorderManager

    @Inject
    lateinit var bluetoothScoUseCase: BluetoothScoUseCase

    @Inject
    lateinit var phoneStateObserverUseCase: PhoneStateObserverUseCase

    @Inject
    lateinit var bookmarksProvider: RecordingBookmarksProvider

    @Inject
    lateinit var widgetFacade: RecorderWidgetInteractor

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var transcriptionSettings: TranscriptionSettingsRepo

    @Inject
    lateinit var sttModelsRepository: STTModelsRepository

    @Inject
    lateinit var recordingsTranscriptionProvider: RecordingsTranscriptionProvider

    @Inject
    lateinit var analyticsManager: AnalyticsManager

    private val binder = LocalBinder()
    private val _bookMarks = MutableStateFlow(emptySet<LocalTime>())
    private val _warnings = Channel<String>(Channel.BUFFERED)
    private val _transcription = MutableStateFlow<TranscriptionResult>(TranscriptionResult.Idle)

    // a lazy collector keeps it a singleton flow and lazy so that it not breaks the initilization part
    private val _amplitudes: SharedFlow<List<RecordedPoint>> by lazy {
        voiceRecorder.dataPoints.shareIn(scope = lifecycleScope, started = SharingStarted.Eagerly, replay = 1)
    }

    private val finalTranscriptionList = mutableListOf<TranscriptionResult.Success>()

    private var _transcriptSetupJob: Job? = null
    private var _transcriptCollectionJob: Job? = null

    inner class LocalBinder : Binder(), RecorderDataInterface {

        override val recorderTime: Flow<LocalTime>
            get() = voiceRecorder.recorderTimer.sample(100.milliseconds)

        override val recorderState: StateFlow<RecorderState>
            get() = voiceRecorder.recorderState

        override val amplitudes: Flow<List<RecordedPoint>>
            get() = _amplitudes

        override val bookMarks: Flow<Set<Duration>>
            get() = _bookMarks.mapLatest { bookMarks ->
                // convert it to set such that common items are subtracted
                bookMarks.map(LocalTime::toDuration).toSet()
            }

        override val transcript: Flow<TranscriptionResult>
            get() = _transcription

        override val warnings: Flow<String>
            get() = _warnings.receiveAsFlow()
    }

    /**
     * Recorder timer sampled per 1 seconds
     */
    private val widgetTimer: Flow<LocalTime>
        get() = voiceRecorder.recorderTimer.sample(1.seconds)

    /**
     * Notification timer check the seconds params
     */
    private val notificationTimer: Flow<LocalTime>
        get() = voiceRecorder.recorderTimer
            .distinctUntilChanged { old, new -> old.second == new.second }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        Log.d(TAG, "SERVICE BOUNDED")
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        try {
            // check use case
            lifecycleScope.launch {
                bluetoothScoUseCase.startConnectionIfAllowed()
            }
            // read phone states
            observeChangingPhoneState()
            // inform bt connect
            showBluetoothConnectedToast()
            // update the notification
            readTimerAndUpdateNotification()
            // update widget state
            updateRecorderWidgetState()
            Log.i(TAG, "SERVICE CREATED WITH OBSERVERS")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        when (intent?.action) {
            RecorderAction.StartRecorderAction.action -> onStartRecording()
            RecorderAction.ResumeRecorderAction.action -> onResumeRecording()
            RecorderAction.PauseRecorderAction.action -> onPauseRecording()
            RecorderAction.StopRecorderAction.action -> onStopRecording()
            RecorderAction.CancelRecorderAction.action -> onCancelRecording()
            RecorderAction.AddBookMarkAction.action -> addBookMark()
        }
        // not sticky so if there is a process killed android don't recreate this service
        // thus there is no null intent delivered
        return START_NOT_STICKY
    }


    private fun showBluetoothConnectedToast() = lifecycleScope.launch {
        bluetoothScoUseCase.observeConnectedState(onStateConnected = ::showScoConnectToast)
    }

    private fun observeChangingPhoneState() {
        voiceRecorder.recorderState.onEach {
            phoneStateObserverUseCase.checkIfAllowedAndRinging(
                isRecording = it == RecorderState.RECORDING,
                onPhoneRinging = {
                    analyticsManager.track(AnalyticsEvent.RecordingCallInterrupted)
                    phoneRingingToast()
                    onPauseRecording()
                },
            )

        }.launchIn(lifecycleScope)
    }


    private fun readTimerAndUpdateNotification() {
        combine(notificationTimer, voiceRecorder.recorderState) { time, state ->
            when (state) {
                RecorderState.RECORDING -> notificationHelper.showNotificationDuringRecording(time)
                RecorderState.COMPLETED -> notificationHelper.showRecordingDoneNotification()
                else -> {}
            }
        }.launchIn(lifecycleScope)
    }

    private fun updateRecorderWidgetState() {
        combine(widgetTimer, voiceRecorder.recorderState) { time, state ->
            // update the widget
            widgetFacade.updateWidget(state, time)
        }.launchIn(lifecycleScope)
    }

    private fun onStartRecording() {
        // set the foreground first before starting
        val hasStarted = startVoiceRecorderService(
            NotificationConstants.RECORDER_NOTIFICATION_ID,
            notificationHelper.timerNotification,
        )
        if (!hasStarted) {
            onForegroundStartFailed(recorderStarted = false)
            return
        }
        analyticsManager.track(event = AnalyticsEvent.RecordingBackgroundServiceStarted)
        //start the recorder
        lifecycleScope.launch { voiceRecorder.startRecording() }.invokeOnCompletion {
            // start foreground service
            val isReady = startVoiceRecorderService(
                NotificationConstants.RECORDER_NOTIFICATION_ID,
                notificationHelper.timerNotification,
            )
            if (!isReady) onForegroundStartFailed(recorderStarted = true)
        }
        // on start recording prepare the transcriptions engine
        _transcriptSetupJob = lifecycleScope.launch { voiceRecorder.initTranscriptions() }
        // single collector of the transcription flow, completed segments are persisted on stop
        startTranscriptionCollector()
    }

    private fun startTranscriptionCollector() {
        finalTranscriptionList.clear()
        // cancel the job launch and observer
        _transcriptCollectionJob?.cancel()
        _transcriptCollectionJob = lifecycleScope.launch {
            voiceRecorder.transcription.onEach { result ->
                // update the value and if not realtime add the results
                _transcription.value = result
                if (result is TranscriptionResult.Success && !result.isRealtime)
                    finalTranscriptionList.add(result)

            }.launchIn(this)
        }
    }

    private fun stopTranscriptionJob() {
        // stop should cancel the previous job and clean the transcript instance
        _transcriptSetupJob?.cancel()
        _transcriptSetupJob = null

        _transcriptCollectionJob?.cancel()
        _transcriptCollectionJob = null

        // reset and clear the list
        _transcription.value = TranscriptionResult.Idle
        finalTranscriptionList.clear()
        voiceRecorder.transcriptCleanUp()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        // just a log.
        Log.d(TAG, "SERVICE UN_BOUNDED")
        return super.onUnbind(intent)
    }

    private fun onResumeRecording() {
        //update the notification
        notificationHelper.setOnResumeNotification()
        //resume recording
        lifecycleScope.launch {
            voiceRecorder.resumeRecording()
        }
    }

    private fun onPauseRecording() {
        //update the notification
        notificationHelper.setOnPauseNotification()
        //pause recording
        lifecycleScope.launch {
            voiceRecorder.pauseRecording()
        }
    }

    private fun onCancelRecording() {
        lifecycleScope.launch {
            // cancel recording
            voiceRecorder.cancelRecording()
            // release the transcription model
            stopTranscriptionJob()
            //clear bookmarks
            clearBookMarks()
            //update widget
            widgetFacade.resetWidget()
        }.invokeOnCompletion {
            // stop the foreground
            stopForeground(STOP_FOREGROUND_REMOVE)
            // stop the service
            stopSelf()
        }
    }

    private fun onStopRecording() {
        // stop the recording
        lifecycleScope.launch {
            val timeBeforeSave = voiceRecorder.recorderTimer.value
            voiceRecorder.stopRecording().fold(
                onSuccess = { recordingId ->
                    analyticsManager.track(AnalyticsEvent.RecordingSaved)
                    clearAndSaveBookMarks(recordingId, timeBeforeSave)
                    // again show the notification
                    notificationHelper.showCompletedNotificationWithIntent(recordingId)
                    // flush the trailing segment and persist the completed transcriptions
                    saveCompletedTranscriptions(recordingId)
                },
                onFailure = { error ->
                    analyticsManager.track(
                        AnalyticsEvent.RecordingFailed,
                        mapOf(AnalyticsProperty.Reason to "save_failed"),
                    )
                    val message = error.message ?: ""
                    showSaveRecordingErrorMessage(message)
                },
            )
            // release the transcription model
            stopTranscriptionJob()
            //update widget
            widgetFacade.resetWidget()
        }.invokeOnCompletion {
            //clear and save bookmarks
            // stop the foreground
            stopForeground(STOP_FOREGROUND_REMOVE)
            // stop the service
            stopSelf()
        }
    }

    private fun onForegroundStartFailed(recorderStarted: Boolean) {
        Log.e(TAG, "FAILED TO START THE FOREGROUND SERVICE")
        analyticsManager.track(
            event = AnalyticsEvent.RecordingFailed,
            properties = mapOf(AnalyticsProperty.Reason to "foreground_start_failed"),
        )
        _warnings.trySend(getString(R.string.recorder_foreground_start_failed))
        if (recorderStarted) onStopRecording() else stopSelf()
    }


    private suspend fun saveCompletedTranscriptions(recordingId: Long) {
        try {
            // flush out the results
            voiceRecorder.flushTranscriptions()

            val settings = transcriptionSettings.setting()
            val modelId = settings.modelId
            if (!settings.isEnabled || modelId == null) {
                Log.d(TAG, "TRANSCRIPTION IS DISABLED OR NO MODEL IS SELECTED")
                return
            }
            val segments = finalTranscriptionList.toList()
            if (segments.isEmpty()) {
                Log.d(TAG, "NO COMPLETED TRANSCRIPTION SEGMENTS TO SAVE")
                return
            }

            val model = sttModelsRepository.readModelByLanguage(modelId).getOrNull()
            if (model == null) {
                Log.w(TAG, "UNABLE TO RESOLVE THE TRANSCRIPTION MODEL $modelId")
                return
            }

            val blocks = segments.map { success ->
                val duration = success.segmentDuration
                TranscriptionBlockModel(
                    text = success.segment.text,
                    start = duration?.start ?: Duration.ZERO,
                    end = duration?.endInclusive ?: Duration.ZERO,
                )
            }
            recordingsTranscriptionProvider.saveTranscription(
                recordingId = recordingId,
                modelId = modelId,
                modelLocale = model.locale,
                isRealtime = true,
                blocks = blocks,
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "FAILED TO FINISH OR SAVE THE TRANSCRIPTIONS", e)
        }
    }

    private fun addBookMark() {

        val timeWhenClicked = voiceRecorder.recorderTimer.value
        val closestSecond = timeWhenClicked.roundToClosestSeconds()
        val lastBookMark = _bookMarks.value.lastOrNull()

        // Bookmarking is too fast
        if (lastBookMark != null && timeWhenClicked.toMillisecondOfDay() - lastBookMark.toMillisecondOfDay() < 500) {
            Log.w(TAG, "BOOKMARKING TOO CLOSE CLIPS IS NOT ALLOWED")
            val message = applicationContext.getString(R.string.bookmarks_too_fast_warning)
            _warnings.trySend(message)
            return
        }

        // Add it to bookmarks being a set if its already present its ignored
        Log.d(TAG, "BOOKMARKS ADDED :$closestSecond")
        if (closestSecond !in _bookMarks.value) {
            _bookMarks.update { it + closestSecond }
            analyticsManager.track(
                AnalyticsEvent.BookmarkCreated,
                mapOf(AnalyticsProperty.Source to "recorder"),
            )
        }
    }

    private suspend fun clearAndSaveBookMarks(recordingId: Long, lastRecordedTime: LocalTime) {
        // no need to perform any actions if bookmarks is empty
        if (_bookMarks.value.isEmpty()) return
        // add the coroutines on a different coroutine
        val job = lifecycleScope.launch {
            // filter the bookmarks
            val bookmarks = _bookMarks.value
                .filter { it <= lastRecordedTime }
                .toSet()

            Log.d(TAG, "SAVING ${bookmarks.size} BOOKMARKS ")

            val result = bookmarksProvider.createBookMarks(
                recordingId = recordingId,
                points = bookmarks,
            )
            when (result) {
                is Resource.Error -> {
                    val message = result.message ?: result.error.message ?: "ERROR"
                    Log.wtf(TAG, message)
                }

                is Resource.Success -> showBookmarksSavedMessage()
                else -> {}
            }
        }
        Log.d(TAG, "BOOKMARKS SAVED")
        // add logic to save bookmarks
        Log.d(TAG, "BOOKMARKS CLEARED")
        _bookMarks.update { emptySet() }
        // waits for the job completion
        job.join()
    }

    private fun clearBookMarks() {
        Log.d(TAG, "BOOKMARKS CLEARED")
        _bookMarks.update { emptySet() }
    }

    override fun onDestroy() {
        // close sco connection
        bluetoothScoUseCase.closeConnectionIfPresent()
        // resources are cleared
        voiceRecorder.releaseResources()
        // release transcript
        stopTranscriptionJob()
        Log.i(TAG, "RECORDER SERVICE DESTROYED")
        super.onDestroy()
    }

    companion object {
        private const val TAG = "VOICE_RECORDER_SERVICE"
    }
}
