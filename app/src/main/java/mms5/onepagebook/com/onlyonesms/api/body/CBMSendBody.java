package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class CBMSendBody extends HashMap<String, String> {
    public CBMSendBody(String memID, String sendNum, String recvNum, String title, String content, String status , String token , String phone_num) {
        put("mem_id", memID);
        put("send_num", sendNum);
        put("recv_num", recvNum);
        put("title", title);
        put("content", content);
        put("status", status);
        put("mem_token", token);
        put("phone_num", phone_num);
    }
}
