package mms5.onepagebook.com.onlyonesms.service;

import android.app.Notification;
import android.app.Person;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.Log;

import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackDenyBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.db.CallConfigurationVo;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBHelperDao;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.util.Utils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Android 16+ 대응: 기본 SMS 앱이 아니어도 문자 수신 감지
 * NotificationListenerService를 사용하여 문자 알림 감지
 *
 * 생성일: 2026-02-12
 * 작성자: 아리 (Claude AI)
 */
public class SmsNotificationListener extends NotificationListenerService implements Constants {
    private static final String TAG = "SmsNotificationListener";

    // 삼성 메시지 앱 패키지명
    private static final String SAMSUNG_MESSAGE_PACKAGE = "com.samsung.android.messaging";
    // 구글 메시지 앱 패키지명
    private static final String GOOGLE_MESSAGE_PACKAGE = "com.google.android.apps.messaging";
    // 기본 메시지 앱 패키지명
    private static final String DEFAULT_MESSAGE_PACKAGE = "com.android.mms";

    // 전화 앱 패키지명 (2채널 전화수신 콜백용)
    private static final String SAMSUNG_INCALLUI_PACKAGE = "com.samsung.android.incallui";
    private static final String SAMSUNG_DIALER_PACKAGE = "com.samsung.android.dialer";
    private static final String GOOGLE_DIALER_PACKAGE = "com.google.android.dialer";
    private static final String DEFAULT_DIALER_PACKAGE = "com.android.phone";

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        super.onNotificationPosted(sbn);

        String packageName = sbn.getPackageName();

        // 전화 앱 알림 → 발신번호 저장 (ServiceReceiver용 2채널)
        if (isPhoneApp(packageName)) {
            handlePhoneNotification(sbn);
            return;
        }

        // 문자 메시지 앱의 알림인지 확인
        if (!isSmsApp(packageName)) {
            return;
        }

        Utils.Log(TAG + " onNotificationPosted: SMS notification detected from " + packageName);
        RealmManager.writeLog(TAG + " onNotificationPosted: SMS notification detected");

        // 알림에서 발신 번호 추출
        String phoneNumber = extractPhoneNumber(sbn);
        String messageText = extractMessageText(sbn);

        if (TextUtils.isEmpty(phoneNumber)) {
            Utils.Log(TAG + " Failed to extract phone number from notification");
            return;
        }

        Utils.Log(TAG + " Extracted phone number: " + phoneNumber);
        Utils.Log(TAG + " Message text: " + (messageText != null ? messageText : "null"));

        // 문자수신자동콜백 설정 확인
        boolean check5 = Utils.GetBooleanSharedNewPreference(this, PREF_CHECK5);

        Utils.Log(TAG + " check5 (문자수신자동콜백): " + check5);
        RealmManager.writeLog(TAG + " check5: " + check5);

        if (!check5) {
            Utils.Log(TAG + " 문자수신자동콜백이 비활성화되어 있음");
            return;
        }

        if (TextUtils.isEmpty(PreferenceManager.getInstance(this).getUseJson())) {
            Utils.Log(TAG + " User not logged in");
            return;
        }

        // 010 형식 번호이고, [콜백] 문자가 아닌 경우에만 처리
        if (Utils.Is010PhoneNumber(phoneNumber)) {
            if (messageText != null && messageText.contains("[콜백]")) {
                Utils.Log(TAG + " 콜백 메시지이므로 무시");
                return;
            }

            String userJson = PreferenceManager.getInstance(this).getUseJson();
            UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
            String myNumber = Utils.getPhoneNumber(this);

            Utils.Log(TAG + " Starting callback process for " + phoneNumber);
            RealmManager.writeLog(TAG + " Starting callback process");

            // OnePageSmsReceiver의 denyResult 로직과 동일하게 처리
            denyResult(this, userInfo.id, myNumber, phoneNumber);
        } else {
            Utils.Log(TAG + " Not a valid 010 phone number: " + phoneNumber);
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        super.onNotificationRemoved(sbn);
    }

