package com.gosmartsignage.player.network.model.response

import com.gosmartsignage.player.network.model.display.RegisterDisplayResponseBody
import com.gosmartsignage.player.network.model.schedule.GetScheduleResponseBody
import org.simpleframework.xml.Element
import org.simpleframework.xml.Root

@Root(name = "Body", strict = false)
data class SoapResponseBody @JvmOverloads constructor(

    @field:Element(name = "RegisterDisplayResponse", required = false)
    var registerDisplayData: RegisterDisplayResponseBody? = null,

    @field:Element(name = "ScheduleResponse", required = false)
    var scheduleResponseBody: GetScheduleResponseBody? = null
)