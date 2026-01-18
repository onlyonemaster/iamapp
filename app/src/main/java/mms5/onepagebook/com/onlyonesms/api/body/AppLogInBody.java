package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class AppLogInBody extends HashMap<String, String> {

    public AppLogInBody(String id, String log, String phone) {
        put("userid", id);
        put("log", log);
        put("phone", phone);
    }
}