    /**
     * SMS 앱인지 확인
     */
    /**
     * MessagingStyle 알림에서 발신자 전화번호 추출
     * Samsung Messages는 EXTRA_MESSAGES에 sender_person(Person 객체, tel: URI 포함)을 담아 전달
     */
    private String extractFromMessagingStyle(Notification notification) {
        try {
            Bundle extras = notification.extras;
            if (extras == null) return null;

            Parcelable[] messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES);
            if (messages == null || messages.length == 0) {
                Utils.Log(TAG + " MessagingStyle: EXTRA_MESSAGES is null or empty");
                return null;
            }

            // 가장 최근 메시지에서 발신자 정보 추출
            Bundle lastMsg = (Bundle) messages[messages.length - 1];

            // API 28+: sender_person (Person 객체)에서 URI 추출
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Person senderPerson = lastMsg.getParcelable("sender_person");
                if (senderPerson != null) {
                    String uri = senderPerson.getUri();
                    String name = senderPerson.getName() != null ? senderPerson.getName().toString() : "";
                    Utils.Log(TAG + " MessagingStyle sender: " + name + ", URI: " + uri);

                    if (!TextUtils.isEmpty(uri)) {
                        String cleaned = uri.replaceAll("[^0-9]", "");
                        // +82 국제번호 형식 처리
                        if (cleaned.startsWith("82") && cleaned.length() > 10) {
                            cleaned = "0" + cleaned.substring(2);
                        }
                        if (cleaned.length() >= 10 && cleaned.startsWith("0")) {
                            Utils.Log(TAG + " Extracted from MessagingStyle: " + cleaned);
                            return cleaned;
                        }
                    }
                } else {
                    Utils.Log(TAG + " MessagingStyle: senderPerson is null");
                }
            }

