package com.eva.worker

internal object WorkerParams {

    // remove trash recording worker params
    const val REMOVE_TRASH_RECORDING_SUCCESS_KEY = "remove_trash_recording_api_29_success"
    const val REMOVE_TRASH_RECORDING_FAILED_KEY = "remove_trash_recordings_api_29_failed"

    // update path worker
    const val UPDATE_RECORDING_PATH_SUCCESS_KEY = "update_path_success"
    const val UPDATE_RECORDING_PATH_FAILED_KEY = "update_path_failed_key"


    // input data
    const val WORK_DATA_FILE_URI = "WORK_DATA_EDIT_ITEM_FILE_URI"
    const val WORK_DATA_FILE_NAME = "WORK_FILE_NAME"
    const val WORK_DATA_FILE_MIME_TYPE = "WORK FILE_MIME_TYPE"

    //success
    const val WORK_SAVE_EDITED_ITEM_REMOVE_EXTRA_FILE = "REMOVE FILE AFTER WORK"
    const val WORK_SAVE_EDITED_ITEM_GOOD = "SUCCESSFULLY_COPIED CONTENT"

    // failure reasons
    const val WORK_DATA_REQUIRED_ITEMS_NOT_FOUND = "WORK_DATA REQUIREMENTS NOT FOUND"
    const val WORK_SAVE_EDITED_ITEM_FAILED = "SAVE EDIT ITEM CONTENT FAILED"
    const val WORK_DATA_SAVE_EDITED_ITEM_FILE_NAME_NOT_PROVIDED =
        "FILE NAME IS REQUIRED IS NOT PROVIDED"
    const val WORK_DATA_SAVE_EDITED_ITEM_FILE_URI_NOT_PROVIDED =
        "FILE URI IS REQUIRED TO COPY THE CONTENTS OF THE FILE"
    const val WORK_DATA_SAVE_EDITED_ITEM_FILE_INVALID = "WRONG URI PROVIDED SHOULD BE A FILE"

    // stt model download& delete
    const val WORKER_TAG_STT_MODEL = "STT_MODEL"
    const val WORK_DATA_STT_MODEL_ID = "WORK_DATA_STT_MODEL_ID"
    const val WORK_DATA_STT_MODEL_LIST_ID = "WORK_DATA_STT_MODELS_ID"

    const val WORK_DATA_SST_MODEL_WORK_SUCCESS = "WORKER_DATA_STT_MODEL_WORK_SUCCESS"
    const val WORK_DATA_SST_MODEL_WORK_FAILED = "WORKED_DATA_STT_MODEL_WORK_FAILED"
    const val WORK_DATA_WORK_PROGRESS_PERCENTAGE = "WORK_DATA_WORK_PROGRESS_PERCENTAGE"
    const val WORK_DATA_WORK_PROGRESS_MESSAGE = "WORK_DATA_WORK_PROGRESS_MESSAGE"

    // messages
    const val WORK_DATA_SST_MODEL_ID_MISSING = "Required sst model id missing cannot download"
    const val WORK_DATA_FAILED_DELETE_MODEL = "Cannot delete the model please try again later"
    const val WORK_DATA_SUCCESS_DELETE_MODEL = "Successfully deleted the model"

    // speech enhancement model download
    const val WORKER_TAG_SPEECH_MODEL = "SPEECH_MODEL"
    const val WORK_DATA_SPEECH_MODEL_ID = "WORK_DATA_SPEECH_MODEL_ID"
    const val WORK_DATA_SPEECH_MODEL_WORK_SUCCESS = "WORKER_DATA_SPEECH_MODEL_WORK_SUCCESS"
    const val WORK_DATA_SPEECH_MODEL_WORK_FAILED = "WORKED_DATA_SPEECH_MODEL_WORK_FAILED"

    // common tags
    const val ON_DEVICE_AI_MODEL_DOWNLOAD_TAG = "ON_DEVICE_AI_MODEL_DOWNLOADER"
}
