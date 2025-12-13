package com.gosmartsignage.player.network.model.display

import org.simpleframework.xml.Element
import org.simpleframework.xml.Root

@Root(name = "web:registerDisplay", strict = false)
data class RegisterDisplayRequestBody @JvmOverloads constructor(

    @field:Element(name = "serverKey", required = false)
    var serverKey: String? = null,

    @field:Element(name = "hardwareKey", required = false)
    var hardwareKey: String? = null,

    @field:Element(name = "displayName", required = false)
    var displayName: String? = null,

    @field:Element(name = "clientType", required = false)
    var clientType: String? = null,

    @field:Element(name = "clientVersion", required = false)
    var clientVersion: String? = null,

    @field:Element(name = "clientCode", required = false)
    var clientCode: String? = null,

    @field:Element(name = "operatingSystem", required = false)
    var operatingSystem: String? = null,

    @field:Element(name = "macAddress", required = false)
    var macAddress: String? = null,

)