package mms5.onepagebook.com.onlyonesms.db.entity;


import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "imagebox")
public class ImageBox {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "iid")
    public long iid;

    @ColumnInfo(name = "imgpath")
    public String imgPath; //이미지 경로
}
