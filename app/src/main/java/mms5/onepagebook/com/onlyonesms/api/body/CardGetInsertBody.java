package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CardGetInsertBody extends HashMap<String, String> {
    public CardGetInsertBody(String memID, String useType , String idx) {
        put("id", memID);
        put("useType", useType);
        put("idx", idx);
    }
}