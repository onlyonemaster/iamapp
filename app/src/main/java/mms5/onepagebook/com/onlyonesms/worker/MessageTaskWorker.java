package mms5.onepagebook.com.onlyonesms.worker;

import static android.content.Context.ALARM_SERVICE;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_ET;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_IDX;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_PN;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_SENT;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_SN;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SqliteWrapper;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Telephony;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.gson.Gson;
import com.klinker.android.send_message.ApnUtils;
import com.klinker.android.send_message.Message;
import com.squareup.okhttp.OkHttpClient;
import com.squareup.okhttp.Request;
import com.squareup.okhttp.Response;

import org.apache.commons.text.StringEscapeUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;

import io.realm.Realm;
import io.realm.RealmResults;
import mms5.onepagebook.com.onlyonesms.MainActivity;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.GettingTaskBody;
import mms5.onepagebook.com.onlyonesms.api.body.ReportSendingResultBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingStatusBodyEnd;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.manager.BusManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.Reservation;
import mms5.onepagebook.com.onlyonesms.model.Task;
import mms5.onepagebook.com.onlyonesms.receiver.AlarmReceiver;
import mms5.onepagebook.com.onlyonesms.service.MessagingService;
import mms5.onepagebook.com.onlyonesms.util.Settings;
import mms5.onepagebook.com.onlyonesms.util.Transaction;
import mms5.onepagebook.com.onlyonesms.util.Utils;


public class MessageTaskWorker extends Worker {


    private Context mContext;
    private static final long MAYBE_SENDING_DURATION = 1 * 60 * 1000L;
    private Transaction mSendTransaction;
    private Settings mSettings;

