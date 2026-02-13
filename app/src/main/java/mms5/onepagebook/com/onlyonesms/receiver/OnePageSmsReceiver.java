package mms5.onepagebook.com.onlyonesms.receiver;

import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK;
import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP;
import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteException;
import android.os.Build;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.text.TextUtils;
import android.util.Log;


import androidx.core.app.NotificationCompat;

import com.google.android.mms.util_alt.SqliteWrapper;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.HashMap;

import mms5.onepagebook.com.onlyonesms.CBMListActvitity;
import mms5.onepagebook.com.onlyonesms.R;
import mms5.onepagebook.com.onlyonesms.SteppingStoneActivity;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackDenyBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingChangedNumberBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.db.CallConfigurationVo;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBHelperDao;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.service.CBMAutoSendService;
import mms5.onepagebook.com.onlyonesms.util.GroupNoticiation;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class OnePageSmsReceiver extends BroadcastReceiver implements Constants {
    private static final String ACTION_RECEIVED = "android.provider.Telephony.SMS_RECEIVED";
    private static final String RECEIVE_NEW_MESSAGE = "android.provider.Telephony.WAP_PUSH_RECEIVED";
    private static final String EXTRA_ERROR_CODE = "errorCode";

    // Queue 방식으로 변경: 동시 다발 SMS 지원 (번호, 텍스트 쌍 저장)
    private static class SmsData {
        String number;
        String text;
        SmsData(String number, String text) {
            this.number = number;
            this.text = text;
        }
    }
    private static final ConcurrentLinkedQueue<SmsData> mSmsQueue = new ConcurrentLinkedQueue<>();


    public static ContentValues parseReceivedSmsMessage(final Context context, final SmsMessage[] msgs, final int error) {
        final SmsMessage sms = msgs[0];
        final ContentValues values = new ContentValues();
        values.put("address", sms.getDisplayOriginatingAddress());
        values.put("body", buildMessageBodyFromPdus(msgs));
        if (hasSmsDateSentColumn(context)) {
            values.put("date_sent", sms.getTimestampMillis());
        }
        values.put("protocol", sms.getProtocolIdentifier());
        if (sms.getPseudoSubject().length() > 0) {
            values.put("subject", sms.getPseudoSubject());
        }
        values.put("reply_path_present", sms.isReplyPathPresent() ? 1 : 0);
        values.put("service_center", sms.getServiceCenterAddress());

        // Error code
        values.put("error_code", error);

        return values;
    }

    public static boolean hasSmsDateSentColumn(Context context) {
        boolean sHasSmsDateSentColumn;
        Cursor cursor = null;
        try {
            final ContentResolver resolver = context.getContentResolver();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                String[] TEST_DATE_SENT_PROJECTION = new String[]{Telephony.Sms.DATE_SENT};
                cursor = SqliteWrapper.query(
                        context,
                        resolver,
                        Telephony.Sms.CONTENT_URI,
                        TEST_DATE_SENT_PROJECTION,
                        null,
                        null,
                        Telephony.Sms.DATE_SENT + " ASC LIMIT 1");
                sHasSmsDateSentColumn = true;
            } else {
                sHasSmsDateSentColumn = false;
            }

        } catch (final SQLiteException e) {
            sHasSmsDateSentColumn = false;
            RealmManager.writeLog("yuchan_log OnePageSmsRecevier error 01 "+e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return sHasSmsDateSentColumn;
    }

    private static String buildMessageBodyFromPdus(final SmsMessage[] msgs) {
        if (msgs.length == 1) {
            return replaceFormFeeds(msgs[0].getDisplayMessageBody());
        } else {
            final StringBuilder body = new StringBuilder();
            for (final SmsMessage msg : msgs) {
                try {
                    body.append(msg.getDisplayMessageBody());
                } catch (NullPointerException ignored) {
                    RealmManager.writeLog("yuchan_log OnePageSmsReceiver error 02 "+ignored.getMessage());
                }
            }
            return replaceFormFeeds(body.toString());
        }
    }

    private static String replaceFormFeeds(final String s) {
        return s == null ? "" : s.replace('\f', '\n');
    }

    public static Long getMessageDate(final SmsMessage sms, long now) {
        final Calendar buildDate = new GregorianCalendar(2011, 8, 18);    // 18 Sep 2011
        final Calendar nowDate = new GregorianCalendar();
        nowDate.setTimeInMillis(now);
        if (nowDate.before(buildDate)) {
            now = sms.getTimestampMillis();
        }
        return now;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        Utils.Log("OnePageSmsReceiver onReceive-------------");
        Log.d("CHECK", "메시지 센드 확인1");
        RealmManager.writeLog("OnePageSmsReceiver onReceive-------------");

        if (ACTION_RECEIVED.equals(intent.getAction()) || RECEIVE_NEW_MESSAGE.equals(intent.getAction())) {
            RealmManager.writeLog("OnePageSmsReceiver Action received-------------");
            Log.d("CHECK", "메시지 센드 확인2");
            String number = "";
            String text = "";
            Bundle bundle = intent.getExtras();
            if (bundle == null) {
                return;
            }

            Log.d("CHECK", "메시지 센드 확인3");
            Object[] data = (Object[]) bundle.get("pdus");
            if (data != null) {
                int errorCode = intent.getIntExtra(EXTRA_ERROR_CODE, 0);
                SmsMessage[] messages = new SmsMessage[data.length];
                boolean hasToInsert = true;
                for (int i = 0; i < data.length; i++) {
                    Object pdu = data[i];
                    SmsMessage message = SmsMessage.createFromPdu((byte[]) pdu);
                    if (message == null) {
                        continue;
                    }
                    messages[i] = message;
                    number = messages[0].getOriginatingAddress();
                    text = messages[0].getMessageBody();
                    hasToInsert = distinguish(context, message);

                    // Queue에 추가 (동시 다발 SMS 지원)
                    if (!TextUtils.isEmpty(number)) {
                        mSmsQueue.offer(new SmsData(number, text != null ? text : ""));
                        Utils.Log("OnePageSmsReceiver: Added to queue - " + number + " (Queue size: " + mSmsQueue.size() + ")");
                    }
                }

                if (hasToInsert) {
                    try {
                        insertSms(context, messages, errorCode);
                    } catch (Exception e) {
                        // 기본 SMS 앱이 아닌 경우 SMS Provider 쓰기 실패 가능
                        Log.w("OnePageSmsReceiver", "insertSms failed: " + e.getMessage());
                    }
                }
            }

            // Queue에서 모든 SMS를 꺼내서 콜백 처리
            boolean check1 = Utils.GetBooleanSharedPreference(context, PREF_CHECK1);
            boolean check5 = Utils.GetBooleanSharedNewPreference(context, PREF_CHECK5);
            String useJson = PreferenceManager.getInstance(context).getUseJson();

            Log.d("CHECK", "메시지 센드 확인4 - Queue size: " + mSmsQueue.size());
            RealmManager.writeLog("OnePageSmsReceiver check1=" + check1 + " check5=" + check5);

            int processedCount = 0;
            while (!mSmsQueue.isEmpty()) {
                SmsData smsData = mSmsQueue.poll();
                if (smsData == null || TextUtils.isEmpty(smsData.number)) continue;

                processedCount++;
                Utils.Log("OnePageSmsReceiver processing [" + processedCount + "] " + smsData.number);

                if (check1 && !TextUtils.isEmpty(useJson)) {
                    Log.d("CHECK", "메시지 센드 확인5 [" + processedCount + "]");
                    if(Utils.Is010PhoneNumber(smsData.number)) {
                        UserInfo userInfo = GsonManager.getGson().fromJson(useJson, UserInfo.class);
                        String myNumber = Utils.getPhoneNumber(context);
                        denyTwoResult(context , userInfo.id , myNumber , smsData.number);
                    }
                }

                if (check5 && !TextUtils.isEmpty(useJson)) {
                    Log.d("CHECK", "메시지 센드 확인6 [" + processedCount + "]");
                    Utils.Log("OnePageSmsReceiver onReceive: 19 [" + processedCount + "]");
                    RealmManager.writeLog("OnePageSmsReceiver onReceive: 19 [" + processedCount + "] " + smsData.number);
                    if(Utils.Is010PhoneNumber(smsData.number) && !smsData.text.contains("[콜백]")) {
                        Utils.Log("ServiceReceiver start CBMAutoSendService [" + processedCount + "]");
                        Log.d("CHECK", "메시지 센드 확인632131 [" + processedCount + "]");
                        UserInfo userInfo = GsonManager.getGson().fromJson(useJson, UserInfo.class);
                        String myNumber = Utils.getPhoneNumber(context);
                        denyResult(context, userInfo.id , myNumber , smsData.number);
                    }
                }
            }
            Utils.Log("OnePageSmsReceiver: Processed " + processedCount + " SMS messages");
        }
    }

    private void insertSms(Context context, SmsMessage[] messages, int errorCode) {
        ContentValues messageValues = parseReceivedSmsMessage(context, messages, errorCode);
        long nowInMillis = System.currentTimeMillis();
        long receivedTimestampMs = getMessageDate(messages[0], nowInMillis);
        messageValues.put("date", receivedTimestampMs);
        messageValues.put("read", 0);
        messageValues.put("seen", 0);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            context.getContentResolver().insert(Telephony.Sms.Inbox.CONTENT_URI, messageValues);
        }
    }

    private boolean distinguish(Context context, SmsMessage message) {
        String address = message.getDisplayOriginatingAddress();
        String body = message.getDisplayMessageBody();

        uploadSms(context, address, body);
        if (checkMsg(body)) {
            return false;
        }

        return true;
    }

    private boolean checkMsg(String m) {
        if (m.contains(FRAG_01)) {
            if (m.contains(FRAG_S4)) return true;
            if (m.contains(FRAG_S8)) return true;
            if (m.contains(FRAG_S6)) return true;
            if (m.contains(FRAG_S7)) return true;
            if (m.contains(FRAG_S2)) return true;
            if (m.contains(FRAG_S1)) return true;
            if (m.contains(FRAG_S3)) return true;
            if (m.contains(FRAG_S5)) return true;
        }

        return false;
    }

    private void uploadSms(Context context, String address, String message) {
        if (!TextUtils.isEmpty(PreferenceManager.getInstance(context).getUseJson())) {
            UserInfo userInfo = GsonManager.getGson().fromJson(PreferenceManager.getInstance(context).getUseJson(), UserInfo.class);
            if (!TextUtils.isEmpty(userInfo.id)) {
                PreferenceManager preferenceManager = PreferenceManager.getInstance(context);
                String number = Utils.getPhoneNumber(context);
                RetrofitManager.retrofit(context).create(Client.class)
                        .sendChangedNumber(new SendingChangedNumberBody(userInfo.id, number, address, message , preferenceManager.getServerToken(), number))
                        .enqueue(new ApiCallback<DefaultResult>() {
                            @Override
                            public void onSuccess(DefaultResult response) {
                            }

                            @Override
                            public void onFail(int error, String msg) {
                            }

                            @Override
                            public void onTokenError() {
                            }
                        });
            }
        }
    }


    private void spitNotification(Context context, SmsMessage[] messages) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "default");
        builder.setSmallIcon(R.mipmap.ic_launcher);
        builder.setContentTitle(context.getString(R.string.app_name));
        builder.setContentText(messages[0].getDisplayMessageBody());
        builder.setDefaults(NotificationCompat.DEFAULT_SOUND);
        builder.setAutoCancel(true);
        builder.setGroup("ONlY_ONE_SMS");

        Intent intent = new Intent(context, SteppingStoneActivity.class);

        PendingIntent pendingIntent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
            pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        }else {
            pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT);
        }
        builder.setContentIntent(pendingIntent);

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channelService = new NotificationChannel("default",
                    "기본채널",
                    NotificationManager.IMPORTANCE_DEFAULT);
            channelService.setShowBadge(false);
            notificationManager.createNotificationChannel(channelService);
        }

        notificationManager.notify(NOTIFICATION_ID, builder.build());
        GroupNoticiation group = new GroupNoticiation();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.notify(0, group.groupNoticiation(context , "default").build());
        } else {
            notificationManager.notify(0, group.groupNoticiation(context).build());
        }

