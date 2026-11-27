package com.shiftrovia.app.data
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName="salary_payments",foreignKeys=[ForeignKey(entity=EmployerEntity::class,parentColumns=["id"],childColumns=["employerId"],onDelete=ForeignKey.RESTRICT)],indices=[Index("employerId")])
data class SalaryEntity(@PrimaryKey val id:String,val employerId:String,val payload:String)
val MIGRATION_3_4=object:Migration(3,4){override fun migrate(db:SupportSQLiteDatabase){
    db.execSQL("CREATE TABLE IF NOT EXISTS salary_payments (id TEXT NOT NULL PRIMARY KEY, employerId TEXT NOT NULL, payload TEXT NOT NULL, FOREIGN KEY(employerId) REFERENCES employers(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_salary_payments_employerId ON salary_payments(employerId)")
}}
