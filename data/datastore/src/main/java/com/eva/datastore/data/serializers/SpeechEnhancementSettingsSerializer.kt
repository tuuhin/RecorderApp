package com.eva.datastore.data.serializers

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.eva.datastore.proto.SpeechEnhancementSettingsProto
import com.eva.datastore.proto.speechEnhancementSettingsProto
import java.io.InputStream
import java.io.OutputStream

internal object SpeechEnhancementSettingsSerializer : Serializer<SpeechEnhancementSettingsProto> {

    override val defaultValue: SpeechEnhancementSettingsProto
        get() = speechEnhancementSettingsProto { }

    override suspend fun readFrom(input: InputStream): SpeechEnhancementSettingsProto {
        return try {
            SpeechEnhancementSettingsProto.parseFrom(input)
        } catch (e: CorruptionException) {
            throw e
        }
    }

    override suspend fun writeTo(t: SpeechEnhancementSettingsProto, output: OutputStream) =
        t.writeTo(output)
}
