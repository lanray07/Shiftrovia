package com.shiftrovia.app.data

import android.content.ContentValues
import android.database.Cursor
import androidx.room.withTransaction
import com.shiftrovia.core.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.*
import java.util.UUID

/** Schema-scoped snapshots; validation precedes any replacement of the current records. */
class BackupStore(private val database:ShiftroviaDatabase,private val vault:DocumentVault) {
    private val tables=listOf("employers","jobs","salary_payments","patterns","skipped_occurrences","shifts","leave_records","leave_policies","pay_configs","timers","attachments","payslip_revisions")
    suspend fun export(password:CharArray):ByteArray=database.withTransaction {
        val db=database.openHelper.writableDatabase;val body=JSONObject().put("version",4);val rows=JSONObject();var count=0
        for(table in tables){val array=JSONArray();db.query("SELECT * FROM $table").use{cursor->while(cursor.moveToNext()) {require(++count<=20000);val row=JSONObject();cursor.columnNames.forEachIndexed{i,name->row.put(name,when(cursor.getType(i)){Cursor.FIELD_TYPE_NULL->JSONObject.NULL;Cursor.FIELD_TYPE_INTEGER->cursor.getLong(i);Cursor.FIELD_TYPE_STRING->cursor.getString(i);else->error("Unsupported data type")})};array.put(row)}};rows.put(table,array)}
        body.put("tables",rows)
        val documents=JSONArray();val metadata=rows.getJSONArray("attachments");var documentBytes=0L
        for(i in 0 until metadata.length()){val row=metadata.getJSONObject(i);documentBytes+=row.getLong("byteCount");require(documentBytes<=16*1024*1024);documents.put(JSONObject().put("id",row.getString("id")).put("mime",row.getString("mimeType")).put("data",android.util.Base64.encodeToString(vault.bytes(row.getString("id")),android.util.Base64.NO_WRAP)))}
        body.put("documents",documents)
        EncryptedBackup.encrypt(body.toString().toByteArray(Charsets.UTF_8),password)
    }
    suspend fun restore(encrypted:ByteArray,password:CharArray) {
        val plain=EncryptedBackup.decrypt(encrypted,password)
        val body=JSONObject(plain.toString(Charsets.UTF_8));require(body.getInt("version") in 2..4)
        val rows=body.getJSONObject("tables");if(body.getInt("version")==2)rows.put("jobs",JSONArray());if(body.getInt("version")<4)rows.put("salary_payments",JSONArray());require(rows.keys().asSequence().toSet()==tables.toSet())
        var count=0
        tables.forEach{table->val a=rows.getJSONArray(table);count+=a.length();require(count<=20000);for(i in 0 until a.length())validate(table,a.getJSONObject(i))}
        val newFiles=mutableListOf<AttachmentEntity>();val mapping=mutableMapOf<String,String>()
        try {
            val documents=body.getJSONArray("documents");var bytes=0
            for(i in 0 until documents.length()){val d=documents.getJSONObject(i);val old=d.getString("id");UUID.fromString(old);require(old !in mapping);val payload=android.util.Base64.decode(d.getString("data"),android.util.Base64.NO_WRAP);bytes+=payload.size;require(bytes<=16*1024*1024);val stored=vault.seal(payload,d.getString("mime"));newFiles+=stored;mapping[old]=stored.id}
            val attachments=rows.getJSONArray("attachments");require(attachments.length()==mapping.size)
            for(i in 0 until attachments.length()){val row=attachments.getJSONObject(i);val replacement=newFiles.first{it.id==mapping[row.getString("id")]};require(row.getString("mimeType")==replacement.mimeType&&row.getLong("byteCount")==replacement.byteCount);row.put("id",replacement.id)}
            val revisions=rows.getJSONArray("payslip_revisions")
            for(i in 0 until revisions.length()){val row=revisions.getJSONObject(i);if(!row.isNull("attachmentId")){row.put("attachmentId",mapping.getValue(row.getString("attachmentId")))}}
            var previousFiles=emptyList<String>()
            database.withTransaction {
                val db=database.openHelper.writableDatabase
                previousFiles=buildList{db.query("SELECT id FROM attachments").use{while(it.moveToNext())add(it.getString(0))}}
                val columns=tables.associateWith{table->buildSet{db.query("PRAGMA table_info($table)").use{while(it.moveToNext())add(it.getString(1))}}}
                for(table in tables){val a=rows.getJSONArray(table);for(i in 0 until a.length())require(a.getJSONObject(i).keys().asSequence().toSet()==columns.getValue(table))}
                database.records().eraseRecords()
                for(table in tables){val a=rows.getJSONArray(table);for(i in 0 until a.length()){val row=a.getJSONObject(i);val values=ContentValues();row.keys().forEach{column->when(val value=row.get(column)){JSONObject.NULL->values.putNull(column);is Number->values.put(column,value.toLong());is String->values.put(column,value);else->error("Invalid record")}};db.insert(table,android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT,values)}}
                db.query("PRAGMA foreign_key_check").use{require(!it.moveToFirst())}
            }
            // The committed replacement must stay intact even if obsolete-file cleanup fails.
            previousFiles.forEach{runCatching{vault.remove(it)}}
        } catch(error:Exception){newFiles.forEach{vault.remove(it.id)};throw error}
        finally {plain.fill(0)}
    }
    private fun validate(table:String,row:JSONObject){
        row.keys().forEach{key->val value=row.get(key);require(value !is Number||value is Int||value is Long){"Fractional storage integer"}}
        when(table){
            "salary_payments"->{val s=Codec.readSalary(row.getString("payload"));require(s.id==row.getString("id")&&s.employerId==row.getString("employerId"))}
            "employers"->{MoneyPolicy(row.getString("currency"));require(row.getString("name").isNotBlank());if(!row.isNull("rate")){val rate=decimal(row.getString("rate"));validateAmount(rate);require(rate>=ZERO)}}
            "shifts"->{val shift=Codec.readShift(row.getString("payload"));require(shift.id==row.getString("id")&&shift.employerId==row.getString("employerId"))}
            "jobs"->{require(row.getString("title").isNotBlank());LocalDate.parse(row.getString("effectiveFrom"));MoneyPolicy(row.getString("currency"));if(!row.isNull("rate")){val rate=decimal(row.getString("rate"));validateAmount(rate);require(rate>=ZERO)}}
            "payslip_revisions"->{val slip=Codec.readPayslip(row.getString("slipJson"));val estimate=Codec.readEstimate(row.getString("estimateJson"));Codec.readComparison(row.getString("comparisonJson"));require(slip.id==row.getString("payslipId")&&slip.employerId==row.getString("employerId")&&estimate.period.employerId==slip.employerId);require(row.getInt("revision")>0);Instant.parse(row.getString("createdAt"))}
            "leave_records"->{require(row.getLong("minutes")>0);LocalDate.parse(row.getString("date"))}
            "leave_policies"->{require(row.getLong("entitlementMinutes")>=0&&LocalDate.parse(row.getString("endInclusive"))>=LocalDate.parse(row.getString("start")))}
            "pay_configs"->{PayFrequency.valueOf(row.getString("frequency"));LocalDate.parse(row.getString("anchor"));ZoneId.of(row.getString("zone"));Allocation.valueOf(row.getString("allocation"));if(!row.isNull("payday"))LocalDate.parse(row.getString("payday"))}
            "patterns"->{LocalDate.parse(row.getString("anchor"));ZoneId.of(row.getString("zone"));val cycle=JSONArray(row.getString("cycleJson"));require(cycle.length() in 1..366);for(i in 0 until cycle.length()){val d=cycle.getJSONObject(i);PatternDay(if(d.isNull("start"))null else LocalTime.parse(d.getString("start")),d.getLong("minutes"))}}
            "timers"->{Instant.parse(row.getString("start"));if(!row.isNull("breakStart"))Instant.parse(row.getString("breakStart"));Codec.readBreaks(row.getString("breaksJson"))}
            "attachments"->{UUID.fromString(row.getString("id"));require(row.getLong("byteCount") in 1..15L*1024*1024)}
        }
    }
}
