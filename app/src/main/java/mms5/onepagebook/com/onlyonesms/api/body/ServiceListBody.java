package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

import mms5.onepagebook.com.onlyonesms.BuildConfig;

public class ServiceListBody extends HashMap<String, String> {
    public ServiceListBody(String token ,  String user_id , String user_password , String phone_num) {
        // Phase 1: API 키 하드코드 제거 - BuildConfig로 이동
        put("key", BuildConfig.API_KEY);
        put("mem_token", token);
        put("user_id", user_id);
        put("user_password", user_password);
        put("phone_num", phone_num);
    }
}
