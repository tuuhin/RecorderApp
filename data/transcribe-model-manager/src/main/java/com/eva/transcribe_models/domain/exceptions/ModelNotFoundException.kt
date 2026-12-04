package com.eva.transcribe_models.domain.exceptions

class ModelNotFoundException(type: String) :
    Exception("Unable to find model at the given path of type :$type")

