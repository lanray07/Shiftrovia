package com.shiftrovia.app.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName="jobs",foreignKeys=[ForeignKey(entity=EmployerEntity::class,parentColumns=["id"],childColumns=["employerId"],onDelete=ForeignKey.RESTRICT)],indices=[Index("employerId")])
data class JobEntity(@PrimaryKey val id:String,val employerId:String,val title:String,val rate:String?,val currency:String,val effectiveFrom:String,val archived:Boolean=false)
val MIGRATION_2_3=object:Migration(2,3){override fun migrate(db:SupportSQLiteDatabase){
    db.execSQL("CREATE TABLE IF NOT EXISTS jobs (id TEXT NOT NULL PRIMARY KEY, employerId TEXT NOT NULL, title TEXT NOT NULL, rate TEXT, currency TEXT NOT NULL, effectiveFrom TEXT NOT NULL, archived INTEGER NOT NULL, FOREIGN KEY(employerId) REFERENCES employers(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_jobs_employerId ON jobs(employerId)")
}}
