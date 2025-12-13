package com.gosmartsignage.player.network.model.display

import org.simpleframework.xml.Attribute
import org.simpleframework.xml.Root

@Root(name = "display", strict = false)
class DisplayData {

    @field:Attribute(name = "date", required = false)
    var date: String? = null

    @field:Attribute(name = "timezone", required = false)
    var timezone: String? = null

    @field:Attribute(name = "status", required = false)
    var status: String? = null

    @field:Attribute(name = "code", required = false)
    var code: String? = null

    @field:Attribute(name = "message", required = false)
    var message: String? = null

    @field:Attribute(name = "checkSchedule", required = false)
    var checkSchedule: String? = null

    @field:Attribute(name = "checkRf", required = false)
    var checkRf: String? = null
}