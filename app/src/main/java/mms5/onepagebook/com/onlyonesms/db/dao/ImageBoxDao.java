package mms5.onepagebook.com.onlyonesms.db.dao;


import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import mms5.onepagebook.com.onlyonesms.db.entity.ImageBox;

@Dao
public interface ImageBoxDao {
    @Query("SELECT * FROM imagebox")
    List<ImageBox> getAll();

    @Insert
    void insert(ImageBox iBox);

    @Update
    void update(ImageBox iBox);

    @Delete
    void delete(ImageBox iBox);
}
