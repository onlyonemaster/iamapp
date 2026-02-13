package mms5.onepagebook.com.onlyonesms.receiver;

import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK;
import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP;
import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.Log;

import java.util.Calendar;
import java.util.concurrent.ConcurrentLinkedQueue;

import mms5.onepagebook.com.onlyonesms.CBMListActvitity;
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
import mms5.onepagebook.com.onlyonesms.service.CBMAutoSendService;
import mms5.onepagebook.com.onlyonesms.util.Utils;

/**
 * Created by jeonghopark on 2019-07-17.
 */
public class ServiceReceiver extends BroadcastReceiver implements Constants {
    private static String mLastState;
    private static boolean mIsRinging = false;
    // Queue 방식으로 변경: 동시 다발 전화 지원
    private static final ConcurrentLinkedQueue<String> mPhoneNumberInQueue = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<String> mPhoneNumberOutQueue = new ConcurrentLinkedQueue<>();

    @Override
    public void onReceive(Context context, Intent intent) {

//        MyPhoneStateListener phoneStateListener = new MyPhoneStateListener(context);
//        TelephonyManager telephonyManager = (TelephonyManager)context.getSystemService(Context.TELEPHONY_SERVICE);
//        telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_SERVICE_STATE);
//        telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_CALL_STATE);

        String action = intent.getAction();
        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);

        Utils.Log("ServiceReceiver onReceive: 1 state => " + state);

