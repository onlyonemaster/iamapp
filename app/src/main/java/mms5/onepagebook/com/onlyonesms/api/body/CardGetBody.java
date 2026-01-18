package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CardGetBody extends HashMap<String, String> {
    public CardGetBody(String memID, String useType) {
        put("id", memID);
        put("useType", useType);
    }
}