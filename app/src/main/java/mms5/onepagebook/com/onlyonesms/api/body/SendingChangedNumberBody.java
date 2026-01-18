package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class SendingChangedNumberBody extends HashMap<String, String> {

  public SendingChangedNumberBody(String id, String userNumber, String receiverNumber, String smsBody , String token, String phone_num) {
    put("id", id);
    put("send_num", userNumber);
    put("num", receiverNumber);
    put("sms", smsBody);
    put("mem_token", token);
    put("phone_num", phone_num);
  }
}