        if(action.equals(Intent.ACTION_NEW_OUTGOING_CALL)) {
            String phoneNumberOut = intent.getExtras().getString(Intent.EXTRA_PHONE_NUMBER);
            if (!TextUtils.isEmpty(phoneNumberOut)) {
                mPhoneNumberOutQueue.offer(phoneNumberOut);
                Utils.Log("ServiceReceiver onReceive: 3 mPhoneNumberOut => " + phoneNumberOut + " (Queue size: " + mPhoneNumberOutQueue.size() + ")");
            }
        } else if(action.equals("android.intent.action.PHONE_STATE")) {
            Utils.Log("ServiceReceiver onReceive: 11");
            if(TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
                Utils.Log("ServiceReceiver onReceive: 12");
                String phoneNumberIn = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
                if (!TextUtils.isEmpty(phoneNumberIn)) {
                    mPhoneNumberInQueue.offer(phoneNumberIn);
                    Utils.Log("ServiceReceiver onReceive: 12-1 mPhoneNumberIn=" + phoneNumberIn + " (Queue size: " + mPhoneNumberInQueue.size() + ")");
                } else {
                    Utils.Log("ServiceReceiver onReceive: 12-1 mPhoneNumberIn=null (will use NotificationListener)");
                }
                mIsRinging = true;  // READ_CALL_LOG 없어도 RINGING 감지
                Utils.Log("ServiceReceiver onReceive: 12-2 mIsRinging=" + mIsRinging);
            } else if(TelephonyManager.EXTRA_STATE_IDLE.equals(state)) {
                Utils.Log("ServiceReceiver onReceive: 13");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                    /*&& Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName())*/) {
                    Utils.Log("ServiceReceiver onReceive: 14 mIsRinging=" + mIsRinging);
                    if (mIsRinging) {
                        Utils.Log("ServiceReceiver onReceive: 15 (Queue processing start, size=" + mPhoneNumberInQueue.size() + ")");
                        mIsRinging = false;

                        // 2채널 Fallback: Queue가 비어있으면 NotificationListener가 저장한 번호 사용
                        if (mPhoneNumberInQueue.isEmpty()) {
                            long storedTime = Utils.GetLongSharedPreference(context, PREF_NOTIFICATION_INCOMING_TIME);
                            long now = System.currentTimeMillis();
                            // 30초 이내에 저장된 번호만 사용 (오래된 데이터 방지)
                            if ((now - storedTime) < 30000) {
                                String notificationNumber = Utils.GetStringSharedPreference(context, PREF_NOTIFICATION_INCOMING_NUMBER);
                                if (!TextUtils.isEmpty(notificationNumber)) {
                                    mPhoneNumberInQueue.offer(notificationNumber);
                                    Utils.Log("ServiceReceiver: Using number from NotificationListener: " + notificationNumber);
                                    RealmManager.writeLog("ServiceReceiver: Fallback to NotificationListener number: " + notificationNumber);
                                }
                            }
                            // 사용 후 초기화
                            Utils.PutSharedPreference(context, PREF_NOTIFICATION_INCOMING_NUMBER, "");
                            Utils.PutSharedPreference(context, PREF_NOTIFICATION_INCOMING_TIME, 0L);
                        }

                        boolean check2 = Utils.GetBooleanSharedPreference(context, PREF_CHECK2);
                        boolean check4 = Utils.GetBooleanSharedNewPreference(context, PREF_CHECK4);
                        String useJson = PreferenceManager.getInstance(context).getUseJson();

                        // Queue에서 모든 전화번호를 꺼내서 처리
                        int processedCount = 0;
                        while (!mPhoneNumberInQueue.isEmpty()) {
                            String phoneNumber = mPhoneNumberInQueue.poll();
                            if (TextUtils.isEmpty(phoneNumber)) continue;

                            processedCount++;
                            Utils.Log("ServiceReceiver onReceive: 15-1 [" + processedCount + "] check2=" + check2 + " check4=" + check4 + " useJson.empty=" + TextUtils.isEmpty(useJson) + " phoneIn=" + phoneNumber);

                            if (check2 && !TextUtils.isEmpty(useJson)) { // 전화수신선택콜백
                                Utils.Log("ServiceReceiver onReceive: 16 [" + processedCount + "] " + phoneNumber);
                                if(Utils.Is010PhoneNumber(phoneNumber)) {
                                    UserInfo userInfo = GsonManager.getGson().fromJson(useJson, UserInfo.class);
                                    String myNumber = Utils.getPhoneNumber(context);
                                    denyTwoResult(context , userInfo.id , myNumber , phoneNumber);
                                }
                            }

                            if (check4 && !TextUtils.isEmpty(useJson)) { // 전화수신자동콜백
                                Utils.Log("ServiceReceiver onReceive: 19 [" + processedCount + "] " + phoneNumber);
                                RealmManager.writeLog("ServiceReceiver onReceive: 19 [" + processedCount + "] " + phoneNumber);
                                if(Utils.Is010PhoneNumber(phoneNumber)) {
                                    UserInfo userInfo = GsonManager.getGson().fromJson(useJson, UserInfo.class);
                                    String myNumber = Utils.getPhoneNumber(context);
                                    denyResult(context, userInfo.id , myNumber , phoneNumber);
                                }
                            }
                        }
                        Utils.Log("ServiceReceiver onReceive: 15-2 Processed " + processedCount + " phone numbers");
                    } else {
                        Utils.Log("ServiceReceiver onReceive: 17 (Outgoing Queue processing start, size=" + mPhoneNumberOutQueue.size() + ")");
                        boolean check3 = Utils.GetBooleanSharedPreference(context, PREF_CHECK3);
                        String useJson = PreferenceManager.getInstance(context).getUseJson();

                        // Queue에서 모든 발신 전화번호를 꺼내서 처리
                        int processedCount = 0;
                        while (!mPhoneNumberOutQueue.isEmpty()) {
                            String phoneNumberOut = mPhoneNumberOutQueue.poll();
                            if (TextUtils.isEmpty(phoneNumberOut)) continue;

                            processedCount++;
                            if (check3 && !TextUtils.isEmpty(useJson)) { // 전화발신선택콜백
                                Utils.Log("ServiceReceiver onReceive: 18 [" + processedCount + "] " + phoneNumberOut);
                                if(Utils.Is010PhoneNumber(phoneNumberOut)) {
                                    UserInfo userInfo = GsonManager.getGson().fromJson(useJson, UserInfo.class);
                                    String myNumber = Utils.getPhoneNumber(context);
                                    denyTwoResult(context , userInfo.id , myNumber , phoneNumberOut);
                                }
                            }
                        }
                        Utils.Log("ServiceReceiver onReceive: 17-1 Processed " + processedCount + " outgoing numbers");
                    }
                }
            }
        }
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
                                        if(!sQLiteDBHelperDao.getConfigurationVo(0 , number , 1 , "CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork");
                                            CBMAutoSendService.startWork(context, number, "call");
                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , number , 0 , "CALL"));

                                            }catch (Exception e) {
                                            }
                                        }
                                        break;
                                    }
                                    case 2: {
                                        long nowTime = System.currentTimeMillis();
                                        if(!sQLiteDBHelperDao.getConfigurationVo((nowTime-(60000 * 60 * 24L)) , number , 2,"CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork");
                                            CBMAutoSendService.startWork(context, number, "call");

                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , number , 0,"CALL"));
                                            }catch (Exception e) {
                                            }
                                        }
                                        break;
                                    }
                                    case 3: {
                                        long nowTime = System.currentTimeMillis();
                                        if(!sQLiteDBHelperDao.getConfigurationVo((nowTime-(60000 * 60 * 24 * 7)) , number , 2,"CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork");
                                            CBMAutoSendService.startWork(context, number, "call");

                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , number , 0,"CALL"));
                                            }catch (Exception e) {
                                            }
                                        }
                                        break;


                                    }
                                    case 4: {
                                        long nowTime = System.currentTimeMillis();
                                        if(!sQLiteDBHelperDao.getConfigurationVo((nowTime-(1000L * 60 * 60 * 24 * 30L)) , number , 2,"CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork");
                                            CBMAutoSendService.startWork(context, number, "call");

                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , number , 0,"CALL"));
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
                                Intent it = new Intent(context, CBMListActvitity.class);
                                it.putExtra(EXTRA_SND_NUM, phoneNumber);
                                it.addFlags(FLAG_ACTIVITY_NEW_TASK |FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                                context.startActivity(it);

                                // Queue 방식이므로 더 이상 null 처리 불필요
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