            // API 24~27: sender 키에서 이름만 가능 (번호 추출 불가)
            String sender = lastMsg.getString("sender");
            if (!TextUtils.isEmpty(sender)) {
                Utils.Log(TAG + " MessagingStyle sender (legacy): " + sender);
                String cleaned = sender.replaceAll("[^0-9]", "");
                if (cleaned.length() >= 10 && cleaned.startsWith("0")) {
                    return cleaned;
                }
            }
        } catch (Exception e) {
            Utils.Log(TAG + " MessagingStyle extraction error: " + e.getMessage());
        }
        return null;
    }

    private boolean isSmsApp(String packageName) {
        return SAMSUNG_MESSAGE_PACKAGE.equals(packageName) ||
               GOOGLE_MESSAGE_PACKAGE.equals(packageName) ||
               DEFAULT_MESSAGE_PACKAGE.equals(packageName);
    }

    /**
     * 전화 앱인지 확인
     */
    private boolean isPhoneApp(String packageName) {
        return SAMSUNG_INCALLUI_PACKAGE.equals(packageName) ||
               SAMSUNG_DIALER_PACKAGE.equals(packageName) ||
               GOOGLE_DIALER_PACKAGE.equals(packageName) ||
               DEFAULT_DIALER_PACKAGE.equals(packageName);
    }

    /**
     * 전화 앱 알림에서 발신번호를 추출하여 SharedPreferences에 저장
     * ServiceReceiver가 IDLE 시점에 이 번호를 읽어서 콜백 발송
     */
    private void handlePhoneNotification(StatusBarNotification sbn) {
        // 전화수신 콜백 기능이 활성화되어 있는지 확인
        boolean check2 = Utils.GetBooleanSharedPreference(this, PREF_CHECK2);
        boolean check4 = Utils.GetBooleanSharedNewPreference(this, PREF_CHECK4);
        if (!check2 && !check4) return;

        // 디버그: 알림의 모든 필드 로깅
        Notification notification = sbn.getNotification();
        Bundle extras = notification.extras;
        String title = extras != null ? extras.getString(Notification.EXTRA_TITLE) : "";
        String text = extras != null ? extras.getString(Notification.EXTRA_TEXT) : "";
        String bigText = extras != null ? extras.getString(Notification.EXTRA_BIG_TEXT) : "";
        String subText = extras != null ? extras.getString(Notification.EXTRA_SUB_TEXT) : "";
        Utils.Log(TAG + " Phone notification: pkg=" + sbn.getPackageName() +
                  " title=[" + title + "] text=[" + text + "] bigText=[" + bigText +
                  "] subText=[" + subText + "]");

        // "부재중 전화" 알림 → 여러 번호 직접 콜백 처리
        if (!TextUtils.isEmpty(title) && title.contains("부재중")) {
            handleMissedCallNotification(sbn);
            return;
        }

        String phoneNumber = extractPhoneNumberFromCallNotification(sbn);
        if (TextUtils.isEmpty(phoneNumber)) return;
        if (!Utils.Is010PhoneNumber(phoneNumber)) return;

        // SharedPreferences에 저장 (ServiceReceiver가 IDLE 시점에 읽음)
        Utils.PutSharedPreference(this, PREF_NOTIFICATION_INCOMING_NUMBER, phoneNumber);
        Utils.PutSharedPreference(this, PREF_NOTIFICATION_INCOMING_TIME, System.currentTimeMillis());
        Utils.Log(TAG + " Stored incoming call number: " + phoneNumber);
        RealmManager.writeLog(TAG + " Stored incoming call number: " + phoneNumber);
    }

    /**
     * 전화 앱 알림에서 발신번호 추출 (3단계 시도)
     * 1단계: EXTRA_PEOPLE_LIST (API 28+) - Person 객체의 tel: URI
     * 2단계: EXTRA_PEOPLE (legacy) - tel: URI 문자열 배열
     * 3단계: EXTRA_TITLE에서 직접 번호 추출
     */
    private String extractPhoneNumberFromCallNotification(StatusBarNotification sbn) {
        Notification notification = sbn.getNotification();
        Bundle extras = notification.extras;
        if (extras == null) return null;

        // 1단계: EXTRA_PEOPLE_LIST (API 28+) - Person 객체의 tel: URI
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ArrayList<Person> people = extras.getParcelableArrayList(Notification.EXTRA_PEOPLE_LIST);
            if (people != null) {
                for (Person person : people) {
                    String uri = person.getUri();
                    if (!TextUtils.isEmpty(uri)) {
                        String cleaned = uri.replaceAll("[^0-9]", "");
                        if (cleaned.startsWith("82") && cleaned.length() > 10) {
                            cleaned = "0" + cleaned.substring(2);
                        }
                        if (cleaned.length() >= 10 && cleaned.startsWith("0")) {
                            Utils.Log(TAG + " Call number from PEOPLE_LIST: " + cleaned);
                            return cleaned;
                        }
                    }
                }
            }
        }

        // 2단계: EXTRA_PEOPLE (legacy) - tel: URI 문자열 배열
        String[] people = extras.getStringArray(Notification.EXTRA_PEOPLE);
        if (people != null) {
            for (String person : people) {
                if (person != null && person.startsWith("tel:")) {
                    String cleaned = person.replaceAll("[^0-9]", "");
                    if (cleaned.startsWith("82") && cleaned.length() > 10) {
                        cleaned = "0" + cleaned.substring(2);
                    }
                    if (cleaned.length() >= 10 && cleaned.startsWith("0")) {
                        Utils.Log(TAG + " Call number from PEOPLE: " + cleaned);
                        return cleaned;
                    }
                }
            }
        }

        // 3단계: EXTRA_TITLE에서 직접 번호 추출
        String title = extras.getString(Notification.EXTRA_TITLE);
        if (!TextUtils.isEmpty(title)) {
            String cleaned = title.replaceAll("[^0-9]", "");
            if (cleaned.length() >= 10 && cleaned.startsWith("0")) {
                Utils.Log(TAG + " Call number from TITLE: " + cleaned);
                return cleaned;
            }
            // 이름인 경우 → 연락처 검색
            String fromContact = lookupContactByName(title);
            if (fromContact != null) {
                Utils.Log(TAG + " Call number from contact lookup: " + fromContact);
                return fromContact;
            }
        }

        // 4단계: EXTRA_TEXT에서 번호 추출 (삼성 "통화" 알림 등)
        String text = extras.getString(Notification.EXTRA_TEXT);
        if (!TextUtils.isEmpty(text)) {
            String cleaned = text.replaceAll("[^0-9]", "");
            if (cleaned.length() >= 10 && cleaned.startsWith("0")) {
                Utils.Log(TAG + " Call number from TEXT: " + cleaned);
                return cleaned;
            }
            // 텍스트 내 전화번호 패턴 검색
            List<String> numbers = extractAllPhoneNumbers(text);
            if (!numbers.isEmpty()) {
                Utils.Log(TAG + " Call number from TEXT pattern: " + numbers.get(0));
                return numbers.get(0);
            }
        }

        // 5단계: EXTRA_BIG_TEXT에서 번호 추출
        String bigText = extras.getString(Notification.EXTRA_BIG_TEXT);
        if (!TextUtils.isEmpty(bigText)) {
            List<String> numbers = extractAllPhoneNumbers(bigText);
            if (!numbers.isEmpty()) {
                Utils.Log(TAG + " Call number from BIG_TEXT: " + numbers.get(0));
                return numbers.get(0);
            }
        }

        return null;
    }

    /**
     * "부재중 전화" 알림에서 여러 전화번호를 추출하여 직접 콜백 발송
     * ServiceReceiver의 IDLE 이후에 도착하므로 직접 처리 필요
     */
    private void handleMissedCallNotification(StatusBarNotification sbn) {
        Notification notification = sbn.getNotification();
        Bundle extras = notification.extras;
        if (extras == null) return;

        Utils.Log(TAG + " Processing missed call notification");

        List<String> phoneNumbers = new ArrayList<>();

        // 1. EXTRA_PEOPLE_LIST에서 추출 (API 28+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ArrayList<Person> people = extras.getParcelableArrayList(Notification.EXTRA_PEOPLE_LIST);
            if (people != null) {
                for (Person person : people) {
                    String uri = person.getUri();
                    String name = person.getName() != null ? person.getName().toString() : "";
                    Utils.Log(TAG + " Missed PEOPLE_LIST: name=[" + name + "] uri=[" + uri + "]");
                    if (!TextUtils.isEmpty(uri)) {
                        String cleaned = uri.replaceAll("[^0-9]", "");
                        if (cleaned.startsWith("82") && cleaned.length() > 10) {
                            cleaned = "0" + cleaned.substring(2);
                        }
                        if (cleaned.length() >= 10 && cleaned.startsWith("0") && !phoneNumbers.contains(cleaned)) {
                            phoneNumbers.add(cleaned);
                            Utils.Log(TAG + " Missed call number from PEOPLE_LIST: " + cleaned);
                        }
                    }
                    // URI가 없으면 스킵 (연락처 이름 검색은 다른 번호를 반환할 수 있음)
                    if (TextUtils.isEmpty(uri) && !TextUtils.isEmpty(name)) {
                        Utils.Log(TAG + " Missed call: skipping contact name lookup for [" + name + "]");
                    }
                }
            }
        }

        // 2. EXTRA_TEXT에서 여러 번호 추출
        String text = extras.getString(Notification.EXTRA_TEXT);
        Utils.Log(TAG + " Missed call EXTRA_TEXT: [" + text + "]");
        if (!TextUtils.isEmpty(text)) {
            List<String> textNumbers = extractAllPhoneNumbers(text);
            for (String num : textNumbers) {
                if (!phoneNumbers.contains(num)) {
                    phoneNumbers.add(num);
                    Utils.Log(TAG + " Missed call number from TEXT: " + num);
                }
            }
            // 텍스트에 번호가 없으면 스킵 (연락처 이름으로 검색하면 다른 번호를 반환할 수 있음)
            if (textNumbers.isEmpty()) {
                Utils.Log(TAG + " Missed call: no phone numbers in TEXT, skipping contact lookup");
            }
        }

        // 3. EXTRA_BIG_TEXT에서 여러 번호 추출
        String bigText = extras.getString(Notification.EXTRA_BIG_TEXT);
        if (!TextUtils.isEmpty(bigText)) {
            Utils.Log(TAG + " Missed call BIG_TEXT: [" + bigText + "]");
            List<String> bigTextNumbers = extractAllPhoneNumbers(bigText);
            for (String num : bigTextNumbers) {
                if (!phoneNumbers.contains(num)) {
                    phoneNumbers.add(num);
                    Utils.Log(TAG + " Missed call number from BIG_TEXT: " + num);
                }
            }
        }

        // 4. EXTRA_TITLE에서 번호 추출 (부재중 전화 1건일 때)
        String title = extras.getString(Notification.EXTRA_TITLE);
        if (!TextUtils.isEmpty(title)) {
            List<String> titleNumbers = extractAllPhoneNumbers(title);
            for (String num : titleNumbers) {
                if (!phoneNumbers.contains(num)) {
                    phoneNumbers.add(num);
                    Utils.Log(TAG + " Missed call number from TITLE: " + num);
                }
            }
        }

        Utils.Log(TAG + " Total missed call numbers found: " + phoneNumbers.size());

        if (phoneNumbers.isEmpty()) {
            Utils.Log(TAG + " No phone numbers found in missed call notification");
            return;
        }

        // 유저 정보 확인
        String userJson = PreferenceManager.getInstance(this).getUseJson();
        if (TextUtils.isEmpty(userJson)) return;

        UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
        String myNumber = Utils.getPhoneNumber(this);
        boolean check4 = Utils.GetBooleanSharedNewPreference(this, PREF_CHECK4);

        // 각 번호에 대해 콜백 발송 (check4: 전화수신자동콜백)
        for (String number : phoneNumbers) {
            if (!Utils.Is010PhoneNumber(number)) continue;

            if (check4) {
                Utils.Log(TAG + " Triggering auto callback for missed call: " + number);
                RealmManager.writeLog(TAG + " Missed call callback: " + number);
                denyResultForCall(this, userInfo.id, myNumber, number);
            }
        }
    }

    /**
     * 텍스트에서 모든 전화번호 패턴 추출 (01X-XXXX-XXXX)
     */
    private List<String> extractAllPhoneNumbers(String text) {
        List<String> numbers = new ArrayList<>();
        if (TextUtils.isEmpty(text)) return numbers;

        Pattern pattern = Pattern.compile("01[0-9][\\-\\s]?[0-9]{3,4}[\\-\\s]?[0-9]{4}");
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            String cleaned = matcher.group().replaceAll("[^0-9]", "");
            if (cleaned.length() >= 10 && !numbers.contains(cleaned)) {
                numbers.add(cleaned);
            }
        }
        return numbers;
    }

    /**
     * 전화수신 콜백 발송 (ServiceReceiver의 denyResult와 동일 로직, "call" 타입)
     * 부재중 전화 알림에서 직접 콜백 발송할 때 사용
     */
    private void denyResultForCall(final android.content.Context context, String idx, String sendNumber, final String number) {
        try {
            PreferenceManager preferenceManager = PreferenceManager.getInstance(context);
            String myPhoneNumber = Utils.getPhoneNumber(context);
            RetrofitManager.retrofit(context).create(Client.class)
                    .getCallbackDeny(new CallBackDenyBody(idx, sendNumber, number, preferenceManager.getServerToken(), myPhoneNumber))
                    .enqueue(new ApiCallback<DefaultResult>() {
                        @Override
                        public void onSuccess(DefaultResult response) {
                            if (response.result.equals("1")) {
                                SQLiteDBHelperDao sQLiteDBHelperDao = new SQLiteDBHelperDao(context);
                                switch (Utils.GetIntSharedPreferenceNew(context, PREF_SMS_SEND_TYPE)) {
                                    case 1: {
                                        if (!sQLiteDBHelperDao.getConfigurationVo(0, number, 1, "CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork (missed call)");
                                            CBMAutoSendService.startWork(context, number, "call");
                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now, number, 0, "CALL"));
                                            } catch (Exception e) {}
                                        }
                                        break;
                                    }
                                    case 2: {
                                        long nowTime = System.currentTimeMillis();
                                        if (!sQLiteDBHelperDao.getConfigurationVo((nowTime - (60000 * 60 * 24L)), number, 2, "CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork (missed call)");
                                            CBMAutoSendService.startWork(context, number, "call");
                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now, number, 0, "CALL"));
                                            } catch (Exception e) {}
                                        }
                                        break;
                                    }
                                    case 3: {
                                        long nowTime = System.currentTimeMillis();
                                        if (!sQLiteDBHelperDao.getConfigurationVo((nowTime - (60000 * 60 * 24 * 7)), number, 2, "CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork (missed call)");
                                            CBMAutoSendService.startWork(context, number, "call");
                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now, number, 0, "CALL"));
                                            } catch (Exception e) {}
                                        }
                                        break;
                                    }
                                    case 4: {
                                        long nowTime = System.currentTimeMillis();
                                        if (!sQLiteDBHelperDao.getConfigurationVo((nowTime - (1000L * 60 * 60 * 24 * 30L)), number, 2, "CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork (missed call)");
                                            CBMAutoSendService.startWork(context, number, "call");
                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now, number, 0, "CALL"));
                                            } catch (Exception e) {}
                                        }
                                        break;
                                    }
                                }
                            }
                        }

                        @Override
                        public void onFail(int error, String msg) {
                            Utils.Log(TAG + " denyResultForCall API failed: " + msg);
                        }

                        @Override
                        public void onTokenError() {
                            Utils.Log(TAG + " denyResultForCall token error");
                        }
                    });
        } catch (Exception ignored) {
            Utils.Log(TAG + " denyResultForCall exception: " + ignored.getMessage());
        }
    }

    /**
     * 알림에서 전화번호 추출
     * 방법 1: 알림에서 직접 추출
     * 방법 2: 연락처 이름으로 검색
     * 방법 3: SMS Content Provider 조회
     */
    private String extractPhoneNumber(StatusBarNotification sbn) {
        try {
            Notification notification = sbn.getNotification();
            Bundle extras = notification.extras;

            if (extras == null) {
                return extractFromSmsProvider();
            }

            // 방법 0: MessagingStyle에서 발신자 전화번호 추출 (가장 정확)
            String phoneFromStyle = extractFromMessagingStyle(notification);
            if (phoneFromStyle != null) {
                return phoneFromStyle;
            }

            String title = extras.getString(Notification.EXTRA_TITLE);
            String subText = extras.getString(Notification.EXTRA_SUB_TEXT);
            String text = extras.getString(Notification.EXTRA_TEXT);

            // 방법 1: title에서 전화번호 직접 추출
            if (!TextUtils.isEmpty(title)) {
                String cleaned = title.replaceAll("[^0-9]", "");
                if (cleaned.length() >= 10 && cleaned.startsWith("0")) {
                    Utils.Log(TAG + " Extracted from TITLE: " + cleaned);
                    return cleaned;
                }
            }

            // 방법 2: subText에서 추출
            if (!TextUtils.isEmpty(subText)) {
                String cleaned = subText.replaceAll("[^0-9]", "");
                if (cleaned.length() >= 10 && cleaned.startsWith("0")) {
                    Utils.Log(TAG + " Extracted from SUB_TEXT: " + cleaned);
                    return cleaned;
                }
            }

            // 방법 3: text에서 추출
            if (!TextUtils.isEmpty(text)) {
                String[] words = text.split("\\s+");
                for (String word : words) {
                    String cleaned = word.replaceAll("[^0-9]", "");
                    if (cleaned.startsWith("010") && cleaned.length() >= 10) {
                        Utils.Log(TAG + " Extracted from TEXT: " + cleaned);
                        return cleaned;
                    }
                }
            }

            Utils.Log(TAG + " No direct phone number. Title: " + title + ", SubText: " + subText);

            // 방법 4: SMS Content Provider에서 최근 메시지 조회 (가장 정확한 발신 번호)
            Utils.Log(TAG + " Trying to extract from SMS Content Provider");
            String phoneFromProvider = extractFromSmsProvider();
            if (phoneFromProvider != null) {
                return phoneFromProvider;
            }

            // 방법 5: 연락처 이름으로 전화번호 검색 (최후 수단)
            if (!TextUtils.isEmpty(title)) {
                Utils.Log(TAG + " Trying to lookup contact by name: " + title);
                String phoneFromContact = lookupContactByName(title);
                if (phoneFromContact != null) {
                    return phoneFromContact;
                }
            }

            return null;

        } catch (Exception e) {
            Utils.Log(TAG + " Error extracting phone number: " + e.getMessage());
            RealmManager.writeLog(TAG + " Error: " + e.getMessage());
        }

        return null;
    }

    /**
     * 연락처 이름으로 전화번호 검색
     */
    private String lookupContactByName(String displayName) {
        android.database.Cursor cursor = null;
        try {
            // 이름에서 특수문자 제거 (⁨, ⁩ 등)
            String cleanName = displayName.replaceAll("[^가-힣a-zA-Z0-9\\s]", "").trim();

            if (TextUtils.isEmpty(cleanName)) {
                Utils.Log(TAG + " Empty name after cleaning");
                return null;
            }

            Utils.Log(TAG + " Searching for contact: " + cleanName);

            // 연락처 검색 (DISPLAY_NAME으로)
            cursor = getContentResolver().query(
                    android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{
                            android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER,
                            android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                    },
                    android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                    new String[]{"%" + cleanName + "%"},
                    null
            );

            if (cursor != null && cursor.moveToFirst()) {
                int numberIndex = cursor.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER);
                int nameIndex = cursor.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);

                if (numberIndex >= 0) {
                    String number = cursor.getString(numberIndex);
                    String name = nameIndex >= 0 ? cursor.getString(nameIndex) : "";

                    Utils.Log(TAG + " Found contact: " + name + " -> " + number);
                    RealmManager.writeLog(TAG + " Found contact: " + name + " -> " + number);

                    // 전화번호 정리
                    String cleaned = number.replaceAll("[^0-9]", "");

                    if (!TextUtils.isEmpty(cleaned) && cleaned.length() >= 10) {
                        return cleaned;
                    }
                }
            } else {
                Utils.Log(TAG + " No contact found for name: " + cleanName);
            }

        } catch (Exception e) {
            Utils.Log(TAG + " Error looking up contact: " + e.getMessage());
            RealmManager.writeLog(TAG + " Contact lookup error: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return null;
    }

    /**
     * SMS Content Provider에서 최근 메시지의 발신 번호 추출
     * 재시도 로직 포함 (타이밍 문제 해결)
     */
    private String extractFromSmsProvider() {
        // 첫 시도: 즉시 조회
        String result = querySmsProvider(10000); // 10초 범위

        if (result != null) {
            return result;
        }

        // 두 번째 시도: 1초 대기 후 재조회 (SMS DB 저장 완료 대기)
        try {
            Utils.Log(TAG + " First attempt failed, retrying after 1 second...");
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Utils.Log(TAG + " Sleep interrupted: " + e.getMessage());
        }

        result = querySmsProvider(15000); // 15초 범위로 확대

        if (result == null) {
            Utils.Log(TAG + " Second attempt also failed");
        }

        return result;
    }

    /**
     * SMS Content Provider 조회 (실제 쿼리 실행)
     */
    private String querySmsProvider(long timeRangeMs) {
        android.database.Cursor cursor = null;
        try {
            long timeAgo = System.currentTimeMillis() - timeRangeMs;

            cursor = getContentResolver().query(
                    android.provider.Telephony.Sms.CONTENT_URI,
                    new String[]{"address", "date", "body", "type"},
                    "date > ? AND type = 1", // type=1: 수신 메시지만
                    new String[]{String.valueOf(timeAgo)},
                    "date DESC LIMIT 1"
            );

            if (cursor != null && cursor.moveToFirst()) {
                int addressIndex = cursor.getColumnIndex("address");
                int dateIndex = cursor.getColumnIndex("date");
                int bodyIndex = cursor.getColumnIndex("body");

                if (addressIndex >= 0) {
                    String address = cursor.getString(addressIndex);
                    String body = bodyIndex >= 0 ? cursor.getString(bodyIndex) : "";
                    long date = dateIndex >= 0 ? cursor.getLong(dateIndex) : 0;

                    Utils.Log(TAG + " Extracted from SMS Provider: " + address + ", body: " + body + ", date: " + date);
                    RealmManager.writeLog(TAG + " Extracted from SMS Provider: " + address);

                    // 전화번호 정리 (하이픈, 공백 제거)
                    String cleaned = address.replaceAll("[^0-9]", "");

                    if (!TextUtils.isEmpty(cleaned) && cleaned.length() >= 10) {
                        return cleaned;
                    } else {
                        Utils.Log(TAG + " Invalid phone number format: " + cleaned);
                    }
                }
            } else {
                Utils.Log(TAG + " No recent SMS found in Content Provider (range: " + timeRangeMs + "ms)");
            }

        } catch (Exception e) {
            Utils.Log(TAG + " Error querying SMS Provider: " + e.getMessage());
            RealmManager.writeLog(TAG + " SMS Provider Error: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return null;
    }

    /**
     * 알림에서 메시지 내용 추출
     */
    private String extractMessageText(StatusBarNotification sbn) {
        try {
            Notification notification = sbn.getNotification();
            Bundle extras = notification.extras;

            if (extras != null) {
                return extras.getString(Notification.EXTRA_TEXT);
            }
        } catch (Exception e) {
            Utils.Log(TAG + " Error extracting message text: " + e.getMessage());
        }

        return null;
    }

    /**
     * OnePageSmsReceiver의 denyResult 메서드와 동일한 로직
     */
    private void denyResult(final android.content.Context context, String idx, String sendNumber, final String number) {
        try {
            PreferenceManager preferenceManager = PreferenceManager.getInstance(context);
            String myPhoneNumber = Utils.getPhoneNumber(context);
            RetrofitManager.retrofit(context).create(Client.class)
                    .getCallbackDeny(new CallBackDenyBody(idx,
                            sendNumber,
                            number,
                            preferenceManager.getServerToken(),
                            myPhoneNumber))
                    .enqueue(new ApiCallback<DefaultResult>() {
                        @Override
                        public void onSuccess(DefaultResult response) {
                            if(response.result.equals("1")) {
                                SQLiteDBHelperDao sQLiteDBHelperDao = new SQLiteDBHelperDao(context);
                                switch (Utils.GetIntSharedPreferenceNew(context, PREF_SMS_SEND_TYPE)) {
                                    case 1: {
                                        if(!sQLiteDBHelperDao.getConfigurationVo(0 , number , 1,"SMS")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork (from NotificationListener)");
                                            CBMAutoSendService.startWork(context, number, "text");
                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , number , 0,"SMS"));
                                            }catch (Exception e) {
                                            }
                                        }
                                        break;
                                    }
                                    case 2: {
                                        long nowTime = System.currentTimeMillis();
                                        if(!sQLiteDBHelperDao.getConfigurationVo((nowTime-(60000 * 60 * 24L)) , number , 2,"SMS")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork (from NotificationListener)");
                                            CBMAutoSendService.startWork(context, number, "text");

                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , number , 0,"SMS"));
                                            }catch (Exception e) {
                                            }
                                        }
                                        break;
                                    }
                                    case 3: {
                                        long nowTime = System.currentTimeMillis();
                                        if(!sQLiteDBHelperDao.getConfigurationVo((nowTime-(60000 * 60 * 24 * 7)) , number , 2,"SMS")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork (from NotificationListener)");
                                            CBMAutoSendService.startWork(context, number, "text");

                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , number , 0,"SMS"));
                                            }catch (Exception e) {
                                            }
                                        }
                                        break;

                                    }
                                    case 4: {
                                        long nowTime = System.currentTimeMillis();

                                        Calendar cal = Calendar.getInstance ();
                                        cal.add (Calendar.MONTH, -1 );
                                        if(!sQLiteDBHelperDao.getConfigurationVo((nowTime-cal.getTimeInMillis()) , number , 2,"SMS")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork (from NotificationListener)");
                                            CBMAutoSendService.startWork(context, number, "text");

                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , number , 0,"SMS"));
                                            }catch (Exception e) {
                                            }
                                        }
                                        break;
                                    }
                                }
                            }
                        }

                        @Override
                        public void onFail(int error, String msg) {
                            Utils.Log(TAG + " API failed: " + msg);
                        }

                        @Override
                        public void onTokenError() {
                            Utils.Log(TAG + " Token error");
                        }
                    });
        } catch (Exception ignored) {
            Utils.Log(TAG + " Exception in denyResult: " + ignored.getMessage());
        }
    }
}
