package com.gosmartsignage.player.work.event

class StartSyncDataEvent
class EndSyncDataEvent( val isSuccess: Boolean, val isNewSchedule: Boolean)

class MessageSyncDataEvent(val message: String)