package mms5.onepagebook.com.onlyonesms.db.dao;


import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import mms5.onepagebook.com.onlyonesms.db.entity.Msg;

@Dao
public interface MsgDao {
    @Query("SELECT * FROM msg ORDER BY lastupdate desc")
    List<Msg> getAll();

    @Query("SELECT * FROM msg WHERE mtype = :mt AND useyn = 'Y'")
    Msg findByTypeOnUse(String mt);

    @Query("SELECT * FROM msg WHERE mtype = :mt")
    List<Msg> findByType(String mt);

    @Insert
    void insert(Msg msg);

    @Update
    void update(Msg msg);

    @Delete
    void delete(Msg msg);

    @Query("UPDATE msg SET useyn = 'N' WHERE mtype = :mt AND useyn = 'Y'")
    int updateUseYnYtoN(String mt);

    @Query("UPDATE msg SET useyn = :uYn WHERE lastupdate = :updateTime")
    int updateUseYnByUpdateTime(long updateTime, String uYn);

    @Query("UPDATE msg SET imgpath = '' WHERE imgpath = :img")
    int updateImageEmpty(String img);
}
