package com.shiftrovia.app.ui

import java.util.Locale
import java.util.Currency
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

data class DisplayPreferences(val region:String="",val currency:String="GBP",val isoDates:Boolean=false,val clock:String="device") {
    init { require(region.isEmpty() || region in Locale.getISOCountries());Currency.getInstance(currency);require(clock in listOf("device","12","24")) }
    fun regionalLocale(language:Locale):Locale=if(region.isEmpty())language else Locale.Builder().setLocale(language).setRegion(region).build()
    fun dateFormatter(language:Locale,style:FormatStyle=FormatStyle.MEDIUM):DateTimeFormatter=(if(isoDates)DateTimeFormatter.ISO_LOCAL_DATE else DateTimeFormatter.ofLocalizedDate(style)).withLocale(regionalLocale(language))
    fun timeFormatter(language:Locale,device24:Boolean):DateTimeFormatter=DateTimeFormatter.ofPattern(if(clock=="24" || clock=="device"&&device24)"HH:mm" else "h:mm a",regionalLocale(language))
}
