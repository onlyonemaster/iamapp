package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CallSaveBody extends HashMap<String, String> {
    public CallSaveBody(String userid, String service_callback , String select_service , String callback_idx, String callback_type , String token , String phone_num) {
        put("userid", userid);
        put("service_callback", service_callback);
        put("select_service", select_service);
        put("callback_idx", callback_idx);
        put("callback_type", callback_type);
        put("mem_token", token);
        put("phone_num", phone_num);

    }
}