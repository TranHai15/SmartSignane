package com.gosmartsignage.player.network.model.request

import com.gosmartsignage.player.network.model.schedule.GetScheduleRequestBody
import com.gosmartsignage.player.network.model.display.RegisterDisplayRequestBody
import org.simpleframework.xml.Element
import org.simpleframework.xml.Root

@Root(name = "soapenv:Body", strict = false)
data class SoapRequestBody @JvmOverloads constructor(

    @field:Element(name = "web:registerDisplay", required = false)
    var registerDisplayData: RegisterDisplayRequestBody? = null,

    @field:Element(name = "web:schedule", required = false)
    var getScheduleBody: GetScheduleRequestBody? = null
)