package com.gosmartsignage.player.network.model.schedule

import org.simpleframework.xml.ElementList
import org.simpleframework.xml.Root

@Root(name = "dependents", strict = false)
class DependentData {
    @field:ElementList(name = "file", entry = "file", required = false, inline = true)
    var fileList: List<String>? = null
}