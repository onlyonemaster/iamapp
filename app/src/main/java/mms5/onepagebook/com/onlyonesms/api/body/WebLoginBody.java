package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class WebLoginBody extends HashMap<String, String> {

    public WebLoginBody(String id, String mem_code, String url) {
        put("id", id);
        put("mem_code", mem_code);
        put("url", url);
    }
}