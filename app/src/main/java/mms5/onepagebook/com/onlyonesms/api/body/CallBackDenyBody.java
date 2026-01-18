package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CallBackDenyBody extends HashMap<String, String> {

    public CallBackDenyBody(String mem_id,
                                String send_num,
                                String recv_num,
                                String token,
                                String phone_num) {

        put("mem_id", mem_id);
        put("send_num", send_num);
        put("recv_num", recv_num);
        put("mem_token", token);
        put("phone_num", phone_num);
    }
}
