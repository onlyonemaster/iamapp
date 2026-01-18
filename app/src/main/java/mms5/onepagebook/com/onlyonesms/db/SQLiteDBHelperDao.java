package mms5.onepagebook.com.onlyonesms.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;


public class SQLiteDBHelperDao extends SQLiteOpenHelper {

	// All Static variables
	// Database Version
	private static final int DATABASE_VERSION = 4;
	// Database Name
	private static final String DATABASE_NAME = "call_count";
	// Contacts table name
	private static final String TABLE_MEMBER_DATA = "dic_data";
	// Contacts Table Columns names
	private static final String KEY_SEQ = "seq";
	private static final String KEY_DATE = "date";
	private static final String KEY_NUMBER = "number";
	private static final String KEY_STATUS = "status";
	private static final String KEY_SEND_TYPE = "send_type";

	public SQLiteDBHelperDao(Context context) {
		super(context, DATABASE_NAME, null, DATABASE_VERSION);
	}


	// Creating Tables
	@Override
	public void onCreate(SQLiteDatabase db) {
		String CREATE_MEMBER_SETTING_INFO_TABLE = "CREATE TABLE " + TABLE_MEMBER_DATA + "(" + KEY_SEQ + " INTEGER PRIMARY KEY AUTOINCREMENT, " + KEY_DATE + " INTEGER, "+ KEY_NUMBER + " VARCHAR, "+ KEY_STATUS + " INTEGER, "+ KEY_SEND_TYPE + " VARCHAR)";
		db.execSQL(CREATE_MEMBER_SETTING_INFO_TABLE);
	}

	@Override
	public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
		// Drop older table if existed
		db.execSQL("DROP TABLE IF EXISTS " + TABLE_MEMBER_DATA);
		onCreate(db);
	}

	/**
	 * CRUD 함수
	 */



	// 모든 Contact 정보 가져오기
	public List<CallConfigurationVo> getAllConfigurationVo(long date ) {
		List<CallConfigurationVo> contactList = new ArrayList<CallConfigurationVo>();
		// Select All Query - Phase 1: SQL Injection 방어 (Parameterized Query)
		String selectQuery = "SELECT  * FROM " + TABLE_MEMBER_DATA + " WHERE "+KEY_DATE +">=?";
		int callPageNum = 1000;

		SQLiteDatabase db = this.getWritableDatabase();
		String[] selectionArgs = new String[]{String.valueOf(date)};
		Cursor cursor = db.rawQuery(selectQuery, selectionArgs);

		// looping through all rows and adding to list
		if (cursor.moveToFirst()) {
			do {
				CallConfigurationVo contact = new CallConfigurationVo();
				contact.setSeq(Integer.parseInt(cursor.getString(0)));
				contact.setDate(Long.parseLong(cursor.getString(1)));
				contact.setNumber(cursor.getString(2));
				contact.setStatus(Integer.parseInt(cursor.getString(3)));
				contact.setSend_type(cursor.getString(4));

				contactList.add(contact);
			} while (cursor.moveToNext());
		}
		if (db != null) {
			db.close();
		}
		// return contact list
		return contactList;
	}

	public boolean getConfigurationVo(long date , String number , int type , String sendType) {
		List<CallConfigurationVo> contactList = new ArrayList<CallConfigurationVo>();
		// Select All Query - Phase 1: SQL Injection 방어 (Parameterized Query)
		String selectQuery = null;
		String[] selectionArgs = null;

		if(type == 1) {
			selectQuery = "SELECT  * FROM " + TABLE_MEMBER_DATA + " WHERE "+KEY_NUMBER +"=? AND " + KEY_STATUS + "=? AND " + KEY_SEND_TYPE + "=?";
			selectionArgs = new String[]{number, "0", sendType};
		} else {
			selectQuery = "SELECT  * FROM " + TABLE_MEMBER_DATA + " WHERE "+KEY_DATE +">=? AND " + KEY_NUMBER + "=? AND " + KEY_STATUS + "=? AND " + KEY_SEND_TYPE + "=?";
			selectionArgs = new String[]{String.valueOf(date), number, "0", sendType};
		}

		SQLiteDatabase db = this.getWritableDatabase();
		Cursor cursor = db.rawQuery(selectQuery, selectionArgs);

		boolean resultRow = false;
		if (cursor.moveToFirst()) {
			do {
				resultRow = false;//test
				//resultRow = true;
			} while (cursor.moveToNext()) ;
		}
		if (db != null) {
			db.close();
		}
		// return contact list
		return resultRow;
	}

	public int updateConfiguration() {
		SQLiteDatabase db = this.getWritableDatabase();

		int update = 1;

		ContentValues values = new ContentValues();
		values.put(KEY_STATUS, 1);

		try {
			update = db.update(TABLE_MEMBER_DATA , values , KEY_STATUS +"= ?", new String[]{"0"});
		}catch (Exception e) {
		}finally {
			if(db != null)
				db.close();
		}
		return update;
	}



	// 새로운 Contact 함수 추가
	public void addConfigurationVo(CallConfigurationVo callConfigurationVo) {
		SQLiteDatabase db = this.getReadableDatabase();
		addConfigurationVo(db, callConfigurationVo);
		db.close(); // Closing database connection
	}

	// 새로운 Contact 함수 추가
	public void addConfigurationVo(SQLiteDatabase db, CallConfigurationVo dictionaryCallConfigurationVo) {
		ContentValues values = new ContentValues();
		values.put(KEY_DATE, dictionaryCallConfigurationVo.getDate());
		values.put(KEY_NUMBER, dictionaryCallConfigurationVo.getNumber());
		values.put(KEY_STATUS, dictionaryCallConfigurationVo.getStatus());
		values.put(KEY_SEND_TYPE, dictionaryCallConfigurationVo.getSend_type());

		db.insert(TABLE_MEMBER_DATA, null, values);
	}


}