package mms5.onepagebook.com.onlyonesms.service;

import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_ET;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_IDX;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_PN;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_SENT;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_SN;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.database.Cursor;
import android.database.sqlite.SqliteWrapper;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Telephony;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;


import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.app.NotificationCompat;
import androidx.core.text.HtmlCompat;
import androidx.lifecycle.Observer;
import androidx.work.BackoffPolicy;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
//import androidx.work.BackoffPolicy;
//import androidx.work.Data;
//import androidx.work.OneTimeWorkRequest;
//import androidx.work.WorkInfo;
//import androidx.work.WorkManager;

import com.bumptech.glide.Glide;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.google.gson.Gson;
import com.klinker.android.send_message.ApnUtils;
import com.klinker.android.send_message.Message;

import org.apache.commons.text.StringEscapeUtils;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import io.realm.Realm;
import io.realm.RealmResults;
import mms5.call.CallUtils;
import mms5.onepagebook.com.onlyonesms.DoorActivity;
import mms5.onepagebook.com.onlyonesms.EmergencyPopupActivity;
import mms5.onepagebook.com.onlyonesms.LogInActivity;
import mms5.onepagebook.com.onlyonesms.MainActivity;
import mms5.onepagebook.com.onlyonesms.OnlyOneApplication;
import mms5.onepagebook.com.onlyonesms.R;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.GettingTaskBody;
import mms5.onepagebook.com.onlyonesms.api.body.ReportSendingResultBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingStatusBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingStatusBodyEnd;
import mms5.onepagebook.com.onlyonesms.api.body.SignInBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.db.CallListConfigurationVo;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBCallHelperDao;
import mms5.onepagebook.com.onlyonesms.manager.BusManager;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.PushManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.ReceiverInfo;
import mms5.onepagebook.com.onlyonesms.model.Reservation;
import mms5.onepagebook.com.onlyonesms.model.Task;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.receiver.AlarmReceiver;
import mms5.onepagebook.com.onlyonesms.util.GroupNoticiation;
import mms5.onepagebook.com.onlyonesms.util.Settings;
import mms5.onepagebook.com.onlyonesms.util.Transaction;
import mms5.onepagebook.com.onlyonesms.util.Utils;
import mms5.onepagebook.com.onlyonesms.worker.MessageTaskWorker;
//import mms5.onepagebook.com.onlyonesms.worker.MessageTaskWorker;

public class MessagingService extends FirebaseMessagingService {
    long m_pushTime = 0;
    int m_nBack = 0;

    private Settings mSettings;
    private Transaction mSendTransaction;

    private static final long MAYBE_SENDING_DURATION = 1 * 60 * 1000L;

    private Context m_context;
    private volatile boolean isServiceRunning = true;  // Service 생명주기 플래그

    @Override
    public void onNewToken(String newToken) {
        super.onNewToken(newToken);
        RealmManager.writeLog("Receive new token: " + newToken);
        sendRegistrationToServer(newToken);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        m_context = getApplicationContext();
        isServiceRunning = true;
    }

    @Override
    public void onDestroy() {
        isServiceRunning = false;  // Service 종료 플래그 설정
        super.onDestroy();
    }

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        Log.d("CHECK", "값확인$"+ remoteMessage.getData());
        RealmManager.writeMessageLog("firebase Message: " + remoteMessage.getData());
        super.onMessageReceived(remoteMessage);
        String body = "";
        String idx = "";
        String sendType = "";
        String send = "";
        String imageLink = "";
        String listUrl = "";
        String type = "";
        String title = "";
        String message = "";
        String icon = "";
        for (String key : remoteMessage.getData().keySet()) {
            String value = remoteMessage.getData().get(key);
            RealmManager.writeLog("data key: " + key + ", value: " + value);

            if ("body".equals(key)) {
                body = remoteMessage.getData().get(key);
            } else if ("idx".equals(key)) {
                idx = remoteMessage.getData().get(key);
            } else if ("send_type".equals(key)) {
                sendType = remoteMessage.getData().get(key);
            } else if ("Send".equals(key)) {
                send = remoteMessage.getData().get(key);
            } else if ("imageLink".equals(key)) {
                imageLink = remoteMessage.getData().get(key);
            }else if ("listUrl".equals(key)) {
                listUrl = remoteMessage.getData().get(key);
            }else if ("type".equals(key)) {
                type = remoteMessage.getData().get(key);
            }else if ("title".equals(key)) {
                title = remoteMessage.getData().get(key);
            }else if ("message".equals(key)) {
                message = remoteMessage.getData().get(key);
            }else if ("icon".equals(key)) {
                icon = remoteMessage.getData().get(key);
            }

        }

