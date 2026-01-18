package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class ServiceListBody extends HashMap<String, String> {
    public ServiceListBody(String token ,  String user_id , String user_password , String phone_num) {
        put("key", "7dff7d66f0ca175b15a23fb4d7e09429");
        put("mem_token", token);
        put("user_id", user_id);
        put("user_password", user_password);
        put("phone_num", phone_num);
    }
}
