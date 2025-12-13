package com.gosmartsignage.player.network.model.schedule

import org.simpleframework.xml.Element
import org.simpleframework.xml.Root

@Root(name = "web:schedule", strict = false)
data class GetScheduleRequestBody @JvmOverloads constructor(

    @field:Element(name = "serverKey", required = false)
    var serverKey: String? = null,

    @field:Element(name = "hardwareKey", required = false)
    var hardwareKey: String? = null

)