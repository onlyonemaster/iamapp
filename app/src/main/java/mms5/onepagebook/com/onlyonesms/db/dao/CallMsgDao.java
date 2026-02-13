package mms5.onepagebook.com.onlyonesms.db.dao;


import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import mms5.onepagebook.com.onlyonesms.db.entity.CallMsg;

/**
 * Created by jeonghopark on 2019-07-11.
 */
@Dao
public interface CallMsgDao {
    @Query("SELECT * FROM callmsg where category not like '%샘플%' order by regdate desc")
    List<CallMsg> getAll();

    @Query("SELECT * FROM callmsg where category like '%샘플%' order by category")
    List<CallMsg> getSamples();

    @Query("SELECT * FROM callmsg WHERE regdate = :reg_date")
    CallMsg getRow(long reg_date);

    @Insert
    void insert(CallMsg callMsg);

    @Update
    void update(CallMsg callMsg);

    @Delete
    void delete(CallMsg callMsg);

    @Query("DELETE FROM callmsg WHERE updateDate = :updateDate")
    void deleteCall(String updateDate);

    @Query("DELETE FROM callmsg ")
    void deleteAll();

    @Query("UPDATE callmsg SET imgpath = :imgpath WHERE seq = :seq")
    void updateImgPath(long seq, String imgpath);
}
