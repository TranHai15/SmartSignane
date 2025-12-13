package com.gosmartsignage.player.network.model.response

import org.simpleframework.xml.*

@Root(name = "SOAP-ENV:Envelope")
@NamespaceList(
    Namespace(reference = "http://schemas.xmlsoap.org/soap/envelope/", prefix = "SOAP-ENV"),
    Namespace(reference = "urn:xmds", prefix = "ns1"),
    Namespace(reference = "http://www.w3.org/2001/XMLSchema", prefix = "xsd"),
    Namespace(reference = "http://www.w3.org/2001/XMLSchema-instance", prefix = "xsi"),
    Namespace(reference = "http://schemas.xmlsoap.org/soap/encoding/", prefix = "SOAP-ENC")
)
data class SoapResponse(
    @field:Attribute(name = "encodingStyle", required = false)
    var encodingStyle: String = "",

    @field:Element(name = "Body", required = false)
    var body: SoapResponseBody? = null
)