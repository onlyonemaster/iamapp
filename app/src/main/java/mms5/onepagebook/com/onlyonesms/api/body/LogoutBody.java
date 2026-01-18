package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class LogoutBody extends HashMap<String, String> {
    public LogoutBody(String id , String token) {
        put("id", id);
        put("mem_token", token);
    }
}
