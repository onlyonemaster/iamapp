package mms5.onepagebook.com.onlyonesms.service;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.provider.Telephony;
import android.text.TextUtils;
import android.util.Log;


import androidx.annotation.Nullable;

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
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.Reservation;
import mms5.onepagebook.com.onlyonesms.model.Task;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.receiver.AlarmReceiver;
import mms5.onepagebook.com.onlyonesms.util.Settings;
import mms5.onepagebook.com.onlyonesms.util.Transaction;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class TaskHandlerService extends Service implements Constants {
    private static final String EXTRA_IDX = "mms5.onepagebook.com.onlyonesms.service.extra.idx";
    private static final long MAYBE_SENDING_DURATION = 25 * 60 * 1000L;
    //private static final long MAYBE_SENDING_DURATION = 1 * 1 * 100L;

    private static int RETRY_COUNT = 0;

    private static final int FOREGROUND_NOTIFICATION_ID = 14;
    private static final int START_HOUR = 8;

    private Transaction mSendTransaction;
    private Settings mSettings;
    private Realm mRealm = null;

    private Context m_context;

    private static volatile TaskHandlerService instance;

    private boolean isSendMMS = false;

    private ArrayList<String> m_arrMMS = new ArrayList<>();

    public TaskHandlerService() {

    }

    public static synchronized TaskHandlerService getInstance(Context context) {
        if (instance == null) {
            instance = new TaskHandlerService(context);
        }
        return instance;
    }

    public TaskHandlerService(Context context) {
        mRealm = Realm.getDefaultInstance();
        m_context = context;
    }

    public static void startWork(Context context, String idx) {
        RealmManager.writeLog("[TaskHandlerService], startWork");

        Intent intent = new Intent(context, TaskHandlerService.class);
        intent.putExtra(TaskHandlerService.EXTRA_IDX, idx);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Log.e("TaskHandlerService", "startHandlerService");
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    public void stopWork(Context context) {
        RealmManager.writeLog("[TaskHandlerService], stopWork");
//        context.stopService(new Intent(context, TaskHandlerService.class));
        RealmManager.writeLog("[TaskHandlerService], stopWork - count = " + m_arrMMS.size());
        Log.e("Send Message Size :: ", "" + m_arrMMS.size());
        if (m_arrMMS.size() > 0) {
            m_arrMMS.remove(0);
        } else {
            isSendMMS = false;
            return;
        }

        if (m_arrMMS.size() > 0) {
            prepareSending(m_arrMMS.get(0));
        } else {
            isSendMMS = false;
            return;
        }
    }

    private static PendingIntent makeMainIntent(Context context) {
        Intent intent = new Intent(context, LogInActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT);
    }


    public void destroy() {
        if (mRealm != null && !mRealm.isClosed()) {
            mRealm.close();
        }
    }


    public void onStartCommand(String idx) {
        RealmManager.writeLog("[TaskHandlerService], startWork");

//        if (!PreferenceManager.getInstance(context).getIsTaskRunning()) {
//            Intent intent = new Intent(context, TaskHandlerService.class);
//            intent.putExtra(TaskHandlerService.EXTRA_IDX, idx);
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                Log.e("TaskHandlerService", "startHandlerService");
//                context.startForegroundService(intent);
//            } else {
//                context.startService(intent);
//            }
//            return;
//        }

        RealmManager.writeLog("[TaskHandlerService], onStartCommand, idx: " + idx);
        Log.e("Send Message :: ", idx);
        m_arrMMS.add(idx);
        if (!isSendMMS) {
            sendMMS();
        }
    }

    private void sendMMS() {
        isSendMMS = true;
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        prepareSending(m_arrMMS.get(0));
    }

    private void prepareSending(final String idx) {
//        mSettings = Settings.get(m_context, true);
        mSettings = Settings.get(m_context);
        com.klinker.android.send_message.Settings sendSettings = new com.klinker.android.send_message.Settings();
        /*sendSettings.setMmsc(mSettings.getMmsc());
        sendSettings.setProxy(mSettings.getMmsProxy());
        sendSettings.setPort(mSettings.getMmsPort());*/
        sendSettings.setUseSystemSending(true);
        mSendTransaction = new Transaction(m_context, sendSettings);

//        new WorkingThread(idx).start();
        ApnUtils.initDefaultApns(m_context, new ApnUtils.OnApnFinishedListener() {
            @Override
            public void onFinished() {
                mSettings = Settings.get(m_context, true);
                com.klinker.android.send_message.Settings sendSettings = new com.klinker.android.send_message.Settings();
                /*sendSettings.setMmsc(mSettings.getMmsc());
                sendSettings.setProxy(mSettings.getMmsProxy());
                sendSettings.setPort(mSettings.getMmsPort());*/
                sendSettings.setUseSystemSending(true);

                mSendTransaction = new Transaction(m_context, sendSettings);

                new WorkingThread(idx).start();
            }
        });
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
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
                String phoneNumber = Utils.getPhoneNumber(m_context);

                Task response = RetrofitManager.retrofit(m_context)
                        .create(Client.class)
                        .getTasks(new GettingTaskBody(Utils.getPhoneNumber(m_context), mIdx, userInfo.id , preferenceManager.getServerToken(), preferenceManager.getUseId(), preferenceManager.getUserPass(), phoneNumber))
                        .execute()
                        .body();

                if (response != null) {
                    handleTask(response);
                }
            } catch (IOException e) {
                e.printStackTrace();
                RealmManager.writeLog("[TaskHandlerService] run()1 exception " + e.getMessage());
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                RealmManager.writeLog("[TaskHandlerService] run()2 exception " + e.getMessage());
                e.printStackTrace();
            }

            removeSentMessage(m_context, Telephony.Mms.Sent.CONTENT_URI);
            removeSentMessage(m_context, Telephony.Mms.Outbox.CONTENT_URI);
            removeSentMessage(m_context, Telephony.Mms.Inbox.CONTENT_URI);


            stopWork(m_context);
        }

        private void handleTask(Task task) {
            if (TextUtils.isEmpty(task.reqid)) {
                RealmManager.writeLog("[TaskHandlerService] handleTask() isEmpty");
                return;
            }

            Context context = m_context;
            Intent my_intent = new Intent(context, AlarmReceiver.class);
            AlarmManager alarm_manager = (AlarmManager) m_context.getSystemService(ALARM_SERVICE);

            PendingIntent pendingIntent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
                pendingIntent = PendingIntent.getBroadcast(getApplicationContext(), 0, my_intent, PendingIntent.FLAG_IMMUTABLE);
            }else {
                pendingIntent = PendingIntent.getBroadcast(getApplicationContext(), 0, my_intent, PendingIntent.FLAG_UPDATE_CURRENT);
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
            Bitmap[] images = task.imageBitmaps(m_context);

            RealmManager.addReservations(realm, task);

            RealmResults<Reservation> reservations = RealmManager.loadReservations(realm);
            RealmManager.writeLog("[TaskHandlerService] reservations size() " + reservations.size());
            for (int i = 0; i < reservations.size(); i++) {
                Reservation reservation = reservations.get(i);
                if (reservation != null) {
                    try {
                        sendMessage(realm, reservation, images);
                        RealmManager.writeLog("[TaskHandlerService] sendMessage() " + i);
                        Log.e("Send Msg", "Send Phone Number -  " + reservation.getPhoneNumber());
                    } catch (Exception ignored) {
                        Log.e("Send Msg", "Send Error Phone Number -  " + reservation.getPhoneNumber());
                        RealmManager.updateReservationState(realm, reservation, false);
                        RealmManager.writeLog("[TaskHandlerService] handleTask()1 exception " + ignored.getMessage());
                    }

                    //sendStatus(reservation);
                    boolean flag = false;
                    /*if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT &&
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
                            RealmManager.writeLog("[TaskHandlerService] handleTask()2 exception " + e.getMessage());
                        }
                    }
                }
            }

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
            RealmManager.writeLog("[TaskHandlerService] completeFailTask ");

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
            RealmManager.writeLog("[TaskHandlerService] completeTask ");

            PreferenceManager preferenceManager = PreferenceManager.getInstance(m_context);

            String errorList = notSentNumbers.size() > 0 ? notSentNumbers.toString() : "";
            errorList = errorList.replace("[", "");
            errorList = errorList.replace("]", "");
            String phoneNumber = Utils.getPhoneNumber(m_context);
            try {
                DefaultResult response = RetrofitManager.retrofit(m_context)
                        .create(Client.class)
                        .reportSendingResult(new ReportSendingResultBody(reqId, errorList , preferenceManager.getServerToken(), preferenceManager.getUseId(), preferenceManager.getUserPass() , phoneNumber))
                        .execute()
                        .body();
                if (response != null) {
                    RealmManager.deleteReservations(realm);

                    BusManager.getInstance().post(MainActivity.Refresh.newInstance());
                }
            } catch (IOException e) {
                e.printStackTrace();
                RealmManager.writeLog("[TaskHandlerService] completeTask() e - " + e.getMessage());
            }
        }

        private void sendMessage(Realm realm, Reservation reservation, Bitmap[] images) {
            /**
            int currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            if (START_HOUR <= currentHour && currentHour < reservation.getExpiredTime()) {
                /*if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT &&
                        !Telephony.Sms.getDefaultSmsPackage(m_context).equals(m_context.getPackageName())) {
                    RealmManager.updateReservationState(realm, reservation, false);
                    return;
                }

            } else {
                RealmManager.writeLog("[TaskHandlerService] sendMessage() - fail" + reservation.getPhoneNumber());
                RealmManager.updateReservationState(realm, reservation, false);
            }
             **/
            Message msg = new Message();
            if (images.length > 0) {
                msg.setImages(images);
            }
            msg.setSubject(StringEscapeUtils.unescapeHtml4(reservation.getTitle()).replace("\\", ""));
            msg.setText(StringEscapeUtils.unescapeHtml4(reservation.getBody()).replace("\\", ""));
            msg.setAddress(reservation.getPhoneNumber());
            msg.setSave(true);

            long send_id = android.os.Process.getThreadPriority(android.os.Process.myTid());
            mSendTransaction.sendNewMessage(msg, send_id);
            RealmManager.writeLog("[TaskHandlerService] sendMessage() - onSuccess" + reservation.getPhoneNumber());
            Log.e("TaskHandlerService", "sendMsgNew");
            RealmManager.updateReservationState(realm, reservation, true);
        }

        private void sendStatus(Reservation reservation) {
            if (!TextUtils.isEmpty(reservation.getIdx())) {
                try {

                    PreferenceManager preferenceManager = PreferenceManager.getInstance(m_context);
                    String myPhoneNumber = Utils.getPhoneNumber(m_context);
                    RetrofitManager.retrofit(m_context).create(Client.class)
                            .sendSendingStatus(new SendingStatusBody(m_context,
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
                                    RealmManager.writeLog("[TaskHandlerService] sendStatus() - onSuccess");
                                }

                                @Override
                                public void onFail(int error, String msg) {
                                    RealmManager.writeLog("[TaskHandlerService] sendStatus() - onFail : " + msg + "[" + error + "]");
                                }

                                @Override
                                public void onTokenError() {
                                }
                            });
                } catch (Exception ignored) {
                }
            }
        }

        private void sendStatusEnd(final String idx,
                                   final String sendNumber,
                                   final String phoneNumber,
                                   final String isSent,
                                   final String endTime) {
            try {

                PreferenceManager preferenceManager = PreferenceManager.getInstance(m_context);
                String myPhoneNumber = Utils.getPhoneNumber(m_context);
                RetrofitManager.retrofit(m_context).create(Client.class)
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
                                RealmManager.writeLog("[TaskHandlerService] sendStatus() - onSuccess");
                                Log.e("TaskHandlerService", "onSuccess");
                                if(!response.result.equals("0")) {
                                    new Handler().postDelayed(new Runnable() {
                                        public void run() {
                                            if(RETRY_COUNT < 13) {
                                                RETRY_COUNT++;
                                                sendStatusEndRetry(idx, sendNumber, phoneNumber, isSent, endTime);
                                            } else {
                                                RETRY_COUNT = 0;
                                            }
                                        }
                                    }, 300000);
                                } else {
                                    RETRY_COUNT = 0;
                                }
                            }

                            @Override
                            public void onFail(int error, String msg) {
                                RealmManager.writeLog("[TaskHandlerService] sendStatus() - onFail : " + msg + "[" + error + "]");
                                Log.e("TaskHandlerService", "onFail" + msg);
                                new Handler().postDelayed(new Runnable() {
                                    public void run() {
                                        if(RETRY_COUNT < 13) {
                                            RETRY_COUNT++;
                                            sendStatusEndRetry(idx, sendNumber, phoneNumber, isSent, endTime);
                                        } else {
                                            RETRY_COUNT = 0;
                                        }
                                    }
                                }, 300000);

                            }
                            @Override
                            public void onTokenError() {
                            }
                        });
            } catch (Exception ignored) {
                new Handler().postDelayed(new Runnable() {
                    public void run() {
                        if(RETRY_COUNT < 13) {
                            RETRY_COUNT++;
                            sendStatusEndRetry(idx, sendNumber, phoneNumber, isSent, endTime);
                        } else {
                            RETRY_COUNT = 0;
                        }
                    }
                }, 300000);
            }
        }

        private void sendStatusEndRetry(final String idx,
                                   final String sendNumber,
                                   final String phoneNumber,
                                   final String isSent,
                                   final String endTime) {
            try {

                PreferenceManager preferenceManager = PreferenceManager.getInstance(m_context);
                String myPhoneNumber = Utils.getPhoneNumber(m_context);
                RetrofitManager.retrofit(m_context).create(Client.class)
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
                                RealmManager.writeLog("[TaskHandlerService] sendStatus() - onSuccess");
                                Log.e("TaskHandlerService", "onSuccess");

                                if(!response.result.equals("0")) {
                                    new Handler().postDelayed(new Runnable() {
                                        public void run() {
                                            if(RETRY_COUNT < 13) {
                                                RETRY_COUNT++;
                                                sendStatusEnd(idx, sendNumber, phoneNumber, isSent, endTime);
                                            } else {
                                                RETRY_COUNT = 0;
                                            }
                                        }
                                    }, 300000);
                                } else {
                                    RETRY_COUNT = 0;
                                }
                            }

                            @Override
                            public void onFail(int error, String msg) {
                                RealmManager.writeLog("[TaskHandlerService] sendStatus() - onFail : " + msg + "[" + error + "]");
                                Log.e("TaskHandlerService", "onFail" + msg);
                                new Handler().postDelayed(new Runnable() {
                                    public void run() {
                                        if(RETRY_COUNT < 13) {
                                            RETRY_COUNT++;
                                            sendStatusEnd(idx, sendNumber, phoneNumber, isSent, endTime);
                                        } else {
                                            RETRY_COUNT = 0;
                                        }
                                    }
                                }, 300000);
                            }

                            @Override
                            public void onTokenError() {
                            }
                        });
            } catch (Exception ignored) {
                new Handler().postDelayed(new Runnable() {
                    public void run() {
                        if(RETRY_COUNT < 13) {
                            RETRY_COUNT++;
                            sendStatusEnd(idx, sendNumber, phoneNumber, isSent, endTime);
                        } else {
                            RETRY_COUNT = 0;
                        }
                    }
                }, 300000);
            }
        }

        private void removeSentMessage(Context context, Uri uri) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT /*&&
                    Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName())*/) {
                ArrayList<String> ids = new ArrayList<>();
                Cursor cursor = context.getContentResolver().query(uri, null, null, null, null);
                if (cursor != null) {
                    if (cursor.moveToFirst()) {
                        do {
                            int idIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns._ID);
                            int id = cursor.getInt(idIdx);
                            int dateIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns.DATE);
                            long date = cursor.getLong(dateIdx) * 1000;
                            long time = Calendar.getInstance().getTimeInMillis() - date;

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                int creatorIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns.CREATOR);
                                String creator = cursor.getString(creatorIdx);
                                if (TextUtils.isEmpty(creator)) {
                                    if (MAYBE_SENDING_DURATION > time) {
                                        ids.add(String.valueOf(id));
                                    }
                                } else {
                                    if (context.getPackageName().equals(creator)) {
                                        ids.add(String.valueOf(id));
                                    }
                                }
                            } else {
                                if (MAYBE_SENDING_DURATION > time) {
                                    ids.add(String.valueOf(id));
                                }
                            }
                        } while (cursor.moveToNext());
                    }
                    cursor.close();
                }

                for (int i = 0; i < ids.size(); i++) {
                    Uri uriForDeleting = Uri.withAppendedPath(uri, ids.get(i));
                    context.getContentResolver().delete(uriForDeleting, null, null);
                }
            }
        }
    }
}
