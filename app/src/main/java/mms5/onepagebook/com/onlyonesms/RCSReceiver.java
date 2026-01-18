package mms5.onepagebook.com.onlyonesms;

import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK;
import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP;
import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;
import static mms5.onepagebook.com.onlyonesms.common.Constants.EXTRA_SND_NUM;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CHECK1;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CHECK5;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_SMS_SEND_TYPE;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.text.TextUtils;
import android.util.Log;

import java.util.Calendar;
import java.util.Set;

import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackDenyBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.db.CallConfigurationVo;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBHelperDao;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.service.CBMAutoSendService;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class RCSReceiver extends BroadcastReceiver
{
    private static final String ACTION_RECEIVED = "com.samsung.rcs.framework.instantmessaging.action.RECEIVE_NEW_MESSAGE";

    @Override
    public void onReceive(Context context, Intent intent)
    {
        Log.d("CHECK", "여기타는지만 확인"+intent.getAction());
        String action = intent.getAction();
        Bundle bundle = intent.getExtras();
        Log.d("CHECK", "Received action : " + action);
        Set<String> keys = bundle.keySet();
        String number = "";
        for (String key : keys) {
            if(key.equals("from")) {
                number = bundle.get(key).toString().substring(7);
                number = "0"+number;
                Log.d("CHECK", "값확인"+number);
                break;
            }
        }

        if (ACTION_RECEIVED.equals(intent.getAction())) {
            RealmManager.writeLog("OnePageSmsReceiver Action received-------------");

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                /*&& Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName())*/) {

                boolean check1 = Utils.GetBooleanSharedPreference(context, PREF_CHECK1);
                if (check1) {
                    if(Utils.Is010PhoneNumber(number)) {
                        String userJson = PreferenceManager.getInstance(context).getUseJson();
                        UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                        String myNumber = Utils.getPhoneNumber(context);
                        denyTwoResult(context , userInfo.id , myNumber , number);
                    }
                }

                boolean check5 = Utils.GetBooleanSharedNewPreference(context, PREF_CHECK5);
                RealmManager.writeLog("OnePageSmsReceiver check 5 -------------");
                if (check5 && !TextUtils.isEmpty(PreferenceManager.getInstance(context).getUseJson())) {
                    Utils.Log("OnePageSmsReceiver onReceive: 19");
                    RealmManager.writeLog("OnePageSmsReceiver onReceive: 19");
                    if(Utils.Is010PhoneNumber(number)) {
                        Utils.Log("ServiceReceiver start CBMAutoSendService");

                        String userJson = PreferenceManager.getInstance(context).getUseJson();
                        UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                        String myNumber = Utils.getPhoneNumber(context);
                        denyResult(context, userInfo.id , myNumber , number);

                        /*Intent it = new Intent(context, CBMAutoSendActivity.class);
                        it.putExtra(EXTRA_SND_NUM, number);
                        it.putExtra(EXTRA_WHICH, "text");
                        it.addFlags(FLAG_ACTIVITY_NEW_TASK);
                        Utils.Log("ServiceReceiver Start CBMAutoSendActivity");
                        context.startActivity(it);*/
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