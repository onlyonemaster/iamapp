package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CallTypeSetBody extends HashMap<String, String> {

    public CallTypeSetBody(String userid,
                           String method,
                           String type) {

        put("userid", userid);
        put("method", method);
        put("type", type);
    }
}

