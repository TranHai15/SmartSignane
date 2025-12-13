package com.gosmartsignage.player.network.model.convert

interface IConverter<S, D> {

    fun convert(source: S): D
}