        if (TextUtils.isEmpty(idx) || !TextUtils.isDigitsOnly(idx)) {
            try {
                JSONObject obj = new JSONObject(body);
                idx = obj.optString("idx");
                sendType = obj.optString("send_type");
                send = obj.optString("Send");
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        if(Objects.equals(type, "subscribeMessage")) {
            Log.d("CHECK", "여기는타니?");
            handleMessageTwo(listUrl , imageLink , title , message , icon);
        }else {
            handleMessage(send, sendType, idx);
        }

    }

    private void sendRegistrationToServer(String token) {
        Log.i(getString(R.string.app_name), "sendRegistrationToServer Token: " + token);

        PreferenceManager prefManager = PreferenceManager.getInstance(getApplicationContext());
        String userJson = prefManager.getUseJson();
        try {
            UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
            if (!TextUtils.isEmpty(userInfo.id) && !TextUtils.isEmpty(userInfo.pw)) {
                signIn(userInfo.id, userInfo.pw, token);
            }
        } catch (Exception ignored) {
        }
    }

    private void handleMessage(String send, String sendType, String idx) {
        try {
            RealmManager.writeLog("FCM MESSAGE BODY: Send: " + send + ", send_type: " + sendType + ", idx: " + idx);
            Log.i(getString(R.string.app_name), "send: " + send);
            Log.i(getString(R.string.app_name), "sendType: " + sendType);
            Log.i(getString(R.string.app_name), "idx: " + idx);

            // Step 1: 메시지 준비 (기존 로직)
            prepareSending(idx);

            // Step 2: 모든 FCM 수신 시 CheckTaskService 실행 (send_type 무관)
            // - CheckTaskService가 check_task.php를 호출하여 처리할 작업 확인
            // - ApnUtils 의존 없이 동작 (prepareSending의 ApnUtils 실패 대비)
            RealmManager.writeLog("FCM Received - Starting CheckTaskService (send_type=" + sendType + ")");
            try {
                CheckTaskService.start(m_context);
            } catch (Exception e) {
                RealmManager.writeMessageLog("CheckTaskService start error: " + e);
            }

            // Step 3: 알림 표시
            showNoti(m_context);

        } catch (Exception e) {
            RealmManager.writeMessageLog("handleMessage error: " + e);
        }

    }
    private void handleMessageTwo(String listUrl, String imageLink, String title , String message , String icon) {
        Intent intent = new Intent(m_context, EmergencyPopupActivity.class);
        intent.putExtra("title", title);
        intent.putExtra("message", message);
        intent.putExtra("icon", icon);
        intent.putExtra("imageLink", imageLink);
        intent.putExtra("listUrl", listUrl);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        m_context.startActivity(intent);

//        Handler mainHandler = new Handler(Looper.getMainLooper());
//        mainHandler.post(() -> {
//            // WakeLock to turn on screen
//            PowerManager powerManager = (PowerManager) m_context.getSystemService(Context.POWER_SERVICE);
//            PowerManager.WakeLock wakeLock = powerManager.newWakeLock(
//                    PowerManager.FULL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
//                    "yourApp:AlertWakeLock");
//            wakeLock.acquire(3000);
//
//            // Vibrate
//            Vibrator vibrator = (Vibrator) m_context.getSystemService(Context.VIBRATOR_SERVICE);
//            if (vibrator != null) {
//                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                    vibrator.vibrate(VibrationEffect.createOneShot(1000, VibrationEffect.DEFAULT_AMPLITUDE));
//                } else {
//                    vibrator.vibrate(1000);
//                }
//            }
//
//            LayoutInflater inflater = (LayoutInflater) m_context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
//            View mView = inflater.inflate(R.layout.sms_layout, null);
//
//            AppCompatImageView ivProfile = mView.findViewById(R.id.iv_profile);
//            AppCompatImageView ivClose = mView.findViewById(R.id.iv_close);
//            AppCompatImageView clImage = mView.findViewById(R.id.cl_image);
//            AppCompatTextView clTitle = mView.findViewById(R.id.cl_title);
//            AppCompatTextView clContent = mView.findViewById(R.id.cl_content);
//            AppCompatTextView tvList = mView.findViewById(R.id.tv_list);
//            AppCompatTextView tvOk = mView.findViewById(R.id.tv_ok);
//
//            clTitle.setText(title);
//            clContent.setText(message);
//
//            Glide.with(m_context).load(icon).circleCrop().into(ivProfile);
//            Glide.with(m_context).load(imageLink).into(clImage);
//
//            int layoutType = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
//                    : WindowManager.LayoutParams.TYPE_PHONE;
//
//            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
//                    WindowManager.LayoutParams.MATCH_PARENT,
//                    WindowManager.LayoutParams.MATCH_PARENT,
//                    layoutType,
//                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
//                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
//                            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
//                            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
//                    PixelFormat.TRANSLUCENT
//            );
//
//            WindowManager windowManager = (WindowManager) m_context.getSystemService(Context.WINDOW_SERVICE);
//            ivClose.setOnClickListener(v -> windowManager.removeView(mView));
//            tvOk.setOnClickListener(v -> windowManager.removeView(mView));
//            tvList.setOnClickListener(v -> {
//                OnlyOneApplication.openSmsList = listUrl;
//                windowManager.removeView(mView);
//                Intent intent = new Intent(m_context, DoorActivity.class);
//                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
//                m_context.startActivity(intent);
//            });
//
//            windowManager.addView(mView, params);
//        });

    }

    private void prepareSending(final String idx) {

        try {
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
                    // Service가 종료된 경우 WorkingThread 시작하지 않음
                    if (!isServiceRunning) {
                        Log.w("MessagingService", "Service already destroyed, skip WorkingThread");
                        return;
                    }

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
        } catch (Exception e) {
            RealmManager.writeMessageLog("prepareSending error: " + e);
        }

    }

    class WorkingThread extends Thread {
        private String mIdx;

        WorkingThread(String idx) {
            mIdx = idx;
        }

        @Override
        public void run() {
            try {
                RealmManager.writeMessageLog("WorkingThread start");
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

                Data inpputData = new Data.Builder()
                        .putString("idx", mIdx)
                        .putString("userId", userId)
                        .putString("phoneNumber", phoneNumber)
                        .build();

                OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(MessageTaskWorker.class)
                        .setBackoffCriteria(
                                BackoffPolicy.EXPONENTIAL,  // 지수 백오프 방식 (최대 10초까지 증가)
                                1, TimeUnit.SECONDS        // 첫 번째 재시도는 10초 후에 시도
                        ).setInputData(inpputData)
                        .build();

                WorkManager.getInstance(getApplicationContext()).enqueue(workRequest);
                // ListenableFuture로 결과를 받아옴
                ListenableFuture<WorkInfo> workInfoListenableFuture = WorkManager.getInstance(m_context).getWorkInfoById(workRequest.getId());
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    workInfoListenableFuture.addListener(() -> {
                        try {
                            WorkInfo workInfo = workInfoListenableFuture.get();
                            if (workInfo != null && workInfo.getState().isFinished()) {
                                // 작업이 성공적으로 완료되었는지 확인
                                if (workInfo.getState() == WorkInfo.State.SUCCEEDED) {
                                    Data outputData = workInfo.getOutputData();
                                    String jsonResponse = outputData.getString("server_response");

                                    Gson gson = new Gson();
                                    Task response = gson.fromJson(jsonResponse, Task.class);
                                    RealmManager.writeMessageLog("workInfoListenableFuture success");
                                    handleTask(response);
                                } else {
                                    RealmManager.writeMessageLog("workInfoListenableFuture error:" + workInfo.getState());
                                }
                            }
                        } catch (Exception e) {
                            Log.d("CHECK", "값확인 시발 에러" + e);
                            e.printStackTrace();
                        }
                    }, new Handler(Looper.getMainLooper())::post);  // Handler로 메인 스레드에서 처리하도록 변경
                } else {
                    Task response = RetrofitManager.retrofit(m_context)
                            .create(Client.class)
                            .getTasks(new GettingTaskBody(Utils.getPhoneNumber(getApplicationContext()), mIdx, userId, preferenceManager.getServerToken(), preferenceManager.getUseId(), preferenceManager.getUserPass(), phoneNumber))
                            .execute()
                            .body();

                    if (response != null) {
                        handleTask(response);
                    }else {
                        RealmManager.writeMessageLog("1WorkingThread response error:" + response );
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                RealmManager.writeMessageLog("1WorkingThread error:" + e.getMessage());
                RealmManager.writeLog("[UndeadService] run()1 exception " + e.getMessage());
                Log.d("CHECK", "값11확인 시발 에러"+ e);
            }

            try {
                Thread.sleep(MAYBE_SENDING_DURATION);
            } catch (Exception e) {
                RealmManager.writeMessageLog("WorkingThread 1error:" + e);
                RealmManager.writeLog("[UndeadService] run()2 exception " + e.getMessage());
                e.printStackTrace();
            }

            removeSentMessage(getApplicationContext(), Telephony.Mms.Sent.CONTENT_URI);
            removeSentMessage(getApplicationContext(), Telephony.Mms.Outbox.CONTENT_URI);
            removeSentMessage(getApplicationContext(), Telephony.Mms.Inbox.CONTENT_URI);

        }

        private void handleTask(Task task) {
            RealmManager.writeMessageLog("handleTask start task reqid:" + task.reqid);
            RealmManager.writeLog("[UndeadService] handleTask");
            if (TextUtils.isEmpty(task.reqid)) {
                RealmManager.writeLog("[UndeadService] handleTask() isEmpty");
                return;
            }
            Context context = getApplicationContext();
            try {

                Intent my_intent = new Intent(context, AlarmReceiver.class);
                AlarmManager alarm_manager = (AlarmManager) getSystemService(ALARM_SERVICE);

                PendingIntent pendingIntent;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    pendingIntent = PendingIntent.getBroadcast(context, 0, my_intent, PendingIntent.FLAG_IMMUTABLE);
                } else {
                    pendingIntent = PendingIntent.getBroadcast(context, 0, my_intent, PendingIntent.FLAG_UPDATE_CURRENT);
                }

                // 알람셋팅
                alarm_manager.set(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 3600000, pendingIntent);
            } catch (Exception e) {
                RealmManager.writeMessageLog("handleTask alarm error :" + e);
            }

            try {
                StringBuffer sbIdx = new StringBuffer();
                StringBuffer sbSendNumber = new StringBuffer();
                StringBuffer sbPhoneNumber = new StringBuffer();
                StringBuffer sbIsSent = new StringBuffer();
                StringBuffer sbEndTime = new StringBuffer();

                RealmManager.writeMessageLog("handleTask message realm start");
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

                        boolean flag = !Telephony.Sms.getDefaultSmsPackage(context).equals(context.getPackageName());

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
                            } catch (Exception e) {
                                e.printStackTrace();
                                RealmManager.writeLog("[UndeadService] handleTask()2 exception " + e.getMessage());
                            }
                        }
                    }
                }
                RealmManager.writeMessageLog("handleTask send status end");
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
                    RealmManager.writeMessageLog("handleTask completeTask start ");
                    completeTask(realm, task.reqid, errorList);

                } catch (Exception e) {
                    RealmManager.writeMessageLog("handleTask error :" + e);
                } finally {
                    if (realm != null && !realm.isClosed()) {
                        realm.close();
                    }
                }

            } catch (Exception e) {
                RealmManager.writeMessageLog("handleTask all error :" + e);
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

                RealmManager.writeMessageLog("handleTask body:" + "| reqid:" + reqId + "| error :" + errorList + "| mem_token :" + preferenceManager.getServerToken() + "| user_id :" + preferenceManager.getUseId() + "| user_password :" + preferenceManager.getUserPass()
                        + "| phone_num :" + phoneNumber);

                DefaultResult response = RetrofitManager.retrofit(getApplicationContext())
                        .create(Client.class)
                        .reportSendingResult(new ReportSendingResultBody(reqId, errorList, preferenceManager.getServerToken(), preferenceManager.getUseId(), preferenceManager.getUserPass(), phoneNumber))
                        .execute()
                        .body();

                RealmManager.writeMessageLog("handleTask completeTask response");
                if (response != null) {
                    RealmManager.writeMessageLog("handleTask completeTask response not null :" + response.result);
                    RealmManager.deleteReservations(realm);
                    BusManager.getInstance().post(MainActivity.Refresh.newInstance());
                }
            } catch (Exception e) {
                e.printStackTrace();
                RealmManager.writeMessageLog("handleTask completeTask error :" + e);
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

            long send_id = android.os.Process.getThreadPriority(android.os.Process.myTid());

            try {
                RealmManager.writeMessageLog("send message subject :" + msg.getSubject() + "| send messabe text:" + msg.getText() + " | send message address: " + Arrays.toString(msg.getAddresses()) + "sender Id:" + send_id);
            } catch (Exception e) {
                RealmManager.writeMessageLog("send message error: " + e);
            }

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
                                RealmManager.writeMessageLog("handleTask send status onSuccess");
                            }

                            @Override
                            public void onFail(int error, String msg) {
                                RealmManager.writeLog("[UndeadService] sendStatus() - onFail : " + msg + "[" + error + "]");
                                RealmManager.writeMessageLog("handleTask send status onFail : " + msg + "[" + error + "]");
                            }

                            @Override
                            public void onTokenError() {
                            }
                        });
            } catch (Exception ignored) {
                RealmManager.writeMessageLog("handleTask send status Exception onFail : " + ignored);
            }
        }

        private void removeSentMessage(final Context context, final Uri uri) {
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
            } catch (Exception e) {
                Log.e("MessagingService", "removeSentMessage error", e);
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

    public void showNoti(Context context) {
        String msg = context.getString(R.string.msg_processing_sending_mms);

        int notificationId = (int) (Math.random() * 10000) + 1;
        String channelId = PushManager.CHANNEL_SERVICE_ID + notificationId;
        String channelName = PushManager.CHANNEL_SERVICE_CHANNEL + notificationId;
        int importance = NotificationManager.IMPORTANCE_DEFAULT;

        Intent intent = new Intent(context, LogInActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);

        PendingIntent pendingIntent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        } else {
            pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT);
        }

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, channelName, importance);
            channel.setShowBadge(false);
            notificationManager.createNotificationChannel(channel);

            Notification notification = new Notification.Builder(context, channelId)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText(msg)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build();

            notificationManager.notify(notificationId, notification);

            // 그룹 알림도 필요하면 아래 코드 포함
            GroupNoticiation group = new GroupNoticiation();
            notificationManager.notify(0, group.groupNoticiation(context, channelId).build());

        } else {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText(msg)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);

            notificationManager.notify(notificationId, builder.build());
        }
    }
    private void signIn(final String id, final String pw, final String token) {
        final PreferenceManager mPrefManager = PreferenceManager.getInstance(getApplicationContext());
        final String phoneNumber = Utils.getPhoneNumber(this);
        final String version = Utils.getAppVersion(this);
        final String telecom = Utils.getTelecom(this);
        final String model = Utils.getDeviceModel();
        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .signIn(new SignInBody(id, pw, phoneNumber, telecom, model, version, token))
                .enqueue(new ApiCallback<DefaultResult>() {
                    @Override
                    public void onSuccess(DefaultResult response) {
                        String result = response.result;
                        RealmManager.writeLog("Sign in result: " + result);
                        RealmManager.writeLog("Firebase token: " + token);
                        mPrefManager.clear("MessagingService clear in sign in1" , getApplicationContext());

                        if (DefaultResult.RESULT_0.equals(result)) {
                            Toast.makeText(getApplicationContext(), R.string.msg_success_to_log_in, Toast.LENGTH_SHORT).show();
                            mPrefManager.setUserId(id);
                            mPrefManager.setUserPass(pw);
                            mPrefManager.setSiteIam(response.site_iam);
                            mPrefManager.setCardLink(response.card_link);
                            mPrefManager.setUserJson(GsonManager.getGson().toJson(new UserInfo(id, pw)));
                            mPrefManager.setToken(token);
                        } else {
                            showHaveToLoginNotification(token, "MessagingService clear in sign in2");
                        }
                    }

                    @Override
                    public void onFail(int error, String msg) {
                        showHaveToLoginNotification(token, "MessagingService clear in sign in3");
                    }

                    @Override
                    public void onTokenError() {
                    }
                });
    }

    private void showHaveToLoginNotification(String token, String from) {
        RealmManager.writeLog("showHaveToLoginNotification, current fcm token: " + token);
        PreferenceManager.getInstance(getApplicationContext()).clear(from , getApplicationContext());
        PreferenceManager.getInstance(getApplicationContext()).setToken(token);

        PushManager.sendNotification(getApplicationContext(), "자동 로그인 실패", "자동 로그인이 실패했습니다. 다시 로그인 부탁드립니다.");
    }


}

