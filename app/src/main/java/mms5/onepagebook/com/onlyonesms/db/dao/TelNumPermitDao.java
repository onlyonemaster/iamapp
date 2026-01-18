package mms5.onepagebook.com.onlyonesms.db.dao;


import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import mms5.onepagebook.com.onlyonesms.db.entity.TelNumPermit;

@Dao
public interface TelNumPermitDao {
    @Query("SELECT * FROM telnumpermit")
    List<TelNumPermit> getAll();

    @Insert
    void insert(TelNumPermit telNumPermit);

    @Update
    void update(TelNumPermit telNumPermit);

    @Delete
    void delete(TelNumPermit telNumPermit);
}
