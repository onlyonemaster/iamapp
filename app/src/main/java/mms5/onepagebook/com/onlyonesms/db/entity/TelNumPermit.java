package mms5.onepagebook.com.onlyonesms.db.entity;


import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "telnumpermit")
public class TelNumPermit {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "tid")
    public long tid;

    @ColumnInfo(name = "name")
    public String name; //이름

    @ColumnInfo(name = "num")
    public String num; //연락처
}
