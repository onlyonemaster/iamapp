package mms5.onepagebook.com.onlyonesms.common;

public interface Constants {
    boolean LOG_VISIBLE = true;
    String EXTRA_RCV_TEL_NUM = "EXTRA_RCV_TEL_NUM";
    String EXTRA_CB_MSGTYPE = "onlyonesms.extra.cbwhen";
    String EXTRA_IMG_PATH = "onlyonesms.extra.imgpath";
    String EXTRA_FROM_DOOR = "onlyonesms.extra.from.door";
    String EXTRA_SND_NUM = "onlyonesms.extra.snd.num";
    String EXTRA_WHICH = "onlyonesms.extra.which";

    String PREF_BADGE_CNT = "onlyonesms.pref.bc";
    String PREF_CHECK1 = "onlyonesms.pref.chk1";
    String PREF_CHECK2 = "onlyonesms.pref.chk2";
    String PREF_CHECK3 = "onlyonesms.pref.chk3";
    String PREF_CHECK4 = "onlyonesms.pref.chk4";
    String PREF_CHECK5 = "onlyonesms.pref.chk5";

    String PREF_SMS_DELETE = "onlyonesms.pref.sms_delete";
    String PREF_SMS_SEND_TYPE = "onlyonesms.pref.send_type";

    String PREF_SPAM = "onlyonesms.pref.spam";


    String PREF_IDX = "onlyonesms.pref.idx";
    String PREF_PN = "onlyonesms.pref.pn";
    String PREF_SN = "onlyonesms.pref.sn";
    String PREF_ET = "onlyonesms.pref.et";
    String PREF_SENT = "onlyonesms.pref.sent";
    String PREF_AUTOLOGIN = "onlyonesms.pref.autologin";
    String PREF_CB_NEW_AUTO_MSG = "onlyonesms.pref.cbnewautomsg";
    String PREF_CB_AUTO_MSG = "onlyonesms.pref.cbautomsg";
    String PREF_CB_AUTO_MSG2 = "onlyonesms.pref.cbautomsg2";
    String PREF_CB_AUTO_MSG3 = "onlyonesms.pref.cbautomsg3";
    String PREF_CB_MSG_DEFAULT = "onlyonesms.pref.cbmsgdefault";
    String PREF_CB_AUTO_MSG_CALL_OK = "onlyonesms.pref.cbautomsg.callOK";
    String PREF_CB_AUTO_MSG_MSG_OK = "onlyonesms.pref.cbautomsg.msgOK";
    String PREF_CB_MSG_SENT = "onlyonesms.pref.cbmsgsent";
    String PREF_CB_MSG_CREATE_DATE = "onlyonesms.pref.createdate";
    String PREF_TUTORIAL = "onlyonesms.pref.tutorial";
    String LAST_TEL = "onlyonesms.pref.last_tel";
    String LAST_TEL_INCOMING = "onlyonesms.pref.last_tel_incoming";

    // 2채널 전화수신 콜백: NotificationListener → ServiceReceiver 전달용
    String PREF_NOTIFICATION_INCOMING_NUMBER = "onlyonesms.pref.notification_incoming_number";
    String PREF_NOTIFICATION_INCOMING_TIME = "onlyonesms.pref.notification_incoming_time";

    String PREF_CB_SENT_NUM = "onlyonesms.pref.cbsentnum";
    String PREF_CB_SENT_TIME = "onlyonesms.pref.cbmsenttime";

    String PREF_SHORT_CARD_URL = "onlyonesms.pref.short_card.url";

    String FRAG_01 = "01";
    String FRAG_S1 = "번으로 변경";
    String FRAG_S2 = "유효하지 않은 번호";
    String FRAG_S3 = "번호는 등록되어 있지 않";
    String FRAG_S4 = "전송이 실패";
    String FRAG_S5 = "없는 가입자";
    String FRAG_S6 = "MMS 지원하지 않";
    String FRAG_S7 = "MMS를 수신할 수 없";
    String FRAG_S8 = "다시 시도해";

    int NOTHING = -108;
    int REQUEST_CODE_MSGBOX = 505;
    int REQUEST_CODE_IMGBOX = 506;

    int NOTIFICATION_ID = 325;

    String DOWNLOAD_DIR = "only_one";
}
