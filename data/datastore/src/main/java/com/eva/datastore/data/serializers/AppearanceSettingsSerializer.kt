package com.eva.datastore.data.serializers

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.eva.datastore.proto.AppearanceSettingsProto
import com.eva.datastore.proto.appearanceSettingsProto
import com.google.protobuf.InvalidProtocolBufferException
import java.io.InputStream
import java.io.OutputStream

internal object AppearanceSettingsSerializer : Serializer<AppearanceSettingsProto> {

    override val defaultValue: AppearanceSettingsProto = appearanceSettingsProto {}

    override suspend fun readFrom(input: InputStream): AppearanceSettingsProto {
        try {
            return AppearanceSettingsProto.parseFrom(input)
        } catch (exception: InvalidProtocolBufferException) {
            throw CorruptionException("Cannot read .proto file", exception)
        }
    }

    override suspend fun writeTo(t: AppearanceSettingsProto, output: OutputStream) =
        t.writeTo(output)
}
