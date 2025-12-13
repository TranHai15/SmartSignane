package com.gosmartsignage.player.network.model.display

import org.simpleframework.xml.Element
import org.simpleframework.xml.Root

@Root(name = "RegisterDisplayResponse", strict = false)
data class RegisterDisplayResponseBody @JvmOverloads constructor(
    @field:Element(name = "ActivationMessage", required = false)
    var activationMessage: String? = null,
)