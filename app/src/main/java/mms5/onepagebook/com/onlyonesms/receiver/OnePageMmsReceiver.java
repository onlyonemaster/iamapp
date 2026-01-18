package mms5.onepagebook.com.onlyonesms.receiver;

import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK;
import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP;
import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.provider.Telephony;
import android.text.TextUtils;
import android.util.Log;

import com.android.mms.transaction.PushReceiver;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.MessageFormat;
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
 * Created by jeonghopark on 2019-11-06.
 */
public class OnePageMmsReceiver extends PushReceiver implements Constants {
    private static long mRecvMillis = 0L;
    private Context _context;

    @Override
    public void onReceive(Context context, Intent intent) {
        Utils.Log("OnePageMmsReceiver ======");
        super.onReceive(context, intent);

        _context = context;
        Runnable runn = new Runnable() {
            @Override
            public void run() {
                parseMMS();
            }
        };
        Handler handler = new Handler();
        handler.postDelayed(runn, 6000);
    }

    private void parseMMS() {
        ContentResolver contentResolver = _context.getContentResolver();
        final String[] projection = new String[] { "_id" };
        Uri uri = Uri.parse("content://mms");
        Cursor cursor = contentResolver.query(uri, projection, null, null, "_id desc limit 1");

        if (cursor.getCount() == 0) {
            cursor.close();
            return;
        }

        cursor.moveToFirst();
        @SuppressLint("Range") String id = cursor.getString(cursor.getColumnIndex("_id"));
        cursor.close();

        String number = parseNumber(id);
        Utils.Log("MMSReceiver.java | parseMMS |" + number + "|");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                && Telephony.Sms.getDefaultSmsPackage(_context).equals(_context.getPackageName())) {
            //spitNotification(_context, msg);
        }

        if(mRecvMillis + 2000 < System.currentTimeMillis()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                    /*&& Telephony.Sms.getDefaultSmsPackage(_context).equals(_context.getPackageName())*/) {

                boolean check1 = Utils.GetBooleanSharedPreference(_context, PREF_CHECK1);
                if (check1) {
                    if(Utils.Is010PhoneNumber(number)) {
                        String userJson = PreferenceManager.getInstance(_context).getUseJson();
                        UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                        String myNumber = Utils.getPhoneNumber(_context);
                        denyTwoResult(_context , userInfo.id , myNumber , number);

                    }
                }

                boolean check5 = Utils.GetBooleanSharedNewPreference(_context, PREF_CHECK5);
                if (check5 && !TextUtils.isEmpty(PreferenceManager.getInstance(_context).getUseJson())) {
                    Utils.Log("ServiceReceiver onReceive: 19");
                    RealmManager.writeLog("OnePageMmsReceiver onReceive: 19");
                    if(Utils.Is010PhoneNumber(number) && !isCallback(id)) {
                        String userJson = PreferenceManager.getInstance(_context).getUseJson();
                        UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                        String myNumber = Utils.getPhoneNumber(_context);
                        denyResult(_context, userInfo.id, myNumber, number);
                    }
                }
            }
        }

        mRecvMillis = System.currentTimeMillis();
    }

    @SuppressLint("Range")
    private String parseNumber(String $id) {
        String result = null;

        Uri uri = Uri.parse(MessageFormat.format("content://mms/{0}/addr", $id));
        String[] projection = new String[] { "address" };
        String selection = "msg_id = ? and type = 137";// type=137은 발신자
        String[] selectionArgs = new String[] { $id };

        Cursor cursor = _context.getContentResolver().query(uri, projection, selection, selectionArgs, "_id asc limit 1");

        if (cursor.getCount() == 0) {
            cursor.close();
            return result;
        }

        cursor.moveToFirst();
        result = cursor.getString(cursor.getColumnIndex("address"));
        cursor.close();

        return result;
    }


    private boolean isCallback(String $id) {
        Uri uri = Uri.parse(MessageFormat.format("content://mms/part/{0}", $id));
        boolean callback = false;

        try {
            InputStream inputStream =  _context.getContentResolver().openInputStream(uri);

            if(inputStream != null) {
                InputStreamReader inputStreamReader = new InputStreamReader(inputStream, "UTF-8");
                BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
                String temp = bufferedReader.readLine();
                while (temp != null) {
                    if(temp.contains("[콜백]")) {
                        callback = true;
                        break;
                    }
                    temp = bufferedReader.readLine();
                }

                inputStream.close();
                return callback;
            }
        }catch (Exception e) {
            return callback;
        }
        return false;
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
