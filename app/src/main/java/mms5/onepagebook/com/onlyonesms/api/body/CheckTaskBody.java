package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CheckTaskBody extends HashMap<String, String> {

  public CheckTaskBody(String phoneNumber, String smsCount, String userId , String mem_token , String user_id , String user_password , String phone_num) {
    put("id", phoneNumber);
    put("num_mms", smsCount);
    put("mem_id", userId);
    put("mem_token", mem_token);
    put("user_id", user_id);
    put("user_password", user_password);
    put("phone_num", phone_num);
  }
}