package com.gosmartsignage.player.network.model.schedule

import org.simpleframework.xml.Attribute
import org.simpleframework.xml.Element
import org.simpleframework.xml.Root

@Root(name = "layout", strict = false)
class LayoutScheduleData {

    @field:Attribute(name = "file", required = false)
    var file: String? = null

    @field:Attribute(name = "fromdt", required = false)
    var fromdt: String? = null

    @field:Attribute(name = "todt", required = false)
    var todt: String? = null

    @field:Attribute(name = "scheduleid", required = false)
    var scheduleid: String? = null

    @field:Attribute(name = "priority", required = false)
    var priority: String? = null

    @field:Attribute(name = "dependents", required = false)
    var dependents: String? = null

    @field:Element(name = "dependents", required = false)
    var dependentData: DependentData? = null
}