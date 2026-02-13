package mms5.onepagebook.com.onlyonesms.service;

import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_ET;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_IDX;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_PN;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_SENT;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_SN;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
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

import com.google.gson.JsonSyntaxException;
import com.klinker.android.send_message.Message;

import org.apache.commons.text.StringEscapeUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;

import io.realm.Realm;
import io.realm.RealmResults;
import mms5.onepagebook.com.onlyonesms.MainActivity;
import mms5.onepagebook.com.onlyonesms.R;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CheckTaskBody;
import mms5.onepagebook.com.onlyonesms.api.body.GettingStatisticsBody;
import mms5.onepagebook.com.onlyonesms.api.body.GettingTaskBody;
import mms5.onepagebook.com.onlyonesms.api.body.ReportSendingResultBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingStatusBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingStatusBodyEnd;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.manager.BusManager;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.Reservation;
import mms5.onepagebook.com.onlyonesms.model.Statistics;
import mms5.onepagebook.com.onlyonesms.model.Task;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.receiver.AlarmReceiver;
import mms5.onepagebook.com.onlyonesms.util.Settings;
import mms5.onepagebook.com.onlyonesms.util.Transaction;
import mms5.onepagebook.com.onlyonesms.util.Utils;

/**
 * Push 방식 CheckTaskService (2026-02-10)
 * - FCM Push 받을 때만 실행 → 작업 완료 후 자동 종료
 * - 배터리 효율적: 평소 sleep, 필요할 때만 깨어남
 * - MessagingService에서 호출: startService(new Intent(...))
 */
public class CheckTaskService extends Service {
    private static final String TAG = "CheckTaskService";
    private static final long MINUTE = 60 * 1000L;
    private static final long MAYBE_SENDING_DURATION = 15 * 60 * 1000L;
    private static final long DELAY = 60L * 1000L;
    private static final String ERROR_CHANNEL_ID = "check_task_error";
    private static final int ERROR_NOTIFICATION_ID = 9002;

    private WorkingThread mWorker;
    private Context m_context;

    private Settings mSettings;
    private Transaction mSendTransaction;

    /**
     * MessagingService에서 호출하는 메소드
     * FCM Push 받으면 이 서비스 시작
     * Android 12+ 백그라운드 서비스 제한 대응: ForegroundService로 시작
     */
    public static void start(Context context) {
        try {
            Intent intent = new Intent(context, CheckTaskService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
            RealmManager.writeLog("[CheckTaskService] Service started by FCM Push (foreground=" + (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) + ")");
        } catch (Exception e) {
            RealmManager.writeLog("[CheckTaskService] Service start failed: " + e.getMessage());
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        m_context = getApplicationContext();
    }

    private static final int FOREGROUND_NOTIFICATION_ID = 9999;
    private static final String CHANNEL_ID = "check_task_service";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Foreground Service 알림 설정 (Android 8+에서 필수)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "메시지 처리", NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(false);
            channel.setDescription("메시지 확인 및 처리를 위한 서비스");
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }

            Notification notification = new Notification.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("메시지 처리 중")
                    .setContentText("메시지를 확인하고 있습니다.")
                    .setOngoing(true)
                    .build();

            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(FOREGROUND_NOTIFICATION_ID, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(FOREGROUND_NOTIFICATION_ID, notification);
            }
            RealmManager.writeLog("[CheckTaskService] Foreground service started with notification");
        }

        // 작업 시작
        if (mWorker != null) {
            try {
                mWorker.stopWorking();
                mWorker = null;
            } catch (Exception ignored) {
            }
        }

        mWorker = new WorkingThread();
        mWorker.start();

        // 작업 완료 후 자동 종료되므로 START_NOT_STICKY
        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (mWorker != null) {
            try {
                mWorker.stopWorking();
                mWorker = null;
            } catch (Exception ignored) {
            }
        }

