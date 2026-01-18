package mms5.onepagebook.com.onlyonesms.service;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.database.Cursor;
import android.database.sqlite.SqliteWrapper;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Telephony;
import android.text.TextUtils;
import android.util.Log;


import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.klinker.android.send_message.ApnUtils;
import com.klinker.android.send_message.Message;

import org.apache.commons.text.StringEscapeUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;

import io.realm.Realm;
import io.realm.RealmResults;
import mms5.onepagebook.com.onlyonesms.LogInActivity;
import mms5.onepagebook.com.onlyonesms.MainActivity;
import mms5.onepagebook.com.onlyonesms.R;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.GettingTaskBody;
import mms5.onepagebook.com.onlyonesms.api.body.ReportSendingResultBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingStatusBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingStatusBodyEnd;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.manager.BusManager;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.PushManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.Reservation;
import mms5.onepagebook.com.onlyonesms.model.Task;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.receiver.AlarmReceiver;
import mms5.onepagebook.com.onlyonesms.receiver.InServiceReceiver;
import mms5.onepagebook.com.onlyonesms.util.Settings;
import mms5.onepagebook.com.onlyonesms.util.Transaction;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class UndeadService extends Service implements Constants {

    public static Intent serviceIntent = null;

    private static final String EXTRA_IDX = "mms5.onepagebook.com.onlyonesms.service.extra.idx";
    private static final long MAYBE_SENDING_DURATION = 1 * 60 * 1000L;

    private static final int FOREGROUND_NOTIFICATION_ID = 14;
    private static final int START_HOUR = 8;

    private Transaction mSendTransaction;
    private Settings mSettings;
    private Realm mRealm = null;

    private Context m_context;

    private com.klinker.android.send_message.Transaction yuchanTransaction;

    public UndeadService() {
    }

    public static void startWork(Context context, String idx) {
        RealmManager.writeLog("Service, startWork");

        Intent intent = new Intent(context, UndeadService.class);
        intent.putExtra(UndeadService.EXTRA_IDX, idx);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    public static void stopWork(Context context) {
        RealmManager.writeLog("Service, stopWork");
        context.stopService(new Intent(context, UndeadService.class));
    }

    private static PendingIntent makeMainIntent(Context context) {
        Intent intent = new Intent(context, LogInActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);

        PendingIntent pendingIntent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        } else {
            pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT);
        }
        return pendingIntent;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        serviceIntent = intent;
        initializeNotification();
        if (intent != null) {
            String idx = intent.getStringExtra(EXTRA_IDX);
            RealmManager.writeLog("Service, onStartCommand, idx: " + idx);
            prepareSending(idx);
        }

        return START_STICKY;
    }

    @SuppressLint("ForegroundServiceType")
    public void initializeNotification() {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "1");
        builder.setSmallIcon(R.mipmap.ic_launcher);
        NotificationCompat.BigTextStyle style = new NotificationCompat.BigTextStyle();
        style.bigText("설정을 보려면 누르세요.");
        style.setBigContentTitle(null);
        style.setSummaryText("서비스 동작중");
        builder.setContentText(null);
        builder.setContentTitle(null);
        builder.setOngoing(true);
        builder.setStyle(style);
        builder.setWhen(0);
        builder.setGroup("ONlY_ONE_SMS");
        builder.setShowWhen(false);
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);
        } else {
            pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_UPDATE_CURRENT);
        }

        builder.setContentIntent(pendingIntent);
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channelService = new NotificationChannel("1",
                    "undead_service",
                    NotificationManager.IMPORTANCE_NONE);
            channelService.setShowBadge(false);
            manager.createNotificationChannel(channelService);


        }
        Notification notification = builder.build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                    1,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(
                    1,
                    notification);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        makeForeground();
        mRealm = Realm.getDefaultInstance();
        m_context = getApplicationContext();


    }

    @Override
    public void onDestroy() {
        super.onDestroy();
//        final Calendar calendar = Calendar.getInstance();
//        calendar.setTimeInMillis(System.currentTimeMillis());
//        calendar.add(Calendar.SECOND, 3);
//        Intent intent = new Intent(this, AlarmReceiver.class);
//        PendingIntent sender = PendingIntent.getBroadcast(this, 0,intent,0);
//        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
//        alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), sender);

        if (mRealm != null && !mRealm.isClosed()) {
            mRealm.close();
        }
        PreferenceManager.getInstance(getApplicationContext()).setIsTaskRunning(false);
        stopForeground(true);
    }

    @SuppressLint("ForegroundServiceType")
    private void makeForeground() {
        String msg = getString(R.string.msg_processing_sending_mms);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification notification = new NotificationCompat.Builder(getApplicationContext(), PushManager.CHANNEL_SERVICE_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentIntent(makeMainIntent(this))
                    .setPriority(NotificationCompat.PRIORITY_MIN)
                    .setAutoCancel(false)
                    .setContentTitle(getString(R.string.app_name))
                    .setContentText(msg)
                    .build();

            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(
                        FOREGROUND_NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(
                        FOREGROUND_NOTIFICATION_ID,
                        notification);
            }
        } else {
            Notification notification = new NotificationCompat.Builder(getApplicationContext())
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentIntent(makeMainIntent(this))
                    .setPriority(NotificationCompat.PRIORITY_MIN)
                    .setAutoCancel(false)
                    .setContentTitle(getString(R.string.app_name))
                    .setContentText(msg)
                    .build();

            startForeground(
                    FOREGROUND_NOTIFICATION_ID,
                    notification);
        }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
//        final Calendar calendar = Calendar.getInstance();
//        calendar.setTimeInMillis(System.currentTimeMillis());
//        calendar.add(Calendar.SECOND, 3);
//        Intent intent = new Intent(this, AlarmReceiver.class);
//        PendingIntent sender = PendingIntent.getBroadcast(this, 0,intent,0);
//        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
//        alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), sender);
    }

    private void prepareSending(final String idx) {

        mSettings = Settings.get(getApplicationContext());
        com.klinker.android.send_message.Settings sendSettings = new com.klinker.android.send_message.Settings();
        sendSettings.setMmsc(mSettings.getMmsc());
        sendSettings.setProxy(mSettings.getMmsProxy());
        sendSettings.setPort(mSettings.getMmsPort());
        sendSettings.setUseSystemSending(true);
        mSendTransaction = new Transaction(getApplicationContext(), sendSettings);
        //yuchanTransaction=new com.klinker.android.send_message.Transaction(getApplicationContext(),sendSettings);
        ApnUtils.initDefaultApns(getApplicationContext(), new ApnUtils.OnApnFinishedListener() {
            @Override
            public void onFinished() {
                mSettings = Settings.get(getApplicationContext(), true);
                com.klinker.android.send_message.Settings sendSettings = new com.klinker.android.send_message.Settings();
                sendSettings.setMmsc(mSettings.getMmsc());
                sendSettings.setProxy(mSettings.getMmsProxy());
                sendSettings.setPort(mSettings.getMmsPort());
                RealmManager.writeLog("[UndeadService] start working thread");
                sendSettings.setUseSystemSending(true);
                mSendTransaction = new Transaction(getApplicationContext(), sendSettings);
                //yuchanTransaction=new com.klinker.android.send_message.Transaction(getApplicationContext(),sendSettings);

                new WorkingThread(idx).start();
            }
        });
    }

    class WorkingThread extends Thread {
        private String mIdx;

        WorkingThread(String idx) {
            mIdx = idx;
        }

        @Override
        public void run() {
            try {
                PreferenceManager preferenceManager = PreferenceManager.getInstance(m_context);
                String userJson = preferenceManager.getUseJson();
                UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);

                String userId;
                if (userInfo == null || userInfo.id == null) {
                    userId = "";
                } else {
                    userId = userInfo.id;
                }

                String phoneNumber = Utils.getPhoneNumber(m_context);
                Task response = RetrofitManager.retrofit(getApplicationContext())
                        .create(Client.class)
                        .getTasks(new GettingTaskBody(Utils.getPhoneNumber(getApplicationContext()), mIdx, userId, preferenceManager.getServerToken(), preferenceManager.getUseId(), preferenceManager.getUserPass(), phoneNumber))
                        .execute()
                        .body();

                if (response != null) {
                    Log.d("CHECK", "값확인"+ response);
                    Log.d("CHECK", "값확인"+ response);
                    RealmManager.writeLog("[UndeadService] receive response");
                    handleTask(response);
                }
            } catch (IOException e) {
                e.printStackTrace();
                RealmManager.writeLog("[UndeadService] run()1 exception " + e.getMessage());
            }

            try {
                Thread.sleep(MAYBE_SENDING_DURATION);
            } catch (InterruptedException e) {
                RealmManager.writeLog("[UndeadService] run()2 exception " + e.getMessage());
                e.printStackTrace();
            }

            removeSentMessage(getApplicationContext(), Telephony.Mms.Sent.CONTENT_URI);
            removeSentMessage(getApplicationContext(), Telephony.Mms.Outbox.CONTENT_URI);
            removeSentMessage(getApplicationContext(), Telephony.Mms.Inbox.CONTENT_URI);

            stopWork(getApplicationContext());
        }

        private void handleTask(Task task) {
            RealmManager.writeLog("[UndeadService] handleTask");
            if (TextUtils.isEmpty(task.reqid)) {
                RealmManager.writeLog("[UndeadService] handleTask() isEmpty");
                return;
            }

            Context context = getApplicationContext();
            Intent my_intent = new Intent(context, AlarmReceiver.class);
            AlarmManager alarm_manager = (AlarmManager) getSystemService(ALARM_SERVICE);

            PendingIntent pendingIntent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                pendingIntent = PendingIntent.getBroadcast(context, 0, my_intent, PendingIntent.FLAG_IMMUTABLE);
            } else {
                pendingIntent = PendingIntent.getBroadcast(context, 0, my_intent, PendingIntent.FLAG_UPDATE_CURRENT);
            }


            // 알람셋팅
            alarm_manager.set(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 3600000,
                    pendingIntent);

            StringBuffer sbIdx = new StringBuffer();
            StringBuffer sbSendNumber = new StringBuffer();
            StringBuffer sbPhoneNumber = new StringBuffer();
            StringBuffer sbIsSent = new StringBuffer();
            StringBuffer sbEndTime = new StringBuffer();

            Realm realm = Realm.getDefaultInstance();
            completeFailTask(realm);
            Bitmap[] images = task.imageBitmaps(getApplicationContext());

            RealmManager.addReservations(realm, task);

            RealmResults<Reservation> reservations = RealmManager.loadReservations(realm);
            for (int i = 0; i < reservations.size(); i++) {
                Reservation reservation = reservations.get(i);
                if (reservation != null) {
                    try {
                        sendMessage(realm, reservation, images);
                        RealmManager.writeLog("[UndeadService] sendMessage() " + i);
                    } catch (Exception ignored) {
                        RealmManager.updateReservationState(realm, reservation, false);
                        RealmManager.writeLog("[UndeadService] handleTask()1 exception " + ignored.getMessage());
                    }

                    //sendStatus(reservation);
                    boolean flag = false;
                    /*if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT &&
                            !Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName())) {
                        flag = true;
                    }*/

                    String sendNum = Utils.getPhoneNumber(context);

                    if (i == 0) {
                        sbIdx.append(reservation.getIdx());
                        sbPhoneNumber.append(reservation.getPhoneNumber());
                        sbSendNumber.append(sendNum);
                        sbEndTime.append(Utils.getDateStr());

                        if (reservation.isSent()) {
                            sbIsSent.append("0");
                        } else {
                            if (flag) {
                                sbIsSent.append("-1");
                            } else {
                                sbIsSent.append("1");
                            }
                        }
                    } else {
                        sbIdx.append(",").append(reservation.getIdx());
                        sbPhoneNumber.append(",").append(reservation.getPhoneNumber());
                        sbSendNumber.append(",").append(sendNum);
                        sbEndTime.append(",").append(Utils.getDateStr());

                        if (reservation.isSent()) {
                            sbIsSent.append(",").append("0");
                        } else {
                            if (flag) {
                                sbIsSent.append(",").append("-1");
                            } else {
                                sbIsSent.append(",").append("1");
                            }
                        }
                    }

                    Utils.PutSharedPreference(context, PREF_IDX, sbIdx.toString());
                    Utils.PutSharedPreference(context, PREF_PN, sbPhoneNumber.toString());
                    Utils.PutSharedPreference(context, PREF_SN, sbSendNumber.toString());
                    Utils.PutSharedPreference(context, PREF_ET, sbEndTime.toString());
                    Utils.PutSharedPreference(context, PREF_SENT, sbIsSent.toString());

                    if (reservation.getDelay() > 0) {
                        try {
                            Thread.sleep(reservation.getDelay());
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                            RealmManager.writeLog("[UndeadService] handleTask()2 exception " + e.getMessage());
                        }
                    }
                }
            }
            RealmManager.writeLog("[UndeadService] send status end");
            sendStatusEnd(sbIdx.toString(),
                    sbSendNumber.toString(),
                    sbPhoneNumber.toString(),
                    sbIsSent.toString(),
                    sbEndTime.toString());

            Utils.PutSharedPreference(context, PREF_IDX, "");
            Utils.PutSharedPreference(context, PREF_PN, "");
            Utils.PutSharedPreference(context, PREF_SN, "");
            Utils.PutSharedPreference(context, PREF_ET, "");
            Utils.PutSharedPreference(context, PREF_SENT, "");

            for (Bitmap image : images) {
                if (!image.isRecycled()) {
                    image.recycle();
                }
            }

            RealmResults<Reservation> not = RealmManager.loadNotSentReservations(realm, task.reqid);
            ArrayList<String> errorList = new ArrayList<>();
            for (int i = 0; i < not.size(); i++) {
                errorList.add(not.get(i).getPhoneNumber());
            }

            completeTask(realm, task.reqid, errorList);

            realm.close();
        }

        private void completeFailTask(Realm realm) {
            HashMap<String, ArrayList<String>> errorListMap = notSentReservations(realm);
            for (String reqId : errorListMap.keySet()) {
                ArrayList<String> errorList = errorListMap.get(reqId);
                if (errorList != null) {
                    completeTask(realm, reqId, errorList);
                }
            }

            RealmManager.deleteReservations(realm);
        }

        private HashMap<String, ArrayList<String>> notSentReservations(Realm realm) {
            HashMap<String, ArrayList<String>> map = new HashMap<>();
            RealmResults<Reservation> not = RealmManager.loadNotSentReservations(realm);
            for (int i = 0; i < not.size(); i++) {
                Reservation reservation = not.get(i);
                if (reservation != null) {
                    ArrayList<String> list = new ArrayList<>();
                    if (map.get(reservation.getReqid()) != null) {
                        list = map.get(reservation.getReqid());
                    } else {
                        map.put(reservation.getReqid(), list);
                    }
                    list.add(reservation.getPhoneNumber());
                }
            }
            return map;
        }

        private void completeTask(Realm realm, final String reqId, ArrayList<String> notSentNumbers) {
            String errorList = notSentNumbers.size() > 0 ? notSentNumbers.toString() : "";
            errorList = errorList.replace("[", "");
            errorList = errorList.replace("]", "");
            try {

                PreferenceManager preferenceManager = PreferenceManager.getInstance(m_context);
                String phoneNumber = Utils.getPhoneNumber(m_context);
                DefaultResult response = RetrofitManager.retrofit(getApplicationContext())
                        .create(Client.class)
                        .reportSendingResult(new ReportSendingResultBody(reqId, errorList, preferenceManager.getServerToken(), preferenceManager.getUseId(), preferenceManager.getUserPass(), phoneNumber))
                        .execute()
                        .body();
                if (response != null) {
                    RealmManager.deleteReservations(realm);

                    BusManager.getInstance().post(MainActivity.Refresh.newInstance());
                }
            } catch (IOException e) {
                e.printStackTrace();
                RealmManager.writeLog("[UndeadService] completeTask() - " + e.getMessage());
            }
        }

        private void sendMessage(Realm realm, Reservation reservation, Bitmap[] images) {
            /**
             int currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
             if (START_HOUR <= currentHour && currentHour < reservation.getExpiredTime()) {
             /*if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT &&
             !Telephony.Sms.getDefaultSmsPackage(getApplicationContext()).equals(getPackageName())) {
             RealmManager.updateReservationState(realm, reservation, false);
             return;
             }


             } else {
             RealmManager.writeLog("[UndeadService] sendMessage error!!! currentHour: " + currentHour
             + " START_HOUR:" + START_HOUR + " ExpireTime:" + reservation.getExpiredTime());
             RealmManager.updateReservationState(realm, reservation, false);
             }
             **/
            Message msg = new Message();
            if (images.length > 0) {
                msg.setImages(images);
                Log.e("yuchan_log", "sendMessage: have Img");
            } else {
                Log.e("yuchan_log", "sendMessage: not Img");
            }
            msg.setSubject(StringEscapeUtils.unescapeHtml4(reservation.getTitle()).replace("\\", ""));
            msg.setText(StringEscapeUtils.unescapeHtml4(reservation.getBody()).replace("\\", ""));
            msg.setAddress(reservation.getPhoneNumber());
            msg.setSave(true);

                /* RealmManager.writeLog("[UndeadService] sendMessage!!! text:" + msg.getText() + " address: "
                        + msg.getAddresses()[0] + " subject: " + msg.getSubject()); */

            long send_id = android.os.Process.getThreadPriority(android.os.Process.myTid());

            mSendTransaction.sendNewMessage(msg, send_id);
            RealmManager.updateReservationState(realm, reservation, true);
        }

        private void sendStatus(Reservation reservation) {
            if (!TextUtils.isEmpty(reservation.getIdx())) {
                try {

                    PreferenceManager preferenceManager = PreferenceManager.getInstance(m_context);
                    String myPhoneNumber = Utils.getPhoneNumber(m_context);
                    RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                            .sendSendingStatus(new SendingStatusBody(getApplicationContext(),
                                    reservation.getIdx(),
                                    reservation.getPhoneNumber(),
                                    reservation.isSent(),
                                    preferenceManager.getServerToken(),
                                    preferenceManager.getUseId(),
                                    preferenceManager.getUserPass(),
                                    myPhoneNumber))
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
                } catch (Exception ignored) {
                }
            }
        }

        private void sendStatusEnd(String idx,
                                   String sendNumber,
                                   String phoneNumber,
                                   String isSent,
                                   String endTime) {
            try {

                PreferenceManager preferenceManager = PreferenceManager.getInstance(m_context);
                String myPhoneNumber = Utils.getPhoneNumber(m_context);
                RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                        .sendSendingStatusEnd(new SendingStatusBodyEnd(idx,
                                sendNumber,
                                phoneNumber,
                                isSent,
                                endTime,
                                preferenceManager.getServerToken(),
                                preferenceManager.getUseId(),
                                preferenceManager.getUserPass(),
                                myPhoneNumber))
                        .enqueue(new ApiCallback<DefaultResult>() {
                            @Override
                            public void onSuccess(DefaultResult response) {
                                RealmManager.writeLog("[UndeadService] sendStatus() - onSuccess");
                            }

                            @Override
                            public void onFail(int error, String msg) {
                                RealmManager.writeLog("[UndeadService] sendStatus() - onFail : " + msg + "[" + error + "]");
                            }

                            @Override
                            public void onTokenError() {
                            }
                        });
            } catch (Exception ignored) {
            }
        }

        private void removeSentMessage(final Context context, final Uri uri) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                final ArrayList<String> ids = new ArrayList<>();
                Cursor cursor = context.getContentResolver().query(uri, null, null, null, null);


                if (cursor != null) {
                    if (cursor.moveToFirst()) {
                        do {
                            int idIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns._ID);
                            int id = cursor.getInt(idIdx);
                            int dateIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns.DATE);
                            long date = cursor.getLong(dateIdx) * 1000;
                            long time = Calendar.getInstance().getTimeInMillis() - date;

                            if (MAYBE_SENDING_DURATION > time) {
                                ids.add(String.valueOf(id));
                            }
//                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
//                                int creatorIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns.CREATOR);
//                                String creator = cursor.getString(creatorIdx);
//                                if (TextUtils.isEmpty(creator)) {
//                                    if (MAYBE_SENDING_DURATION > time) {
//                                        ids.add(String.valueOf(id));
//                                    }
//                                } else {
//                                    if (context.getPackageName().equals(creator)) {
//                                        ids.add(String.valueOf(id));
//                                    }
//                                }
//                            } else {
//                                if (MAYBE_SENDING_DURATION > time) {
//                                    ids.add(String.valueOf(id));
//                                }
//                            }
                        } while (cursor.moveToNext());
                    }
                    cursor.close();
                }
                for (int i = 0; i < ids.size(); i++) {
                    final Handler handler = new Handler(Looper.getMainLooper());
                    final int finalI = i;
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            Uri uriForDeleting = Uri.withAppendedPath(uri, ids.get(finalI));
                            SqliteWrapper.delete(context, getContentResolver(), uriForDeleting, null, null);
                            context.getContentResolver().delete(uriForDeleting, null, null);
                        }
                    }, 100);

                }
            }
        }
    }
}
