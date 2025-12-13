package com.gosmartsignage.player.encryptor

import org.simpleframework.xml.Element
import org.simpleframework.xml.Root

@Root(name = "RSAKeyValue", strict = false)
class RSAKeyData {
    @field:Element(name = "Modulus", required = false)
    var modulus: String? = null

    @field:Element(name = "Exponent", required = false)
    var exponent: String? = null

    @field:Element(name = "P", required = false)
    var pValue: String? = null

    @field:Element(name = "Q", required = false)
    var qValue: String? = null

    @field:Element(name = "DP", required = false)
    var dpValue: String? = null

    @field:Element(name = "DQ", required = false)
    var dqValue: String? = null

    @field:Element(name = "InverseQ", required = false)
    var inverseQValue: String? = null

    @field:Element(name = "D", required = false)
    var dValue: String? = null
}