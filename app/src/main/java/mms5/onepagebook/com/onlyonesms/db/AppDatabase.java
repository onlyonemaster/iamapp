package mms5.onepagebook.com.onlyonesms.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import mms5.onepagebook.com.onlyonesms.db.dao.CallMsgDao;
import mms5.onepagebook.com.onlyonesms.db.dao.ImageBoxDao;
import mms5.onepagebook.com.onlyonesms.db.dao.MsgDao;
import mms5.onepagebook.com.onlyonesms.db.dao.TelNumBlockDao;
import mms5.onepagebook.com.onlyonesms.db.dao.TelNumPermitDao;
import mms5.onepagebook.com.onlyonesms.db.entity.CallMsg;
import mms5.onepagebook.com.onlyonesms.db.entity.ImageBox;
import mms5.onepagebook.com.onlyonesms.db.entity.Msg;
import mms5.onepagebook.com.onlyonesms.db.entity.TelNumBlock;
import mms5.onepagebook.com.onlyonesms.db.entity.TelNumPermit;

@Database(version = 2, entities = {Msg.class, ImageBox.class, TelNumBlock.class, TelNumPermit.class, CallMsg.class}, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    // 데이터베이스 이름 (기존 olnyonessm.db 유지 - 호환성 위해 변경하지 않음)
    // 변경 시 기존 사용자 데이터 마이그레이션 필요
    private static final String DB_NAME = "olnyonessm.db";
    private static volatile AppDatabase instance;

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = create(context);
        }
        return instance;
    }

    private static AppDatabase create(final Context context) {
        // fallbackToDestructiveMigration()은 데이터 손실 위험이 있으므로
        // 향후 스키마 변경 시 Migration 추가 권장
        // 현재는 기존 동작 유지 (version = 2)
        return Room.databaseBuilder(
                context,
                AppDatabase.class,
                DB_NAME).fallbackToDestructiveMigration().build();
    }

    abstract public MsgDao getMsgDao();
    abstract public ImageBoxDao getImageBoxDao();
    abstract public TelNumPermitDao getTelNumPermitDao();
    abstract public TelNumBlockDao getTelNumBlockDao();
    abstract public CallMsgDao getCallMsgDao();
}
