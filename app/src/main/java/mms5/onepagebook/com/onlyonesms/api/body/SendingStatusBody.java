package mms5.onepagebook.com.onlyonesms.api.body;

import android.content.Context;
import android.os.Build;
import android.provider.Telephony;

import java.util.HashMap;

import mms5.onepagebook.com.onlyonesms.util.Utils;

public class SendingStatusBody extends HashMap<String, String> {

  public SendingStatusBody(Context context, String idx, String phoneNumber, boolean isSent , String token ,  String user_id , String user_password , String phone_num) {
    put("idx", idx);
    put("send_num", Utils.getPhoneNumber(context));
    put("recv_num", phoneNumber);
    if (isSent) {
      put("status", "0");
    }
    else {
      // 2020-09-28 기정앱설정 없애기 by pck
      /* put("status", Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT &&
        !Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName()) ? "-1" : "1"); */
      put("status", Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT &&
              !Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName()) ? "1" : "1");

      put("mem_token", token);
      put("user_id", user_id);
      put("user_password", user_password);
      put("phone_num", phone_num);
    }
  }
}