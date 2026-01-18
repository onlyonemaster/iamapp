package mms5.onepagebook.com.onlyonesms.api.body;

import android.text.TextUtils;

import java.util.HashMap;

public class GettingTaskBody extends HashMap<String, String> {

  public GettingTaskBody(String tel, String idxFromFcm, String userId , String token ,  String user_id , String user_password , String phone_num) {
    put("id", tel);
    put("mem_id", userId);
    if (!TextUtils.isEmpty(idxFromFcm) && TextUtils.isDigitsOnly(idxFromFcm)) {
      put("idx", idxFromFcm);
    }
    put("mem_token", token);
    put("user_id", user_id);
    put("user_password", user_password);
    put("phone_num", phone_num);
  }
}