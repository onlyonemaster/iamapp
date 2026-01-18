package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class SyncContactBody extends HashMap<String, String> {

  public SyncContactBody(String phoneNumber, String contacts, String memid, String token , String phone_num) {
    put("mem_id", memid);
    put("id", phoneNumber);
    put("address", contacts);
    put("mem_token", token);
    put("phone_num", phone_num);
  }
}