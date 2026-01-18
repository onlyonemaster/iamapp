package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CallTypeGetBody extends HashMap<String, String> {

    public CallTypeGetBody(String userid,
                            String method) {

        put("userid", userid);
        put("method", method);
    }
}
