package com.shiftrovia.app

import java.time.ZoneId

/** Pay boundaries follow the employer's prepared configuration, independently of display region. */
fun AppState.payZone(employerId:String,fallback:ZoneId=ZoneId.systemDefault()):ZoneId =
    planning.pay.firstOrNull{it.employerId==employerId}?.let{ZoneId.of(it.zone)} ?: fallback
