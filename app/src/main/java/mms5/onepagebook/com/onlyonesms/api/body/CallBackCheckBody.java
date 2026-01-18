package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CallBackCheckBody extends HashMap<String, String> {
    public CallBackCheckBody(String userid, String select_check_box , String check_box_type , String check_box_val , String token , String phone_num) {
        put("userid", userid);
        put("select_check_box", select_check_box);
        put("check_box_type", check_box_type);
        put("check_box_val", check_box_val);
        put("mem_token", token);
        put("phone_num", phone_num);

    }
}