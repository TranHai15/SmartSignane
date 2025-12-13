package com.gosmartsignage.player.model

class MessageInfo(var message: String,
                  var type: MESSAGE_TYPE) {



    enum class MESSAGE_TYPE{
        ERROR, SUCCESS
    }
}