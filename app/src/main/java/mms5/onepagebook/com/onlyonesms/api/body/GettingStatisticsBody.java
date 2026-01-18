package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class GettingStatisticsBody extends HashMap<String, String> {

  public GettingStatisticsBody(String phoneNumber , String mem_token , String user_id , String user_password , String phone_num  ) {
    put("id", phoneNumber);
    put("mem_token", mem_token);
    put("user_id", user_id);
    put("user_password", user_password);
    put("phone_num", phone_num);
  }
}