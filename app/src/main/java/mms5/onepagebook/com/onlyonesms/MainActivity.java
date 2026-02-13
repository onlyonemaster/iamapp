package mms5.onepagebook.com.onlyonesms;


import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.messaging.FirebaseMessaging;

import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

import me.leolin.shortcutbadger.ShortcutBadger;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.GettingStatisticsBody;
import mms5.onepagebook.com.onlyonesms.api.body.LogoutBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.db.AppDatabase;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBHelperDao;
import mms5.onepagebook.com.onlyonesms.dialog.CommonDialog;
import mms5.onepagebook.com.onlyonesms.dialog.MessageDialog;
import mms5.onepagebook.com.onlyonesms.manager.BusManager;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.Statistics;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class MainActivity extends AppCompatActivity implements Constants {
    public static boolean HAS_TO_SHOW_LOGS = false;
    private static final int REQUEST_DEFAULT_APP = 12;
    private static final int REQUEST_PERMISSION = 120;

    private TextView mTextTodayCount;
    private TextView mTextMonthCount;


    private TextView mTextPhoneNumber;

    // 2020-09-28 기정앱설정 없애기
    /*private TextView mBtnShowDialog;
    private TextView mTextDefaultApp;*/
    private TextView mTextGoToMsgBox;
    private TextView mTextID;
    private TextView mTextVer;

    private TextView text_total_today_count;
    private TextView text_total_month_count;
    private TextView text_phone_today_count;
    private TextView text_phone_month_count;

    private ProgressBar mProgressBar;

    private String mRcvTelNum;
    private Context mContext;
    private PreferenceManager mPrefManager;


    private RadioGroup radioGroup;
    private RadioButton rg_btn1;
    private RadioButton rg_btn2;


    private boolean isBackground = false;

    private SQLiteDBHelperDao sQLiteDBHelperDao = null;

    @Override
    protected void onResume() {
        super.onResume();
        BusManager.getInstance().register(this);

        OnlyOneApplication.mActLst.add(new java.lang.ref.WeakReference<>(this));
        if (isBackground) {
            Utils.PutSharedPreference(getApplicationContext(), PREF_BADGE_CNT, 0);
            Utils.removeBadge(this);
            isBackground = false;
        }
        mTextGoToMsgBox.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onPause() {
        super.onPause();
        BusManager.getInstance().unregister(this);
        isBackground = true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 절전 방지 기능 제거 (배터리 소모 방지)
        // 필요 시 메시지 발송 중에만 활성화
        // super.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        sQLiteDBHelperDao = new SQLiteDBHelperDao(this);
        mContext = getApplicationContext();
        setContentView(R.layout.activity_main);
        initView();

        // Phase 5: Otto EventBus → LiveData 교체
        BusManager.getInstance().getEventLiveData().observe(this, event -> {
            if (event instanceof Refresh) {
                receivedRefresh((Refresh) event);
            } else if (event instanceof Finish) {
                receivedFinish((Finish) event);
            }
        });

        // Firebase 푸시 알림 - FCM 토큰 초기화 (2026-02-12 추가)
        initializeFCMToken();
    }

    /**
     * Firebase Cloud Messaging (FCM) 토큰 초기화
     * 앱 시작 시 FCM 토큰을 획득하여 서버에 전송
     */
    private void initializeFCMToken() {
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w("FCM", "FCM 토큰 획득 실패", task.getException());
                        return;
                    }

                    // 성공적으로 토큰 획득
                    String token = task.getResult();
                    Log.d("FCM", "FCM Token: " + token);

                    // 토큰을 WebView에 전송 (HomeActivity에서 처리)
                    if (token != null && !token.isEmpty()) {
                        sendTokenToServer(token);
                    }
                });
    }

    /**
     * FCM 토큰을 서버에 전송
     * @param token Firebase Cloud Messaging 토큰
     */
    private void sendTokenToServer(String token) {
        // 토큰을 SharedPreference에 저장
        Utils.PutSharedPreference(this, "fcm_token", token);

        Log.d("FCM", "FCM 토큰이 저장되었습니다: " + token);
        // 추후 HomeActivity에서 이 토큰을 웹 서버로 전송
    }

    private void initView() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowCustomEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        mRcvTelNum = getIntent().getStringExtra(EXTRA_RCV_TEL_NUM);

        mTextTodayCount = findViewById(R.id.text_today_count);
        mTextMonthCount = findViewById(R.id.text_month_count);

        text_total_today_count = findViewById(R.id.text_total_today_count);
        text_total_month_count = findViewById(R.id.text_total_month_count);
        text_phone_today_count = findViewById(R.id.text_phone_today_count);
        text_phone_month_count = findViewById(R.id.text_phone_month_count);

        radioGroup = findViewById(R.id.radioGroup);
        rg_btn1 = findViewById(R.id.rg_btn1);
        rg_btn2 = findViewById(R.id.rg_btn2);



        if (Utils.GetBooleanSharedNewPreference(this, PREF_SMS_DELETE)) {
            rg_btn1.setChecked(true);
        } else {
            rg_btn2.setChecked(true);
        }

        rg_btn1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                rg_btn2.setChecked(true);
                deleteDialog();
            }
        });
        radioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup radioGroup, int i) {
                if (i == R.id.rg_btn1) {
                    Utils.PutSharedPreference(MainActivity.this, PREF_SMS_DELETE, true);
                } else if (i == R.id.rg_btn2) {
                    Utils.PutSharedPreference(MainActivity.this, PREF_SMS_DELETE, false);
                }

            }
        });

        mTextPhoneNumber = findViewById(R.id.text_phone_number);

        mTextVer = findViewById(R.id.tv_ver);
        mTextVer.setText("ver. " + getAppVer());

        mTextID = findViewById(R.id.tv_id);
        mPrefManager = PreferenceManager.getInstance(getApplicationContext());
        String userJson = mPrefManager.getUseJson();

        // NPE 방지: null 체크 추가
        if (userJson != null && !userJson.isEmpty()) {
            try {
                UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                if (userInfo != null && userInfo.id != null) {
                    mTextID.setText(userInfo.id);
                } else {
                    mTextID.setText("로그인 필요");
                }
            } catch (Exception e) {
                Log.e("MainActivity", "User JSON parse error", e);
                mTextID.setText("오류");
            }
        } else {
            mTextID.setText("로그인 필요");
        }

        mProgressBar = findViewById(R.id.progress);
        mProgressBar.setVisibility(View.GONE);

        /* mBtnShowDialog = findViewById(R.id.btn_show_dialog);
        mTextDefaultApp = findViewById(R.id.text_default_app); */

        mTextGoToMsgBox = findViewById(R.id.btn_go_messagebox);
        mTextGoToMsgBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ShortcutBadger.removeCount(getApplicationContext());
                Utils.PutSharedPreference(getApplicationContext(), PREF_BADGE_CNT, 0);

                NotificationManagerCompat.from(MainActivity.this).cancel(NOTIFICATION_ID);

                boolean isWorking;
                Intent intent = new Intent(Intent.ACTION_MAIN);
                intent.setComponent(new ComponentName("com.android.mms", "com.android.mms.ui.ConversationList"));
                isWorking = tryActivityIntent(mContext, intent);
                if (!isWorking) {
                    intent.setComponent(new ComponentName("com.android.mms", "com.android.mms.ui.ConversationComposer"));
                    isWorking = tryActivityIntent(mContext, intent);
                }
                if (!isWorking) {
                    intent = new Intent(Intent.ACTION_MAIN);
                    intent.setType("vnd.android-dir/mms-sms");
                    tryActivityIntent(mContext, intent);
                }
            }
        });


        // setViewBySetting();

        // 2020-09-28 기정앱설정 없애기 by pck
        /*mBtnShowDialog.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDefaultAppDialog();
            }
        });*/

        findViewById(R.id.btn_go_to).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goToAnotherApp();
            }
        });

        findViewById(R.id.btn_go_spam).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this , SpamActivity.class);
                startActivity(intent);
            }
        });

        findViewById(R.id.btn_go_callback).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    if (!checkPer()) {
                        alterDialog();
                    }else {
                        Intent i = new Intent(MainActivity.this, CBMDoor2Activity.class);
                        startActivity(i);
                    }
                }

            }
        });

        findViewById(R.id.tv_phone_change).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {


                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        AppDatabase.getInstance(mContext).getCallMsgDao().deleteAll();
                    }
                }).start();

                setLogout();

                mPrefManager.setServerToken("");
                mPrefManager.setUserId("");
                mPrefManager.setUserJson("");
                mPrefManager.setToken("");
                mPrefManager.setUserPass("");
                mPrefManager.setKeyWebLoginToken("");
                mPrefManager.setSiteIam("");
                mPrefManager.setCardLink("");
                mPrefManager.setTopic("");
                RetrofitManager.retrofitCall(MainActivity.this);
                Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE , "");
                Utils.PutSharedPreference(MainActivity.this, "MEM_CODE", "");

                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);

                Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                Utils.PutSharedPreference(mContext, PREF_CHECK3, false);
                Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                Utils.PutSharedPreference(mContext, PREF_CHECK5, false);


                Intent intent = new Intent(MainActivity.this, LogInActivity.class);
                intent.putExtra("EXPLICIT_LOGOUT", true);
                startActivity(intent);

                OnlyOneApplication.FinishAct();
            }
        });

        findViewById(R.id.btn_go_iam).setOnClickListener(v -> {
            OnlyOneApplication.mainIam = true;
            finish();
        });

        findViewById(R.id.iv_home).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, HomeActivity.class);
                i.putExtra(EXTRA_RCV_TEL_NUM, mRcvTelNum);
                startActivity(i);
                finish();
            }
        });

        findViewById(R.id.iv_menu).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, LogActivity.class));
            }
        });

        loadStatics();
        // 2020-09-28 기정앱설정 없애기 by pck
        /*if (!PreferenceManager.getInstance(getApplicationContext()).getShowMaingDefault()) {
            showDefaultAppDialog();
        }*/
    }


    private void alterDialog() {
        CommonDialog commonDialog = new CommonDialog(MainActivity.this);
        commonDialog.setCanceledOnTouchOutside(false);
        commonDialog.setCancelable(false);
        commonDialog.setPositiveButton(new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                dialogInterface.dismiss();
                // Google Play 정책: 권한 요청 전 설명 다이얼로그 표시
                final String[] permissionsToRequest = Utils.checkPermissionsCallback(MainActivity.this);
                Utils.showPermissionRationaleDialog(
                    MainActivity.this,
                    permissionsToRequest,
                    new Runnable() {
                        @Override
                        public void run() {
                            // 사용자가 "권한 허용" 버튼을 누른 후 실제 권한 요청
                            requestPermissions(permissionsToRequest);
                        }
                    }
                );
            }
        });
        commonDialog.show();
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == REQUEST_PERMISSION) {
            for (int grantResult : grantResults) {
                if (grantResult != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(getApplicationContext(), "권한을 설정하지 않으면 , 서비스 이용에 제약이 있습니다.", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
        }

        String phoneNo = Utils.getPhoneNumber(MainActivity.this);
        String sms = getString(R.string.u_can_use_this_app);

        try {
            //전송
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(phoneNo, null, sms, null, null);
        } catch (Exception e) {
            Toast.makeText(getApplicationContext(), "SMS faild, please try again later!", Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    private boolean requestPermissions(String[] permissionArray) {
        if (permissionArray != null && permissionArray.length > 0) {
            ActivityCompat.requestPermissions(this, permissionArray, REQUEST_PERMISSION);
            return true;
        }
        return false;
    }

    private void setViewBySetting() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                && !Telephony.Sms.getDefaultSmsPackage(MainActivity.this).equals(getPackageName())) {
            /* mBtnShowDialog.setVisibility(View.VISIBLE);
            mTextDefaultApp.setVisibility(View.GONE);*/
        } else {
            /* mBtnShowDialog.setVisibility(View.GONE);
            mTextDefaultApp.setVisibility(View.VISIBLE);*/
        }
    }

    private void goToAnotherApp() {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(Uri.parse("sms:"));
        intent.setType("vnd.android-dir/mms-sms");
        intent.putExtra("address", mRcvTelNum);

        Intent chooser = Intent.createChooser(intent, getString(R.string.app_name));
        if (intent.resolveActivity(getPackageManager()) != null) {
            try {
                startActivity(chooser);
            } catch (Exception ignored) {
                Toast.makeText(getApplicationContext(), "문자를 보낼 수 있는 앱이 없습니다.", Toast.LENGTH_SHORT).show();
            }

        } else {
            Toast.makeText(getApplicationContext(), "문자를 보낼 수 있는 앱이 없습니다.", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadStatics() {
        mProgressBar.setVisibility(View.VISIBLE);
        String phoneNumber = Utils.getPhoneNumber(this);
        RetrofitManager.retrofit(this).create(Client.class)
                .getStatistics(new GettingStatisticsBody(phoneNumber , mPrefManager.getServerToken() , mPrefManager.getUseId() , mPrefManager.getUserPass() , phoneNumber))
                .enqueue(new ApiCallback<Statistics>() {
                    @Override
                    public void onSuccess(Statistics statistics) {
                        mProgressBar.setVisibility(View.GONE);
                        setStatics(statistics);

                        if(statistics.token_res.equals("0")) {
                            AlertDialog.Builder ab = new AlertDialog.Builder(MainActivity.this);
                            ab.setTitle("알림");
                            ab.setMessage("로그인 정보가 변경되었습니다.\n재로그인이 필요합니다.");
                            ab.setCancelable(false);
                            ab.setPositiveButton("확인", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    dialog.dismiss();
                                    new Thread(new Runnable() {
                                        @Override
                                        public void run() {
                                            AppDatabase.getInstance(mContext).getCallMsgDao().deleteAll();
                                        }
                                    }).start();

                                    mPrefManager.setServerToken("");
                                    mPrefManager.setUserId("");
                                    mPrefManager.setUserJson("");
                                    mPrefManager.setToken("");
                                    mPrefManager.setUserPass("");
                                    mPrefManager.setKeyWebLoginToken("");
                                    mPrefManager.setSiteIam("");
                                    mPrefManager.setCardLink("");
                                    mPrefManager.setTopic("");
                                    RetrofitManager.retrofitCall(MainActivity.this);
                                    Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, "");
                                    Utils.PutSharedPreference(MainActivity.this, "MEM_CODE", "");

                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);

                                    Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK3, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK5, false);

                                    Intent intent = new Intent(MainActivity.this, LogInActivity.class);
                                    intent.putExtra("EXPLICIT_LOGOUT", true);
                                    startActivity(intent);

                                    OnlyOneApplication.FinishAct();
                                }
                            });

                            AlertDialog alert = ab.create();

                            if (!alert.isShowing()) {
                                alert.show();
                            }
                        }
                    }

                    @Override
                    public void onFail(int error, String msg) {
                        mProgressBar.setVisibility(View.GONE);
                        Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onTokenError() {
                    }
                });
    }

    @SuppressLint("SetTextI18n")
    private void setStatics(Statistics statics) {
        String todayCountText = NumberFormat.getInstance().format(statics.today) + getString(R.string.unit_sms);
        mTextTodayCount.setText(todayCountText);
        String monthCountText = NumberFormat.getInstance().format(statics.month) + getString(R.string.unit_sms);
        mTextMonthCount.setText(monthCountText);


        try {
            text_total_today_count.setText(NumberFormat.getInstance().format(statics.today + readDailySMSMessage()) + getString(R.string.unit_sms));
            text_total_month_count.setText(NumberFormat.getInstance().format(statics.month + readMonthSMSMessage()) + getString(R.string.unit_sms));
            text_phone_today_count.setText(NumberFormat.getInstance().format(readDailySMSMessage()) + getString(R.string.unit_sms));
            text_phone_month_count.setText(NumberFormat.getInstance().format(readMonthSMSMessage()) + getString(R.string.unit_sms));
        } catch (ParseException e) {
            e.printStackTrace();
        }
        String phoneNumber = Utils.getPhoneNumber(this);
        try {
            String formattedPhoneNumber = phoneNumber.substring(0, 3) + "-";
            formattedPhoneNumber += phoneNumber.substring(3, 7) + "-";
            formattedPhoneNumber += phoneNumber.substring(7);
            mTextPhoneNumber.setText(formattedPhoneNumber);
        } catch (Exception ignored) {
            mTextPhoneNumber.setText(phoneNumber);
        }
    }

    private void showDefaultAppDialog() {
        PreferenceManager.getInstance(getApplicationContext()).setShowMakingDefault(true);
        MessageDialog.showMessage(this, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    String myPackageName = getPackageName();
                    if (!Telephony.Sms.getDefaultSmsPackage(MainActivity.this).equals(myPackageName)) {
                        try {
                            Intent intent = new Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT);
                            intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, myPackageName);
                            startActivityForResult(intent, REQUEST_DEFAULT_APP);
                        } catch (Exception e) {
                            Toast.makeText(getApplicationContext(), "기본 앱 변경을 할 수 없습니다.", Toast.LENGTH_SHORT).show();
                            RealmManager.writeLog(Log.getStackTraceString(e));
                        }
                    }
                }
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        /*if (REQUEST_DEFAULT_APP == requestCode) {
            setViewBySetting();
        }*/
    }

    // Phase 5: @Subscribe 제거, LiveData observe로 이동
    public void receivedRefresh(Refresh refresh) {
        loadStatics();
    }

    // Phase 5: @Subscribe 제거, LiveData observe로 이동
    public void receivedFinish(Finish finish) {
    }

    public static class Refresh {
        public static Refresh newInstance() {
            return new Refresh();
        }
    }

    public static class Finish {
        public static Finish newInstance() {
            return new Finish();
        }
    }

    private boolean tryActivityIntent(Context context, Intent activityIntent) {
        try {
            if (activityIntent.resolveActivity(context.getPackageManager()) != null) {
                startActivity(activityIntent);
                return true;
            }
        } catch (SecurityException e) {
            return false;
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    private String getAppVer() {
        PackageInfo pInfo = null;

        try {
            pInfo = getPackageManager().getPackageInfo(this.getPackageName(), 0);
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }

        return pInfo.versionName;
    }

    @SuppressLint({"Recycle", "SimpleDateFormat"})
    private int readDailySMSMessage() throws ParseException {

        int mCallCout = 0;
        Long now = System.currentTimeMillis();
        Date mDate = new Date(now);
        SimpleDateFormat simpleDate = new SimpleDateFormat("yyyy-MM-dd");
        String nowDay = simpleDate.format(mDate);
        Date date = simpleDate.parse(nowDay);
        String filter = "date>=" + date.getTime();
        ContentResolver cr = getContentResolver();
        Cursor c = cr.query(Telephony.Sms.Sent.CONTENT_URI, null, filter, null, null);

        ContentResolver cr2 = getContentResolver();
        Cursor c2 = cr2.query(Telephony.Mms.Sent.CONTENT_URI, null, filter, null, null);

        ContentResolver cr3 = getContentResolver();
        Cursor c3 = cr3.query(Telephony.Mms.Outbox.CONTENT_URI, null, filter, null, null);


        if (c != null) {
            while (c.moveToNext()) {
                mCallCout++;
            }
        }

        while (c2.moveToNext()) {
            mCallCout++;
        }
        while (c3.moveToNext()) {
            mCallCout++;
        }

        try {
            for (int i = 0; i < sQLiteDBHelperDao.getAllConfigurationVo(date.getTime()).size(); i++) {
                mCallCout++;
            }
        } catch (Exception e) {
        }



        return mCallCout;
    }

    @SuppressLint("Recycle")
    private int readMonthSMSMessage() throws ParseException {

        int mCallCout = 0;
        Long now = System.currentTimeMillis();
        Date mDate = new Date(now);
        SimpleDateFormat simpleDate = new SimpleDateFormat("yyyy-MM");

        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
        Date dateStart = formatter.parse(simpleDate.format(mDate) + "-01" + "T00:00:00");
        String filter = "date>=" + dateStart.getTime();
        ContentResolver cr = getContentResolver();
        Cursor c = cr.query(Telephony.Sms.Sent.CONTENT_URI, null, filter, null, null);

        ContentResolver cr2 = getContentResolver();
        Cursor c2 = cr2.query(Telephony.Mms.Sent.CONTENT_URI, null, filter, null, null);

        ContentResolver cr3 = getContentResolver();
        Cursor c3 = cr3.query(Telephony.Mms.Outbox.CONTENT_URI, null, filter, null, null);

        while (c.moveToNext()) {
            mCallCout++;
        }
        try {
            for (int i = 0; i < sQLiteDBHelperDao.getAllConfigurationVo(dateStart.getTime()).size(); i++) {
                mCallCout++;
            }
        } catch (Exception e) {
        }

        while (c2.moveToNext()) {
            mCallCout++;
        }

        while (c3.moveToNext()) {
            mCallCout++;
        }

        return mCallCout;
    }

    private void deleteDialog() {
        AlertDialog.Builder ab = new AlertDialog.Builder(this);
        ab.setCancelable(false);
        ab.setMessage(getString(R.string.dialog_text4));
        ab.setPositiveButton(getString(R.string.dialog_text5), new DialogInterface.OnClickListener() {
            @SuppressLint("WrongConstant")
            @Override
            public void onClick(DialogInterface dialog, int which) {
                rg_btn1.setChecked(true);
                WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);

                if(wifi.getWifiState() == 3) {
                    if (Build.VERSION.SDK_INT<Build.VERSION_CODES.Q)
                        wifi.setWifiEnabled(false);
                    else
                    {
                        Intent panelIntent = new Intent(Settings.Panel.ACTION_WIFI);
                        startActivityForResult(panelIntent,1);
                    }
                }

                dialog.dismiss();
            }
        });
        ab.setNegativeButton(getString(R.string.term_cancel), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                rg_btn2.setChecked(true);
            }
        });
        ab.show();
    }


    private void setLogout() {

        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .appLogout(new LogoutBody(mPrefManager.getUseId() ,  mPrefManager.getServerToken()))
                .enqueue(new ApiCallback<DefaultResult>() {
                    @RequiresApi(api = Build.VERSION_CODES.M)
                    @Override
                    public void onSuccess(final DefaultResult response) {

                    }

                    @Override
                    public void onFail(int error, String msg) {
                    }

                    @Override
                    public void onTokenError() {
                    }
                });
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private boolean checkPer() {
        boolean result = true;
        for (int i = 0; i < Utils.checkPermissionsCallback(this).length; i++) {
            if (checkSelfPermission(Utils.checkPermissionsCallback(this)[i]) != PackageManager.PERMISSION_GRANTED) {
                result = false;
                break;
            }
        }
        return result;
    }

}
