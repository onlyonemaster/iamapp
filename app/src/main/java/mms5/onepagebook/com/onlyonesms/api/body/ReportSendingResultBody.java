package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class ReportSendingResultBody extends HashMap<String, String> {

  public ReportSendingResultBody(String reqId, String failedPhoneNumbers, String token , String user_id , String user_password , String phone_num) {
    put("reqid", reqId);
    put("error", failedPhoneNumbers);
    put("mem_token", token);
    put("user_id", user_id);
    put("user_password", user_password);
    put("phone_num", phone_num);}
}