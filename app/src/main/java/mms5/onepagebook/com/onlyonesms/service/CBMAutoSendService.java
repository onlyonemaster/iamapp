package mms5.onepagebook.com.onlyonesms.service;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.klinker.android.send_message.ApnUtils;

import org.apache.commons.text.StringEscapeUtils;

import java.io.FileNotFoundException;

import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CBMSendBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.db.AppDatabase;
import mms5.onepagebook.com.onlyonesms.db.entity.CallMsg;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.util.Settings;
import mms5.onepagebook.com.onlyonesms.util.Transaction;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class CBMAutoSendService implements Constants {

    private final int HANDLER_SEND = 301;
    private Context mContext;
    private Settings mSettings;

    private Transaction mSendTransaction;
    private CallMsg mMsgForSending;
    private String mSndNumber;
    private String mWhich;

    // Phase 4: AsyncTask → ExecutorService
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // 중복 발송 방지: 번호별 마지막 발송 시간 기록
    private static final ConcurrentHashMap<String, Long> recentlySentMap = new ConcurrentHashMap<>();
    private static final long DEDUP_INTERVAL_MS = 30000; // 30초

    public static void startWork(Context context, String number, String which) {
        // 중복 발송 방지 체크
        long now = System.currentTimeMillis();
        Long lastSent = recentlySentMap.get(number);
        if (lastSent != null && (now - lastSent) < DEDUP_INTERVAL_MS) {
            Utils.Log("CBMAutoSendService startWork SKIPPED (duplicate within 30s): " + number);
            RealmManager.writeLog("CBMAutoSendService SKIPPED (duplicate): " + number);
            return;
        }
        recentlySentMap.put(number, now);

        // 오래된 항목 정리 (메모리 누수 방지)
        for (Map.Entry<String, Long> entry : recentlySentMap.entrySet()) {
            if ((now - entry.getValue()) > DEDUP_INTERVAL_MS) {
                recentlySentMap.remove(entry.getKey());
            }
        }

        Utils.Log("CBMAutoSendService startWork");
        Utils.Log("CBMAutoSendService startWork => " + number);
        RealmManager.writeLog("CBMAutoSendService startWork => " + number);
        CBMAutoSendService service = new CBMAutoSendService();
        service.start(context, number, which);
    }

    public void start(Context context, String number, String which) {
        mContext = context;
        mSndNumber = number;
        mWhich = which;
        Utils.Log("CBMAutoSendService mSndNumber => " + mSndNumber);
        RealmManager.writeLog("CBMAutoSendService onStartCommand");

        String sentnum = Utils.GetStringSharedPreference(mContext, PREF_CB_SENT_NUM); // previous sent number
        // init();
        if(!Utils.IsEmpty(sentnum) && sentnum.equals(mSndNumber)) {
            long sendtime = Utils.GetLongSharedPreference(mContext, PREF_CB_SENT_TIME);
            long currtime = System.currentTimeMillis();
            if((currtime - sendtime) > (1000*20)) {
                init();
            } else {
            }
        } else {
            init();
        }
    }

    private void init() {
        if(!TextUtils.isEmpty(mSndNumber)) {
            Utils.PutSharedPreference(mContext, PREF_CB_SENT_NUM, mSndNumber);
            Utils.PutSharedPreference(mContext, PREF_CB_SENT_TIME, System.currentTimeMillis());

            if(mWhich.equals("call")) {
                final long regdate = Utils.GetLongSharedPreference(mContext, PREF_CB_AUTO_MSG);
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        mMsgForSending = AppDatabase
                                .getInstance(mContext)
                                .getCallMsgDao()
                                .getRow(regdate);

                        prepareSending();
                    }
                }).start();
            } else if(mWhich.equals("text")) {
                final long regdate = Utils.GetLongSharedPreference(mContext, PREF_CB_AUTO_MSG2);
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        mMsgForSending = AppDatabase
                                .getInstance(mContext)
                                .getCallMsgDao()
                                .getRow(regdate);

                        prepareSending();
                    }
                }).start();
            }
        }
    }

    private void prepareSending() {
        mSettings = Settings.get(mContext);
        com.klinker.android.send_message.Settings sendSettings = new com.klinker.android.send_message.Settings();
        sendSettings.setMmsc(mSettings.getMmsc());
        sendSettings.setProxy(mSettings.getMmsProxy());
        sendSettings.setPort(mSettings.getMmsPort());
        Utils.Log("CBMAutoSendService prepareSending");
        RealmManager.writeLog("CBMAutoSendService prepareSending");
        sendSettings.setUseSystemSending(true);
        mSendTransaction = new Transaction(mContext, sendSettings);

        // 시스템 발송 모드(setUseSystemSending=true)에서는 APN 초기화 불필요
        // ApnUtils.initDefaultApns() 콜백이 일부 기기에서 호출되지 않는 문제 해결
        Utils.Log("CBMAutoSendService sendMessage directly (useSystemSending=true)");
        RealmManager.writeLog("CBMAutoSendService sendMessage directly");
        sendMessage();
    }

    // Phase 4: AsyncTask → ExecutorService로 교체
    private void sendMessage() {
        executorService.execute(() -> {
            // Background work
            Utils.Log("SendMsgTask 1");
            Utils.Log("SendMsgTask " + mMsgForSending.imgpath);
            Utils.Log("SendMsgTask " + mMsgForSending.title);
            Utils.Log("SendMsgTask " + mMsgForSending.contents);
            Utils.Log("CBMAutoSendActivity: send New message");
            com.klinker.android.send_message.Message msg = new com.klinker.android.send_message.Message();
            if (!TextUtils.isEmpty(mMsgForSending.imgpath)) {
                msg.setImage(resize(mContext, mMsgForSending.imgpath, 640));
            }
            msg.setSubject(StringEscapeUtils.unescapeHtml4(mMsgForSending.title).replace("\\", ""));
            msg.setText(StringEscapeUtils.unescapeHtml4(mMsgForSending.contents).replace("\\", ""));
            msg.setAddress(mSndNumber);
            msg.setSave(true);
            Utils.Log("CBMAutoSendActivity: " + mSndNumber);
            long send_id = android.os.Process.getThreadPriority(android.os.Process.myTid());
            RealmManager.writeLog("CBMAutoSendService SendMsgTask ==> sendNewMessage");
            mSendTransaction.sendNewMessage(msg, send_id);
            Utils.Log("SendMsgTask 2");
            try {
                String userJson = PreferenceManager.getInstance(mContext).getUseJson();
                UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                String myNumber = Utils.getPhoneNumber(mContext);
                // save callback message log to server
                PreferenceManager preferenceManager = PreferenceManager.getInstance(mContext);
                RetrofitManager.retrofit(mContext).create(Client.class)
                        .saveCBMLog(new CBMSendBody(userInfo.id, myNumber, mSndNumber, mMsgForSending.title, mMsgForSending.contents, "1" , preferenceManager.getServerToken() , myNumber))
                        .enqueue(new ApiCallback<DefaultResult>() {
                            @Override
                            public void onSuccess(DefaultResult response) {
                                Utils.Log("SendMsgTask 3 Success");
                                RealmManager.writeLog("SendMsgTask 3 Success");
                            }

                            @Override
                            public void onFail(int error, String msg) {
                                Utils.Log("SendMsgTask 3 Error");
                                RealmManager.writeLog("SendMsgTask 3 Error");
                            }

                            @Override
                            public void onTokenError() {
                            }
                        });
            }catch (Exception e) {
                Utils.Log("SendMsgTask 3 Exception");
                RealmManager.writeLog("SendMsgTask 3 Exception" + e.getMessage());
            }

            // UI 업데이트
            mainHandler.post(() -> {
                Message handlerMsg = new Message();
                handlerMsg.what = HANDLER_SEND;
                handler.sendMessage(handlerMsg);
            });
        });
    }

    // Phase 4: Cleanup
    public void destroy() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }

    private Bitmap resize(Context context, String path, int resize) {
        Bitmap resizeBitmap = null;

        Uri uri = Uri.parse("file://" + path);

        BitmapFactory.Options options = new BitmapFactory.Options();
        try {
            BitmapFactory.decodeStream(context.getContentResolver().openInputStream(uri), null, options); // 1번

            int width = options.outWidth;
            int height = options.outHeight;
            int samplesize = 1;

            while (true) {//2번
                if (width / 2 < resize || height / 2 < resize)
                    break;
                width /= 2;
                height /= 2;
                samplesize *= 2;
            }

            options.inSampleSize = samplesize;
            Bitmap bitmap = BitmapFactory.decodeStream(context.getContentResolver().openInputStream(uri), null, options); //3번
            resizeBitmap=bitmap;

        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        return resizeBitmap;
    }

    final Handler handler = new Handler() {
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case HANDLER_SEND:
                    Utils.PutSharedPreference(mContext, PREF_CB_MSG_SENT, true);
                    break;
            }
        }
    };
}
