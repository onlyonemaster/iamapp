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
    private static String mPhoneNumberIn;
    private static String mPhoneNumberOut;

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
            mPhoneNumberOut = intent.getExtras().getString(Intent.EXTRA_PHONE_NUMBER);
            Utils.Log("ServiceReceiver onReceive: 3 mPhoneNumberOut => " + mPhoneNumberOut);
        } else if(action.equals("android.intent.action.PHONE_STATE")) {
            Utils.Log("ServiceReceiver onReceive: 11");
            if(TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
                Utils.Log("ServiceReceiver onReceive: 12");
                mPhoneNumberIn = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
                if(mPhoneNumberIn != null) mIsRinging = true;
            } else if(TelephonyManager.EXTRA_STATE_IDLE.equals(state)) {
                Utils.Log("ServiceReceiver onReceive: 13");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                    /*&& Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName())*/) {
                    Utils.Log("ServiceReceiver onReceive: 14");
                    if (mIsRinging) {
                        Utils.Log("ServiceReceiver onReceive: 15");
                        mIsRinging = false;
                        boolean check2 = Utils.GetBooleanSharedPreference(context, PREF_CHECK2);
                        if (check2 && !TextUtils.isEmpty(PreferenceManager.getInstance(context).getUseJson())) { // 전화수신선택콜백
                            Utils.Log("ServiceReceiver onReceive: 16" + mPhoneNumberIn);
                            if(Utils.Is010PhoneNumber(mPhoneNumberIn)) {
                                String userJson = PreferenceManager.getInstance(context).getUseJson();
                                UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                                String myNumber = Utils.getPhoneNumber(context);
                                denyTwoResult(context , userInfo.id , myNumber , mPhoneNumberIn);
                            }
                        }

                        boolean check4 = Utils.GetBooleanSharedNewPreference(context, PREF_CHECK4);
                        if (check4 && !TextUtils.isEmpty(PreferenceManager.getInstance(context).getUseJson())) { // 전화수신자동콜백
                            Utils.Log("ServiceReceiver onReceive: 19");
                            RealmManager.writeLog("ServiceReceiver onReceive: 19");
                            if(Utils.Is010PhoneNumber(mPhoneNumberIn)) {

                                String userJson = PreferenceManager.getInstance(context).getUseJson();
                                UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                                String myNumber = Utils.getPhoneNumber(context);
                                denyResult(context, userInfo.id , myNumber , mPhoneNumberIn);

                                /*Intent it = new Intent(context, CBMAutoSendActivity.class);
                                it.putExtra(EXTRA_WHICH, "call");
                                it.putExtra(EXTRA_SND_NUM, mPhoneNumberIn);
                                it.addFlags(FLAG_ACTIVITY_NEW_TASK);
                                context.startActivity(it);*/
                            }
                        }
                    } else {
                        Utils.Log("ServiceReceiver onReceive: 17");
                        boolean check3 = Utils.GetBooleanSharedPreference(context, PREF_CHECK3);
                        if (check3 && !TextUtils.isEmpty(PreferenceManager.getInstance(context).getUseJson())) { // 전화발신선택콜백
                            Utils.Log("ServiceReceiver onReceive: 18"+ mPhoneNumberOut);
                            if(Utils.Is010PhoneNumber(mPhoneNumberOut)) {
                                Utils.Log("ServiceReceiver onReceive: 2 mPhoneNumberOut => " + mPhoneNumberOut);
                                String userJson = PreferenceManager.getInstance(context).getUseJson();
                                UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                                String myNumber = Utils.getPhoneNumber(context);
                                denyTwoResult(context , userInfo.id , myNumber , mPhoneNumberOut);
                            }
                        }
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
                                        if(!sQLiteDBHelperDao.getConfigurationVo(0 , mPhoneNumberIn , 1 , "CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork");
                                            CBMAutoSendService.startWork(context, mPhoneNumberIn, "call");
                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , mPhoneNumberIn , 0 , "CALL"));

                                            }catch (Exception e) {
                                            }
                                        }
                                        break;
                                    }
                                    case 2: {
                                        long nowTime = System.currentTimeMillis();
                                        if(!sQLiteDBHelperDao.getConfigurationVo((nowTime-(60000 * 60 * 24L)) , mPhoneNumberIn , 2,"CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork");
                                            CBMAutoSendService.startWork(context, mPhoneNumberIn, "call");

                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , mPhoneNumberIn , 0,"CALL"));
                                            }catch (Exception e) {
                                            }
                                        }
                                        break;
                                    }
                                    case 3: {
                                        long nowTime = System.currentTimeMillis();
                                        if(!sQLiteDBHelperDao.getConfigurationVo((nowTime-(60000 * 60 * 24 * 7)) , mPhoneNumberIn , 2,"CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork");
                                            CBMAutoSendService.startWork(context, mPhoneNumberIn, "call");

                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , mPhoneNumberIn , 0,"CALL"));
                                            }catch (Exception e) {
                                            }
                                        }
                                        break;


                                    }
                                    case 4: {
                                        long nowTime = System.currentTimeMillis();
                                        if(!sQLiteDBHelperDao.getConfigurationVo((nowTime-(1000L * 60 * 60 * 24 * 30L)) , mPhoneNumberIn , 2,"CALL")) {
                                            RealmManager.writeLog("CBMAutoSendService startWork");
                                            CBMAutoSendService.startWork(context, mPhoneNumberIn, "call");

                                            try {
                                                long now = System.currentTimeMillis();
                                                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , mPhoneNumberIn , 0,"CALL"));
                                            }catch (Exception e) {
                                            }
                                        }
                                        break;
                                    }
                                }
                                mPhoneNumberIn = null;
                                mPhoneNumberOut = null;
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

                                mPhoneNumberIn = null;
                                mPhoneNumberOut = null;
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
