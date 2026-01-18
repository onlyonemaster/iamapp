package mms5.onepagebook.com.onlyonesms.db;

import java.io.Serializable;

public class CallConfigurationVo implements Serializable {
    /**
     *
     */
    private static final long serialVersionUID = 1L;

    private int seq;
    private long date;
    private String number;
    private int status;
    private String send_type;


    public CallConfigurationVo() {

    }

    public CallConfigurationVo(long date, String number , int status , String send_type) {
        this.date = date;
        this.number = number;
        this.status = status;
        this.send_type = send_type;
    }

    public static long getSerialVersionUID() {
        return serialVersionUID;
    }

    public int getSeq() {
        return seq;
    }

    public void setSeq(int seq) {
        this.seq = seq;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getSend_type() {
        return send_type;
    }

    public void setSend_type(String send_type) {
        this.send_type = send_type;
    }
}