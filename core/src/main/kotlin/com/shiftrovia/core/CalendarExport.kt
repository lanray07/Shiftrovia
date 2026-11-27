package com.shiftrovia.core

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

fun calendarIcs(shifts:List<Shift>, summary:String, stamp:Instant=Instant.now()):String {
    fun escape(value:String)=value.replace("\\","\\\\").replace("\r","").replace("\n","\\n").replace(";","\\;").replace(",","\\,")
    val format=DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
    val lines=mutableListOf("BEGIN:VCALENDAR","VERSION:2.0","PRODID:-//Shiftrovia//Personal Shift Records//EN","CALSCALE:GREGORIAN")
    shifts.forEach{s->lines+=listOf("BEGIN:VEVENT","UID:${escape(s.id)}@shiftrovia.local","DTSTAMP:${format.format(stamp)}","DTSTART:${format.format(s.start.toInstant())}","DTEND:${format.format(s.end.toInstant())}","SUMMARY:${escape(summary)}","STATUS:${if(s.status==ShiftStatus.CANCELLED)"CANCELLED" else "TENTATIVE"}","END:VEVENT")}
    lines+="END:VCALENDAR"
    // Fold on UTF-8 byte boundaries without splitting a code point (RFC 5545 section 3.1).
    return lines.joinToString("\r\n"){line->val out=StringBuilder();var bytes=0;line.codePoints().forEach{cp->val text=String(Character.toChars(cp));val length=text.toByteArray(Charsets.UTF_8).size;if(bytes+length>75){out.append("\r\n ");bytes=1};out.append(text);bytes+=length};out.toString()}+"\r\n"
}
