package mms5.onepagebook.com.onlyonesms.service;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import mms5.onepagebook.com.onlyonesms.LogInActivity;
import mms5.onepagebook.com.onlyonesms.R;
import mms5.onepagebook.com.onlyonesms.db.entity.CallMsg;
import mms5.onepagebook.com.onlyonesms.receiver.InServiceReceiver;
import mms5.onepagebook.com.onlyonesms.receiver.OnePageSmsReceiver;
import mms5.onepagebook.com.onlyonesms.util.Settings;
import mms5.onepagebook.com.onlyonesms.util.Transaction;

public class SMSDetectService extends Service{

    private OnePageSmsReceiver onePageSmsReceiver;
    private static final String SMS_RECEIVED = "android.provider.Telephony.SMS_RECEIVED";
    private static final String RECEIVE_NEW_MESSAGE = "android.provider.Telephony.WAP_PUSH_RECEIVED";
    private static final int NOTF_ID = 1;
    private Notification.Builder builder;
    private final int HANDLER_SEND = 301;
    private Settings mSettings;
    private Transaction mSendTransaction;
    private CallMsg mMsgForSending;
    private String mSndNumber;
    private String mWhich;

    private InServiceReceiver inServiceReceiver;


    public SMSDetectService() {
    }

    @Override
    public IBinder onBind(Intent intent) {
        // TODO: Return the communication channel to the service.
        throw new UnsupportedOperationException("Not yet implemented");
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("CHECK", "dsfsdfsdfs여기어니?1");
        onePageSmsReceiver = new OnePageSmsReceiver();
        IntentFilter filterRefreshUpdate = new IntentFilter();
        filterRefreshUpdate.addAction(SMS_RECEIVED);
        filterRefreshUpdate.addAction(RECEIVE_NEW_MESSAGE);
        registerReceiver(onePageSmsReceiver, filterRefreshUpdate);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        StartSMSDetectService();

        inServiceReceiver = new InServiceReceiver();
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.PHONE_STATE");
        registerReceiver(inServiceReceiver, filter);
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        unregisterReceiver(onePageSmsReceiver);
        unregisterReceiver(inServiceReceiver);

    }

    public void InitNotificationBuilder() {

        builder = new Notification.Builder(this);
        builder.setSmallIcon(R.mipmap.ic_launcher);
        builder.setContentText("백그라운드에서 IAM이 실행중입니다.");
        builder.setSubText("이 알림을 닫으면 정상 작동되지 않습니다.");
        builder.setGroup("ONlY_ONE_SMS");
        builder.setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, LogInActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_ONE_SHOT));

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel notificationChannel = new NotificationChannel("Chanel_Id",
                    "FruitsCode", NotificationManager.IMPORTANCE_HIGH);
            notificationChannel.enableLights(true);
            notificationChannel.setLightColor(Color.WHITE);
            notificationChannel.setShowBadge(false);
            NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            notificationManager.createNotificationChannel(notificationChannel);
            builder.setChannelId(notificationChannel.getId());
        }
    }


    @SuppressLint("ForegroundServiceType")
    public void StartSMSDetectService() {
        InitNotificationBuilder();

        if (Build.VERSION.SDK_INT >= 34) {
            try {
                startForeground(
                        NOTF_ID,
                        builder.build(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING);

            }catch (Exception e) {
            }
        } else {
            startForeground(
                    NOTF_ID,
                    builder.build());
        }

        Handler handler = new Handler();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                notificationManager.cancel(NOTF_ID);
            }
        },500);

    }

}
