package com.gosmartsignage.player.network.model.request

import org.simpleframework.xml.*

@Root(name = "soapenv:Envelope")
@NamespaceList(
    Namespace(reference = "http://schemas.xmlsoap.org/soap/envelope/", prefix = "soapenv"),
    Namespace(reference = "http://www.example.com/", prefix = "web")
)
data class SoapRequest @JvmOverloads constructor(

//    @Attribute(name = "xmlns:soapenv")
//    var soapenv: String = "http://schemas.xmlsoap.org/soap/envelope/",
//
//    @Attribute(name = "xmlns:web")
//    var xmlns: String = "http://www.example.com/",

    @field:Element(name = "soapenv:Body", required = false)
    var body: SoapRequestBody? = null

)