        // Foreground 알림 제거
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            stopForeground(true);
        }

        RealmManager.writeLog("[CheckTaskService] Service destroyed");
    }

    class WorkingThread extends Thread {
        private boolean mIsRunning;

        WorkingThread() {
            mIsRunning = true;
        }

        void stopWorking() {
            mIsRunning = false;
        }

        @Override
        public void run() {
            final String phoneNumber = Utils.getPhoneNumber(getApplicationContext());
            int loopCount = 0;
            final int MAX_LOOPS = 10; // 무한루프 방지

            try {
                PreferenceManager preferenceManager = PreferenceManager.getInstance(m_context);

                // Statistics는 한 번만 조회
                Statistics statistics = RetrofitManager.retrofit(getApplicationContext())
                        .create(Client.class)
                        .getStatistics(new GettingStatisticsBody(phoneNumber, preferenceManager.getServerToken(), preferenceManager.getUseId(), preferenceManager.getUserPass(), phoneNumber))
                        .execute()
                        .body();

                if (statistics != null) {
                    while (mIsRunning && loopCount < MAX_LOOPS) {
                        loopCount++;
                        boolean hasTask = checkTask(phoneNumber, statistics.month);
                        if (!hasTask) {
                            RealmManager.writeLog("[CheckTaskService] No more tasks, loop=" + loopCount);
                            break;
                        }
                        RealmManager.writeLog("[CheckTaskService] Task processed, waiting for get_task... loop=" + loopCount);
                        // get_task.php가 result=0으로 업데이트하는 시간 대기 (WorkingThread1 비동기)
                        Thread.sleep(5000);
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            } catch (JsonSyntaxException e) {
                RealmManager.writeLog("[CheckTaskService] run() exception " + e.getMessage());
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            try {
                removeSentMessage(getApplicationContext());
            } catch (Exception ignored) {
            }

            try {
                Thread.sleep(DELAY);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            // 작업 완료 후 서비스 종료
            RealmManager.writeLog("[CheckTaskService] WorkingThread finished, loops=" + loopCount + ", stopping service");
            stopSelf();
        }


        /**
         * check_task.php 호출하여 처리할 작업이 있는지 확인
         * @return true: 작업이 있어서 처리함, false: 처리할 작업 없음
         */
        private boolean checkTask(String phoneNumber, int count) {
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

                String myPhoneNumber = Utils.getPhoneNumber(m_context);
                DefaultResult response = RetrofitManager.retrofit(getApplicationContext())
                        .create(Client.class)
                        .checkTasks(new CheckTaskBody(phoneNumber, String.valueOf(count), userId, preferenceManager.getServerToken(), preferenceManager.getUseId(), preferenceManager.getUserPass(), myPhoneNumber))
                        .execute()
                        .body();

                if (response != null) {
                    handleTask(response.result);
                    return DefaultResult.RESULT_1.equals(response.result);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
            return false;
        }

        private void handleTask(String result) {
            RealmManager.writeLog("[CheckTaskService] Result of GetTask: " + result);
            if (DefaultResult.RESULT_1.equals(result)) {
                prepareSending("");
            } else if (DefaultResult.RESULT_2.equals(result)) {
                PreferenceManager.getInstance(getApplicationContext()).setChangedNumber(true);
            } else if (DefaultResult.RESULT_3.equals(result)) {
                PreferenceManager.getInstance(getApplicationContext()).setChangedNumber(false);
            }
        }

        private void prepareSending(final String idx) {
            // *** 수정 (2026-01-12): ApnUtils 호출 제거, LG U+ 기본값 사용 ***
            // Android 13+에서 ApnUtils.initDefaultApns()가 시스템 APN을 읽지 못하는 문제 해결

            mSettings = Settings.get(getApplicationContext());
            com.klinker.android.send_message.Settings sendSettings = new com.klinker.android.send_message.Settings();

            // 기존 설정 로드
            String mmsc = mSettings.getMmsc();
            String proxy = mSettings.getMmsProxy();
            String port = mSettings.getMmsPort();

            // LG U+ 기본값 설정 (기존 설정이 없을 경우)
            if (mmsc == null || mmsc.isEmpty()) {
                mmsc = "http://omms.uplus.co.kr:9842";
                proxy = "upplus.uplus.co.kr";
                port = "9842";
                RealmManager.writeLog("[CheckTaskService] Using LG U+ default APN: " + mmsc);
            } else {
                RealmManager.writeLog("[CheckTaskService] Using existing APN: " + mmsc);
            }

            sendSettings.setMmsc(mmsc);
            sendSettings.setProxy(proxy);
            sendSettings.setPort(port);
            sendSettings.setUseSystemSending(true);

            mSendTransaction = new Transaction(getApplicationContext(), sendSettings);

            // ApnUtils 호출 없이 바로 WorkingThread 시작
            RealmManager.writeLog("[CheckTaskService] Starting WorkingThread1 (ApnUtils skipped)");
            new WorkingThread1(idx).start();
        }

        class WorkingThread1 extends Thread {
            private String mIdx;

            WorkingThread1(String idx) {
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

                Realm realm = null;
                Bitmap[] images = null;
                try {
                    realm = Realm.getDefaultInstance();
                    completeFailTask(realm);
                    images = task.imageBitmaps(getApplicationContext());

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

                    if (images != null) {
                        for (Bitmap image : images) {
                            if (!image.isRecycled()) {
                                image.recycle();
                            }
                        }
                    }

                    RealmResults<Reservation> not = RealmManager.loadNotSentReservations(realm, task.reqid);
                    ArrayList<String> errorList = new ArrayList<>();
                    for (int i = 0; i < not.size(); i++) {
                        errorList.add(not.get(i).getPhoneNumber());
                    }

                    completeTask(realm, task.reqid, errorList);

                } catch (Exception e) {
                    Log.e(TAG, "handleTask error", e);
                    RealmManager.writeMessageLog("handleTask error: " + e.getMessage());
                    // 사용자에게 알림
                    showErrorNotification("메시지 처리 실패", "오류가 발생했습니다. 잠시 후 다시 시도해주세요.");
                } finally {
                    if (realm != null && !realm.isClosed()) {
                        realm.close();
                    }
                }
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
                    Cursor cursor = null;

                    try {
                        cursor = context.getContentResolver().query(uri, null, null, null, null);

                        if (cursor != null && cursor.moveToFirst()) {
                            do {
                                int idIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns._ID);
                                if (idIdx >= 0) {  // 컬럼 존재 확인
                                    int id = cursor.getInt(idIdx);
                                    int dateIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns.DATE);
                                    if (dateIdx >= 0) {  // 컬럼 존재 확인
                                        long date = cursor.getLong(dateIdx) * 1000;
                                        long time = Calendar.getInstance().getTimeInMillis() - date;

                                        if (MAYBE_SENDING_DURATION > time) {
                                            ids.add(String.valueOf(id));
                                        }
                                    }
                                }
                            } while (cursor.moveToNext());
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "removeSentMessage error", e);
                    } finally {
                        if (cursor != null) {
                            cursor.close();
                        }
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

        private void removeSentMessage(Context context) {

            long elapsedTime = Calendar.getInstance()
                    .getTimeInMillis() - PreferenceManager.getInstance(getApplicationContext()).getLastRemovedTime();
            if (elapsedTime >= MINUTE) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    ArrayList<String> ids = findIdsByUri(context, Telephony.Mms.Sent.CONTENT_URI);
                    for (int i = 0; i < ids.size(); i++) {
                        Uri uriForDeleting = Uri.withAppendedPath(Telephony.Mms.Sent.CONTENT_URI, ids.get(i));
                        context.getContentResolver().delete(uriForDeleting, null, null);
                    }
                }
                PreferenceManager.getInstance(getApplicationContext())
                        .setLastRemovedTime(Calendar.getInstance().getTimeInMillis());
            }
        }

        private ArrayList<String> findIdsByUri(Context context, Uri uri) {
            ArrayList<String> ids = new ArrayList<>();
            Cursor cursor = null;

            try {
                cursor = context.getContentResolver().query(uri, null, null, null, null);
                if (cursor != null && cursor.moveToFirst()) {
                    do {
                        int idIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns._ID);
                        if (idIdx >= 0) {  // 컬럼 존재 확인
                            int id = cursor.getInt(idIdx);
                            int dateIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns.DATE);
                            if (dateIdx >= 0) {  // 컬럼 존재 확인
                                long date = cursor.getLong(dateIdx) * 1000;
                                long time = Calendar.getInstance().getTimeInMillis() - date;

                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                    int creatorIdx = cursor.getColumnIndex(Telephony.BaseMmsColumns.CREATOR);
                                    String creator = (creatorIdx >= 0) ? cursor.getString(creatorIdx) : null;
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
                            }
                        }
                    } while (cursor.moveToNext());
                }
            } catch (Exception e) {
                Log.e(TAG, "findIdsByUri error", e);
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
            return ids;
        }
    }

    /**
     * 사용자에게 에러 알림 표시
     */
    private void showErrorNotification(String title, String message) {
        try {
            NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager == null) return;

            // Android 8.0+ 채널 생성
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channel = new NotificationChannel(
                        ERROR_CHANNEL_ID,
                        "메시지 처리 오류",
                        NotificationManager.IMPORTANCE_HIGH
                );
                channel.setDescription("메시지 처리 중 오류 발생 시 알림");
                notificationManager.createNotificationChannel(channel);
            }

            // PendingIntent 생성
            Intent intent = new Intent(this, MainActivity.class);
            PendingIntent pendingIntent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
            } else {
                pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT);
            }

            // 알림 생성
            Notification.Builder builder;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                builder = new Notification.Builder(this, ERROR_CHANNEL_ID);
            } else {
                builder = new Notification.Builder(this);
            }

            Notification notification = builder
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build();

            notificationManager.notify(ERROR_NOTIFICATION_ID, notification);
        } catch (Exception e) {
            Log.e(TAG, "showErrorNotification error", e);
        }
    }
}
