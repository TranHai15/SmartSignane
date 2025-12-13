package com.gosmartsignage.player.network.model.schedule

import org.simpleframework.xml.Attribute
import org.simpleframework.xml.ElementList
import org.simpleframework.xml.Root

@Root(name = "schedule", strict = false)
class ScheduleData {

    @field:Attribute(name = "generated", required = false)
    var generated: String? = null

    @field:ElementList(name = "layout", entry = "layout", required = false, inline = true)
    var scheduleLayoutList: List<LayoutScheduleData>? = null
}