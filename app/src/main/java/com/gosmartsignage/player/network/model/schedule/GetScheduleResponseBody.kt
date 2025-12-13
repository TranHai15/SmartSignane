package com.gosmartsignage.player.network.model.schedule

import org.simpleframework.xml.Element
import org.simpleframework.xml.Root

@Root(name = "web:schedule", strict = false)
class GetScheduleResponseBody {
    @field:Element(name = "ScheduleXml", required = false)
    var scheduleXml: String? = null
}