//        int badgeCount = Utils.GetIntSharedPreference(context, PREF_BADGE_CNT) + 1;
//        ShortcutBadger.applyCount(context, badgeCount);
//        Utils.PutSharedPreference(context, PREF_BADGE_CNT, badgeCount);
    }

    private void denyResult(final Context context , String idx , String sendNumber , final String number) {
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
                                            RealmManager.writeLog("CBMAutoSendService startWork");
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
                                            RealmManager.writeLog("CBMAutoSendService startWork");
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
                                            RealmManager.writeLog("CBMAutoSendService startWork");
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
                                            RealmManager.writeLog("CBMAutoSendService startWork");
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
                        }

                        @Override
                        public void onTokenError() {
                        }
                    });
        } catch (Exception ignored) {
        }
    }

    private void denyTwoResult(final Context context , String idx , String sendNumber , final String phoneNumber) {
        try {

            PreferenceManager preferenceManager = PreferenceManager.getInstance(context);
            String myPhoneNumber = Utils.getPhoneNumber(context);
            RetrofitManager.retrofit(context).create(Client.class)
                    .getCallbackDeny(new CallBackDenyBody(idx,
                            sendNumber,
                            phoneNumber,
                            preferenceManager.getServerToken(),
                            myPhoneNumber))
                    .enqueue(new ApiCallback<DefaultResult>() {
                        @Override
                        public void onSuccess(DefaultResult response) {
                            if(response.result.equals( "1")) {
                                Utils.Log("ServiceReceiver onReceive: 2 mPhoneNumberOut => " + phoneNumber);
                                Intent it = new Intent(context, CBMListActvitity.class);
                                it.addFlags(FLAG_ACTIVITY_NEW_TASK |FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                                it.putExtra(EXTRA_SND_NUM, phoneNumber);
                                context.startActivity(it);
                            }
                        }


                        @Override
                        public void onFail(int error, String msg) {
                        }

                        @Override
                        public void onTokenError() {
                        }
                    });
        } catch (Exception ignored) {
        }
    }
}
