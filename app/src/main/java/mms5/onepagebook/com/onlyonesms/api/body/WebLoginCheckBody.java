package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class WebLoginCheckBody extends HashMap<String, String> {
    public WebLoginCheckBody(String phoneNumber, String token, String memID, String telecom, String model, String ver) {
        put("num", phoneNumber);
        put("mem_token", token);
        put("id", memID);
        put("telecom", telecom);
        put("model", model);
        put("ver", ver);
    }
}
