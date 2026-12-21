package com.eva.testing.runtime

import kotlinx.datetime.ExperimentalForInheritanceTimeZoneApi
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext

@OptIn(ExperimentalForInheritanceTimeZoneApi::class)
object TestTimeZoneContext : TimeZoneContext {

    const val TIME_ZONE_ID = "Asia/Kolkata"

    override fun currentTimeZoneId(): String = TIME_ZONE_ID

    override fun get(id: String): TimeZone = TimeZoneContext.System.get(id)

    override fun getOrNull(id: String): TimeZone? = TimeZoneContext.System.getOrNull(id)

    override fun availableZoneIds(): Set<String> = TimeZoneContext.System.availableZoneIds()
}
