package mms5.onepagebook.com.onlyonesms.db

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.ArrayList

class SQLiteDBCallHelperDao (context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    private var mContext: Context? = null


    init {
        mContext = context
    }


    // Creating Tables
    override fun onCreate(db: SQLiteDatabase) {

        val CREATE_WEIGHT_TABLE = "CREATE TABLE $TABLE_CALL_LIST($KEY_SEQ INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_NUMBER VARCHAR, $KEY_NAME KEY_NUMBER)"
        db.execSQL(CREATE_WEIGHT_TABLE)
    }


    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Drop older table if existed
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CALL_LIST")
        onCreate(db)
    }

    /**
     *
     * CRUD 함수
     */

    fun getConfigurations(): List<CallListConfigurationVo> {
        val contactList = ArrayList<CallListConfigurationVo>()

        val selectQuery = "SELECT  * FROM $TABLE_CALL_LIST"

        val db = this.writableDatabase

        @SuppressLint("Recycle")
        val cursor = db!!.rawQuery(selectQuery, null)

        if (cursor.moveToFirst()) {
            do {
                val contact = CallListConfigurationVo()
                contact.seq = Integer.parseInt(cursor.getString(0))
                contact.number = cursor.getString(1)
                contact.name = cursor.getString(1)

                contactList.add(contact)
            } while (cursor.moveToNext())
        }
        db.close()
        return contactList
    }


    // 새로운 Contact 함수 추가
    fun addConfiguration(CallListConfigurationVo: CallListConfigurationVo) {
        val db = this.readableDatabase
        addConfiguration(db, CallListConfigurationVo)
        db.close() // Closing database connection
    }

    // 새로운 Contact 함수 추가
    fun addConfiguration(db: SQLiteDatabase, callListConfigurationVo: CallListConfigurationVo) {
        val values = ContentValues()

        values.put(KEY_NUMBER, callListConfigurationVo.number)
        values.put(KEY_NAME, callListConfigurationVo.name)

        db.insert(TABLE_CALL_LIST, null, values)
    }

    fun addConfiguration(CallListConfigurationVo: CallListConfigurationVo, db: SQLiteDatabase) {
        addConfiguration(db, CallListConfigurationVo)
    }


    @SuppressLint("Recycle")
    fun getConfiguration(seq: Int): CallListConfigurationVo? {
        val db = this.readableDatabase

        val cursor = db!!.query(
            TABLE_CALL_LIST,
            arrayOf(
                KEY_SEQ,
                KEY_NUMBER,
                KEY_NAME
            ),
            "$KEY_NUMBER=?",
            arrayOf(seq.toString()),
            null,
            null,
            null,
            null
        )
        var callListConfigurationVo: CallListConfigurationVo? = null

        try {
            cursor?.moveToFirst()
            callListConfigurationVo = CallListConfigurationVo(
                Integer.parseInt(cursor!!.getString(0)),
                cursor.getString(1),
                cursor.getString(2)
            )
        } catch (e: Exception) {
            // TODO: handle exception
            e.printStackTrace()
        } finally {
            cursor!!.close()
            db.close()
        }
        // return contact
        return callListConfigurationVo
    }

    @SuppressLint("Recycle")
    fun getConfiguration(number: String): CallListConfigurationVo? {
        val db = this.readableDatabase

        val cursor = db!!.query(
            TABLE_CALL_LIST,
            arrayOf(
                KEY_SEQ,
                KEY_NUMBER,
                KEY_NAME
            ),
            "$KEY_NUMBER=?",
            arrayOf(number),
            null,
            null,
            null,
            null
        )
        var callListConfigurationVo: CallListConfigurationVo? = null

        try {
            cursor?.moveToFirst()
            callListConfigurationVo = CallListConfigurationVo(
                Integer.parseInt(cursor!!.getString(0)),
                cursor.getString(1),
                cursor.getString(2)
            )
        } catch (e: Exception) {
            // TODO: handle exception
            e.printStackTrace()
        } finally {
            cursor!!.close()
            db.close()
        }
        // return contact
        return callListConfigurationVo
    }


    //Contact 정보 업데이트
    fun updateConfiguration(callListConfigurationVo: CallListConfigurationVo): Int {
        val db = this.writableDatabase
        var update = 1
        val values = ContentValues()

        values.put(KEY_NUMBER, callListConfigurationVo.number)
        values.put(KEY_NAME, callListConfigurationVo.name)

        try {
            update = db.update(
                TABLE_CALL_LIST, values, "$KEY_SEQ = ?",
                arrayOf(callListConfigurationVo.seq.toString())
            )

        } catch (e: Exception) {
        } finally {
            db.close()
        }

        // updating row

        // updating row
        return update
    }




    //Contact 정보 업데이트
    fun deleteConfiguration(seq: Int): Int {
        val db = this.writableDatabase
        var update = 1

        try {
            update = db.delete(
                TABLE_CALL_LIST, "$KEY_SEQ = ?",
                arrayOf(seq.toString())
            )

        } catch (e: Exception) {
        } finally {
            db.close()
        }

        // updating row

        // updating row
        return update
    }

    companion object {

        // All Static variables
        // Database Version
        private val DATABASE_VERSION = 11

        // Database Name
        private val DATABASE_NAME = "call"

        // Contacts table name
        private val TABLE_CALL_LIST = "call_list"

        // Contacts Table Columns Today names
        private val KEY_SEQ = "seq"
        private val KEY_NUMBER = "phone_number"
        private val KEY_NAME = "phone_name"
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.version = oldVersion
    }
}