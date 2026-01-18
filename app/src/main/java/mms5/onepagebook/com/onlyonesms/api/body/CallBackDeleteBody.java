package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CallBackDeleteBody extends HashMap<String, String> {
    public CallBackDeleteBody(String delete_msg, String userid , String callback_idx , String token , String phone_num) {
        put("delete_msg", delete_msg);
        put("userid", userid);
        put("callback_idx", callback_idx);
        put("mem_token", token);
        put("phone_num", phone_num);
    }
}