    public MessageTaskWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        this.mContext = context;
    }

    @NonNull
    @Override
    public Result doWork() {
        PreferenceManager preferenceManager = PreferenceManager.getInstance(mContext);

        try {

            String mIdx = getInputData().getString("idx");
            String mUserId = getInputData().getString("userId");
            String mPhoneNumber = getInputData().getString("phoneNumber");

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
                    RealmManager.writeMessageLog("prepareSending start: mmsc:" + mSettings.getMmsc() + "| proxy:" + mSettings.getMmsProxy() + "| prot:" + mSettings.getMmsPort() + "| idx: " + mIdx);
                    RealmManager.writeLog("[UndeadService] start working thread");
                    sendSettings.setUseSystemSending(true);
                    mSendTransaction = new Transaction(getApplicationContext(), sendSettings);
                    //yuchanTransaction=new com.klinker.android.send_message.Transaction(getApplicationContext(),sendSettings);

                    try {
                        Log.d("CHECK", "값11확인 시발 왜안되냐 ㅡㅡ " + mIdx + "유저" + mUserId +"폰 " + mPhoneNumber);
                        Task response = RetrofitManager.retrofit(mContext)
                                .create(Client.class)
                                .getTasks(new GettingTaskBody(Utils.getPhoneNumber(getApplicationContext()), mIdx, mUserId, preferenceManager.getServerToken(), preferenceManager.getUseId(), preferenceManager.getUserPass(), mPhoneNumber))
                                .execute()
                                .body();

                        Gson gson = new Gson();
                        RealmManager.writeMessageLog("WorkingThread response next");

                        if (response != null) {
                            RealmManager.writeLog("[UndeadService] receive response");
                            RealmManager.writeMessageLog("WorkingThread response result:" + "| reqId: " + response.reqid + "| type: " + response.type + "| delay: " + response.delay + "| delay2: " + response.delay2 + "| close: " + response.close + "| title: " + response.title + "| txt: " + response.txt
                                    + "| jpg: "+ response.jpg+ "| jpg1: "+ response.jpg1 +  "| jpg2: "+ response.jpg2+ "| pnum: "+ response.getReceiverInfoList() + "| token_res: "+ response.token_res );

                            handleTask(response);

                        } else {
                            Log.d("CHECK", "값11확인 시발 여기오긴하냐?");
                            RealmManager.writeMessageLog("MessageTaskWorker retry: ");
                        }
                    }catch (Exception e) {
                        RealmManager.writeMessageLog(" call MessageTaskWorker retry: " + e);
                    }
                }
            });
            return Result.success();
        } catch (Exception e) {
            Log.d("CHECK", "값11확인 시발 애런냐 ㅡㅡ " +  e);
            e.printStackTrace();
            RealmManager.writeMessageLog("MessageTaskWorker retry error: " + e);
            return Result.retry();
        }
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

            RealmManager.writeMessageLog("handleTask alarm start");

            Intent my_intent = new Intent(context, AlarmReceiver.class);
            AlarmManager alarm_manager = (AlarmManager) context.getSystemService(ALARM_SERVICE);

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
            Realm realm = Realm.getDefaultInstance();
            completeFailTask(realm , context);
            Bitmap[] images = task.imageBitmaps(getApplicationContext());
            RealmManager.addReservations(realm, task);
            RealmResults<Reservation> reservations = RealmManager.loadReservations(realm);
            for (int i = 0; i < reservations.size(); i++) {
                Reservation reservation = reservations.get(i);
                if (reservation != null) {
                    try {
                        sendMessage(realm, reservation, images);
                        RealmManager.writeMessageLog("handleTask send message" + i);
                        RealmManager.writeLog("[UndeadService] sendMessage() " + i);
                    } catch (Exception ignored) {
                        RealmManager.updateReservationState(realm, reservation, false);
                        RealmManager.writeLog("[UndeadService] handleTask()1 exception " + ignored.getMessage());
                        RealmManager.writeMessageLog("handleTask send message error:" + ignored);
                        RealmManager.writeMessageLog("handleTask send message error:" + ignored.getMessage());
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
                            RealmManager.writeMessageLog("handleTask send message reservation delay");
                        } catch (Exception e) {
                            e.printStackTrace();
                            RealmManager.writeMessageLog("handleTask send message reservation delay error:" + e);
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
                    sbEndTime.toString(),
                    context);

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

            try {
                RealmResults<Reservation> not = RealmManager.loadNotSentReservations(realm, task.reqid);
                ArrayList<String> errorList = new ArrayList<>();
                for (int i = 0; i < not.size(); i++) {
                    errorList.add(not.get(i).getPhoneNumber());
                }
                RealmManager.writeMessageLog("handleTask completeTask start ");
                completeTask(realm, task.reqid, errorList , context);

                realm.close();

            } catch (Exception e) {
                RealmManager.writeMessageLog("handleTask completeTask error :" + e);
            }

        } catch (Exception e) {
            RealmManager.writeMessageLog("handleTask all error :" + e);
        }


    }

    private void completeFailTask(Realm realm , Context context) {
        HashMap<String, ArrayList<String>> errorListMap = notSentReservations(realm);
        for (String reqId : errorListMap.keySet()) {
            ArrayList<String> errorList = errorListMap.get(reqId);
            if (errorList != null) {
                completeTask(realm, reqId, errorList , context );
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

    private void completeTask(Realm realm, final String reqId, ArrayList<String> notSentNumbers , Context context) {
        String errorList = notSentNumbers.size() > 0 ? notSentNumbers.toString() : "";
        errorList = errorList.replace("[", "");
        errorList = errorList.replace("]", "");
        try {

            PreferenceManager preferenceManager = PreferenceManager.getInstance(context);
            String phoneNumber = Utils.getPhoneNumber(context);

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


    private void sendStatusEnd(String idx,
                               String sendNumber,
                               String phoneNumber,
                               String isSent,
                               String endTime,
                               Context context) {
        try {

            PreferenceManager preferenceManager = PreferenceManager.getInstance(context);
            String myPhoneNumber = Utils.getPhoneNumber(context);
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
                    SqliteWrapper.delete(context, context.getContentResolver(), uriForDeleting, null, null);
                    context.getContentResolver().delete(uriForDeleting, null, null);
                }
            }, 100);

        }
    }
}
