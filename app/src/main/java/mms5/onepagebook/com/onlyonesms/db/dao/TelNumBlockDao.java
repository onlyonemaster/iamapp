package mms5.onepagebook.com.onlyonesms.db.dao;


import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import mms5.onepagebook.com.onlyonesms.db.entity.TelNumBlock;

@Dao
public interface TelNumBlockDao {
    @Query("SELECT * FROM telnumblock")
    List<TelNumBlock> getAll();

    @Insert
    void insert(TelNumBlock telNumBlock);

    @Update
    void update(TelNumBlock telNumBlock);

    @Delete
    void delete(TelNumBlock telNumBlock);
}
