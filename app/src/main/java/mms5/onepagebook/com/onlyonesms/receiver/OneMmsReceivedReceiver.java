package mms5.onepagebook.com.onlyonesms.receiver;

import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK;
import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP;
import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;


import androidx.core.app.NotificationCompat;

import com.klinker.android.send_message.MmsReceivedReceiver;

import mms5.onepagebook.com.onlyonesms.CBMListActvitity;
import mms5.onepagebook.com.onlyonesms.R;
import mms5.onepagebook.com.onlyonesms.SteppingStoneActivity;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackDenyBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingChangedNumberBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.util.GroupNoticiation;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class OneMmsReceivedReceiver extends MmsReceivedReceiver implements Constants {

    @Override
    public void onMessageReceived(Context context, Uri messageUri) {
        Utils.Log("onMessageReceived");
        String sndPhoneNum = "";

        try {
            Cursor curPdu = context.getContentResolver().query(Uri.parse("content://mms"), null, null, null, null);
            if (curPdu != null) {
                if (curPdu.moveToNext()) {
                    String id = curPdu.getString(curPdu.getColumnIndex("_id"));
                    Uri uriAddr = Uri.parse("content://mms/" + id + "/addr");
                    Cursor curAddr = context.getContentResolver().query(uriAddr, null, null, null, null);
                    if (curAddr != null) {
                        if (curAddr.moveToNext()) {
                            String address = curAddr.getString(curAddr.getColumnIndex("address"));
                            sndPhoneNum = address;
                            Cursor curPart = context.getContentResolver().query(Uri.parse("content://mms/part"), null, null, null, null);

                            if (curPart != null) {
                                if (curPart.moveToLast()) {
                                    int index = curPart.getColumnIndex("text");
                                    String message1 = curPart.getString(index);
                                    uploadSms(context, address, message1);
                                    if (checkMsg(message1)) {
                                        context.getContentResolver().delete(messageUri, null, null);
                                    } else {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                                                /*&& Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName())*/) {
                                            spitNotification(context, message1);
                                        }
                                    }
                                }
                                curPart.close();
                            }
                        }
                        curAddr.close();
                    }
                }
                curPdu.close();
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                    /*&& Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName())*/) {

                boolean check1 = Utils.GetBooleanSharedPreference(context, PREF_CHECK1);
                if (check1) {
                    if(Utils.Is010PhoneNumber(sndPhoneNum)) {
                        String userJson = PreferenceManager.getInstance(context).getUseJson();
                        UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                        String myNumber = Utils.getPhoneNumber(context);
                        denyTwoResult(context , userInfo.id , myNumber , sndPhoneNum);
                    }
                }
            }
        } catch (Exception ignored) {
            RealmManager.writeLog("yuchan_log OneMmsReceivedReciver 01 error "+ignored.getMessage());
        }
    }

    @Override
    public void onError(Context context, String s) {
    }

    private void uploadSms(Context context, String address, String message) {
        if (!TextUtils.isEmpty(PreferenceManager.getInstance(context).getUseJson())) {
            UserInfo userInfo = GsonManager.getGson().fromJson(PreferenceManager.getInstance(context).getUseJson(), UserInfo.class);

            PreferenceManager preferenceManager = PreferenceManager.getInstance(context);

            if (!TextUtils.isEmpty(userInfo.id)) {
                String number = Utils.getPhoneNumber(context);
                RetrofitManager.retrofit(context).create(Client.class)
                        .sendChangedNumber(new SendingChangedNumberBody(userInfo.id, number, address, message , preferenceManager.getServerToken() , number))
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

    private void spitNotification(Context context, String message) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "default");
        builder.setSmallIcon(R.mipmap.ic_launcher);
        builder.setContentTitle(context.getString(R.string.app_name));
        builder.setContentText(message);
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
