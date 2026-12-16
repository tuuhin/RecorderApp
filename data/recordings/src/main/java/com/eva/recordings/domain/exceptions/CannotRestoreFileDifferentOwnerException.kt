package com.eva.recordings.domain.exceptions

internal class CannotRestoreFileDifferentOwnerException :
    Exception("Cannot restore files with a different owner, those files are not restored")
