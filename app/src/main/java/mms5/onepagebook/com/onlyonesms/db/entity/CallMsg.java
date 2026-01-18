package mms5.onepagebook.com.onlyonesms.db.entity;


import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.io.Serializable;

/**
 * Created by jeonghopark on 2019-07-11.
 */
@Entity(tableName = "callmsg")
public class CallMsg implements Serializable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "seq")
    public long seq;

    @ColumnInfo(name = "regdate")
    public long regdate; //입력 시각 (밀리세컨드)

    @ColumnInfo(name = "category")
    public String category;

    @ColumnInfo(name = "title")
    public String title;

    @ColumnInfo(name = "imgpath")
    public String imgpath;

    @ColumnInfo(name = "contents")
    public String contents;

    @ColumnInfo(name = "updateDate")
    public String updateDate;

    @ColumnInfo(name = "service_state")
    public String service_state;

    @ColumnInfo(name = "type")
    public String type;

    @ColumnInfo(name = "idx")
    public String idx;
}
