package com.eva.datastore.domain.enums

enum class EnhancementPreset(val presetId: String) {

    QUIET_ROOM("quiet_room"),
    OPEN_OFFICE("open_office"),
    STREET("street"),
    PODCAST("podcast"),
    CAFE("cafe"),
    VOICE_CALL("voice_call"),
    CUSTOM("custom");

    companion object {
        val DEFAULT: EnhancementPreset = OPEN_OFFICE

        fun fromId(id: String?): EnhancementPreset =
            entries.firstOrNull { it.presetId == id } ?: DEFAULT
    }
}
