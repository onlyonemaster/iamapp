package mms5.onepagebook.com.onlyonesms.api.response;

import java.util.List;

public class LoginResult {
    public static final String LOGIN = "0";
    public static final String NOT_LOGIN = "1";
    public static final String EMPTY_USER = "2";

    public String status;
    public String mem_id;
    public String mem_pass;
    public String mem_phone;
    public String mem_token;
    public String mem_code;
    public String site;
    public String site_iam;
    public String card_link;
    public String topic;
    public List<String> topics;
}
