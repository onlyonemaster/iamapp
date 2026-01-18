package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

/**
 * Created by jeonghopark on 2019-11-11.
 */
public class SendingStatusBodyEnd extends HashMap<String, String> {

    public SendingStatusBodyEnd(String idx,
                                String sendNumber,
                                String phoneNumber,
                                String isSent,
                                String endTime,
                                String token,
                                String user_id,
                                String user_password,
                                String phone_num) {
        put("idx", idx);
        put("send_num", sendNumber);
        put("recv_num", phoneNumber);
        put("status", isSent);
        put("end_time", endTime);
        put("mem_token", token);
        put("user_id", user_id);
        put("user_password", user_password);
        put("phone_num", phone_num);
    }
}
