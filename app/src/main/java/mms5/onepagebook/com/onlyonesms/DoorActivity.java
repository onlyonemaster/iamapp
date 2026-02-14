package mms5.onepagebook.com.onlyonesms;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.core.app.ActivityCompat;

import com.google.firebase.messaging.FirebaseMessaging;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;

import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.SignInBody;
import mms5.onepagebook.com.onlyonesms.api.body.SyncContactBody;
import mms5.onepagebook.com.onlyonesms.api.body.WebLoginCheckBody;
import mms5.onepagebook.com.onlyonesms.api.response.AppVersionResult;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.api.response.LoginResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.dialog.CommonDialog;
import mms5.onepagebook.com.onlyonesms.manager.BatteryOptimizationHelper;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.service.CheckTaskService;
import mms5.onepagebook.com.onlyonesms.service.SMSDetectService;
import mms5.onepagebook.com.onlyonesms.service.SyncContactsService;
import mms5.onepagebook.com.onlyonesms.util.Utils;

/**
 * Created by jeonghopark on 2020/04/25.
 */
public class DoorActivity extends AppCompatActivity implements Constants {

    public static int ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE = 5469;
    private static final int REQUEST_PERMISSION = 120;
    private static final int REQUEST_PHONE_PERMISSION = 121;  // 전화번호 권한 요청 (2026-02-12)
    private static final long VERSION_TAP_TIMEOUT = 1000; // 1초 이내 탭

    private ProgressBar mProgress;
    private AppCompatEditText mEditId;
    private AppCompatEditText mEditPw;
    private AppCompatButton mBtnLogIn;
    private CheckBox mCbAutoLogin;
    private CheckBox mCbWebLogin;
    private PreferenceManager mPrefManager;

    private String mRcvTelNum;
    private boolean mFlagMsgBox;
    private int mResumeCnt;

    private Context mContext;
    private String mID;
    private ArrayList<Long> mContactId = new ArrayList<>();

    // 개발 모드 토글을 위한 변수
    private android.widget.TextView mTvVersion;
    private int mVersionTapCount = 0;
    private long mLastVersionTapTime = 0;

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_door);

        mContext = getApplicationContext();
        mID = getIntent().getStringExtra("ID");


        Intent intent = getIntent();

        if (intent != null) {
            if (intent.getData() != null) {
                mRcvTelNum = intent.getData().getSchemeSpecificPart();
            }
        }

        mProgress = findViewById(R.id.progress);
        mProgress.setVisibility(View.GONE);
        mEditId = findViewById(R.id.edit_id);
        mEditPw = findViewById(R.id.edit_pw);
        mBtnLogIn = findViewById(R.id.login_btn);

        mPrefManager = PreferenceManager.getInstance(getApplicationContext());

        mCbAutoLogin = findViewById(R.id.cb_autologin);
        mCbWebLogin = findViewById(R.id.cb_with_web_login);

        initListeners();
        mCbAutoLogin.setOnClickListener(new CheckBox.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (((CheckBox) v).isChecked()) {
                    Utils.PutSharedPreference(getApplicationContext(), PREF_AUTOLOGIN, 1);
                } else {
                    Utils.PutSharedPreference(getApplicationContext(), PREF_AUTOLOGIN, 0);
                }
            }
        });

        mCbWebLogin.setOnClickListener(new CheckBox.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (((CheckBox) v).isChecked()) {
                    mPrefManager.setKeyWebLoginCheck(1);
                } else {
                    mPrefManager.setKeyWebLoginCheck(0);
                }
            }
        });

        int autoLogin = Utils.GetIntSharedPreference(getApplicationContext(), PREF_AUTOLOGIN);
        if (autoLogin == -1) {
            Utils.PutSharedPreference(getApplicationContext(), PREF_AUTOLOGIN, 1);
            mCbAutoLogin.setChecked(true);
        } else if (autoLogin == 0) {
            mCbAutoLogin.setChecked(false);
        } else if (autoLogin == 1) {
            mCbAutoLogin.setChecked(true);
        }

        int webLogin = mPrefManager.getKeyWebLoginCheck();
        if (webLogin == -1) {
            mPrefManager.setKeyWebLoginCheck(1);
            webLogin = 1;
            mCbWebLogin.setChecked(true);
        } else if (webLogin == 0) {
            mCbWebLogin.setChecked(false);
        } else {
            mCbWebLogin.setChecked(true);
        }
        hideKeyBoard();

        // 버전 정보 표시 및 개발 모드 토글 설정
        mTvVersion = findViewById(R.id.tv_version);
        updateVersionText();
        mTvVersion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleVersionTap();
            }
        });

        mFlagMsgBox = false;
        mResumeCnt = 0;

        Utils.PutSharedPreference(getApplicationContext(), PREF_BADGE_CNT, 0);
        Utils.removeBadge(this);

        if (!Utils.IsEmpty(mRcvTelNum) && !mRcvTelNum.contains("onlyone")) {
            mFlagMsgBox = true;
            goToAnotherApp();
            return;
        }

        if (!Utils.hasUsim(getApplicationContext())) {
            Toast.makeText(getApplicationContext(), R.string.msg_no_usim, Toast.LENGTH_LONG).show();
            finish();
        }

        getAppVersion();

        // ===== 2025-01-22 추가: 배터리 최적화 제외 체크 =====
        BatteryOptimizationHelper.checkAndNotifyBatteryOptimization(this);

        // 기본앱제거, forground service로 구현 by pck
        MainActivity.HAS_TO_SHOW_LOGS = true;
//        startSMSDetectService();
//        if (webLogin == 1) {
//            checkWebLogin();
//        }


    }


    private void getAppVersion() {

        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .getAppVersion()
                .enqueue(new ApiCallback<AppVersionResult>() {
                    @RequiresApi(api = Build.VERSION_CODES.M)
                    @Override
                    public void onSuccess(final AppVersionResult response) {
                        if (Integer.parseInt(response.app_code) > (getVersionInfo(DoorActivity.this))) {
                            AlertDialog.Builder ab = new AlertDialog.Builder(DoorActivity.this);
                            ab.setMessage("최신버전이 있습니다. 앱을 업데이트 후 사용해주세요.");
                            ab.setCancelable(false);
                            ab.setPositiveButton("확인", new DialogInterface.OnClickListener() {
                                @RequiresApi(api = Build.VERSION_CODES.R)
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    dialog.dismiss();
                                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=mms.onepagebook.com.onlyonesms"));
                                    startActivity(intent);

                                    finish();
//                                    if(onsstoreCheckResult(DoorActivity.this)) {
//                                        onsstoreCheck(DoorActivity.this);
//                                    } else {
//                                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://m.onestore.co.kr/mobilepoc/apps/appsDetail.omp?prodId=0000763801"));
//                                        startActivity(intent);
//
//                                        finish();
//                                    }
                                }
                            });

                            ab.show();
                        } else {
                            RequestPermission();
                        }
                    }

                    @Override
                    public void onFail(int error, String msg) {
                    }

                    @Override
                    public void onTokenError() {
                    }
                });
    }

    public int getVersionInfo(Context context) {
        int version = 0;
        PackageInfo packageInfo;

        if (context == null) {
            return 0;
        }
        try {
            packageInfo = context.getApplicationContext()
                    .getPackageManager()
                    .getPackageInfo(context.getApplicationContext().getPackageName(), 0);
            version = packageInfo.versionCode;
        } catch (PackageManager.NameNotFoundException e) {
        }
        return version;
    }

    @RequiresApi(api = Build.VERSION_CODES.R)
    @Override
    protected void onResume() {
        super.onResume();
        mResumeCnt++;
        if (mResumeCnt > 1) {
            if (mFlagMsgBox) finish();
        }

        int webLogin = mPrefManager.getKeyWebLoginCheck();
//        if (webLogin != 0) {
//            checkWebLogin();
//        }
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void RequestPermission() {

        if (!checkPer()) {
            alterDialog();
        } else {
            if (!Utils.IsEmpty(mID)) {
                signInWithoutPw(mID);
            } else {
                autoLogin();
            }
        }

//        if (!Utils.GetBooleanSharedPreference(mContext, PREF_TUTORIAL)) {
//            Intent intent = new Intent(DoorActivity.this , TutorialActivity.class);
//            startActivityForResult(intent , 838);
//            android.support.v7.app.AlertDialog.Builder builder = new android.support.v7.app.AlertDialog.Builder(this);
//            LayoutInflater inflater = this.getLayoutInflater();
//            View dialogView = inflater.inflate(R.layout.overlay_dialog, null);
//            builder.setCancelable(false);
//            builder.setView(dialogView);
//
//            ImageView overlay_img = dialogView.findViewById(R.id.overlay_img);
//            TextView okText = dialogView.findViewById(R.id.ok_text);
//
//
//            Glide.with(this).load("http://www.obmms.net/app/o210521_iamapp_sw1.png").into(overlay_img);
//            final android.support.v7.app.AlertDialog dialog = builder.create();
//            dialog.show();
//
//            okText.setOnClickListener(new View.OnClickListener() {
//                @Override
//                public void onClick(View view) {
//                    dialog.dismiss();
//                    Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
//                    startActivityForResult(intent, ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE);
//                }
//            });
//
//        } else {
//            if (!checkPer()) {
//                alterDialog();
//            }else {
//                showAgreePopupAndAutoLogin();
//            }
//        }
    }

    private void alterDialog() {
        // 2026-02-12: 복잡한 다이얼로그 제거, 연락처 권한만 바로 요청
        final String[] permissionsToRequest = Utils.checkPermissionsLogin(DoorActivity.this);

        if (permissionsToRequest.length > 0) {
            // 권한이 필요하면 바로 시스템 팝업 표시
            ActivityCompat.requestPermissions(DoorActivity.this, permissionsToRequest, REQUEST_PERMISSION);
        } else {
            // 권한이 이미 있으면 자동 로그인 진행
            if (!Utils.IsEmpty(mID)) {
                signInWithoutPw(mID);
            } else {
                autoLogin();
            }
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 838 && resultCode == RESULT_OK) {
            if (!checkPer()) {
                alterDialog();
            }
        }
        if (requestCode == ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE) {
            if (isSystemAlertGranted()) {
                goToHomeActivity();
            } else {
                Intent intent = new Intent(this, TutorialOverlayActivity.class);
                startActivityForResult(intent, ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE);
//                Intent intent = new Intent(this , TutorialOverlayActivity.class);
//                startActivityForResult(intent, ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE);
            }
        }

        if (requestCode == 7727 && resultCode == RESULT_OK) {
            if (data != null) {
                String id = data.getStringExtra("ID");
                String pw = data.getStringExtra("PW");
                mEditId.setText(id);
                mEditPw.setText(pw);

                mBtnLogIn.performClick();
            }
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private boolean checkPer() {
        boolean result = true;
        for (int i = 0; i < Utils.checkPermissionsLogin(this).length; i++) {
            if (checkSelfPermission(Utils.checkPermissionsLogin(this)[i]) != PackageManager.PERMISSION_GRANTED) {
                result = false;
                break;
            }
        }
        return result;
    }

    public boolean isSystemAlertGranted() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

    private boolean requestPermissions(String[] permissionArray) {
        if (permissionArray != null && permissionArray.length > 0) {
            return true;
        }
        return false;
    }

    private void initListeners() {
        mBtnLogIn.setOnClickListener(new View.OnClickListener() {
            @RequiresApi(api = Build.VERSION_CODES.R)
            @Override
            public void onClick(View v) {

                alterPhoneDialog();
            }
        });

        findViewById(R.id.tv_privacy_policy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(RetrofitManager.BASE_URL + "/m/privacy.php"));
                startActivity(intent);
            }
        });

        findViewById(R.id.iv_menu).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DoorActivity.this, LogActivity.class));
            }
        });

        findViewById(R.id.tv_join).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DoorActivity.this, WebViewActivity.class);
                startActivityForResult(intent, 7727);
//                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(RetrofitManager.BASE_URL+"/iam/join.php"));
//                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://tinyurl.com/2portfk2"));
//                startActivity(intent);
            }
        });

        findViewById(R.id.tv_find).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(RetrofitManager.BASE_URL + "/m/search_id.php"));
                startActivity(intent);
            }
        });
    }

    // 기본앱제거, forground service로 구현 by pck
    private void startSMSDetectService() {
        Intent serviceIntent = new Intent(getApplicationContext(), SMSDetectService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }

    private boolean isAllValidInput() {
        if (TextUtils.isEmpty(mEditId.getText().toString())) {
            Toast.makeText(getApplicationContext(), R.string.msg_please_type_id, Toast.LENGTH_SHORT).show();
            return false;
        } else if (TextUtils.isEmpty(mEditPw.getText().toString())) {
            Toast.makeText(getApplicationContext(), R.string.msg_please_type_pw, Toast.LENGTH_SHORT).show();
            return false;
        }

        RetrofitManager.cleanRetrofit();

        return true;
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
        } else if (requestCode == REQUEST_PHONE_PERMISSION) {
            // 2026-02-12: 전화번호 권한 요청 결과 처리
            boolean allGranted = true;
            for (int grantResult : grantResults) {
                if (grantResult != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }

            if (allGranted) {
                // 권한이 모두 허용되면 로그인 진행
                signIn(mEditId.getText().toString(), mEditPw.getText().toString());
            } else {
                // 권한이 거부되면 로그인 불가 안내
                Toast.makeText(getApplicationContext(),
                    "전화번호 권한이 거부되어 로그인할 수 없습니다.",
                    Toast.LENGTH_LONG).show();
            }
        }
    }

    private void showAgreePopupAndAutoLogin() {
        String currentAppVersion = Utils.getAppVersion(this);
        if (!TextUtils.isEmpty(mPrefManager.getVersion()) && !currentAppVersion.equals(mPrefManager.getVersion())) {
            mPrefManager.clear(getClass().getSimpleName() , this);
            mPrefManager.setVersion(currentAppVersion);
        }

        if (!mPrefManager.getAgreeWithPolicy()) {
            AlertDialog.Builder ab = new AlertDialog.Builder(this);
            ab.setMessage(readPrivacyFile());
            ab.setPositiveButton(getString(R.string.term_agree), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    mPrefManager.setAgreeWithPolicy(true);

                    if (!Utils.IsEmpty(mID)) {
                        signInWithoutPw(mID);
                    } else {
                        autoLogin();
                    }
                }
            });
            ab.setNegativeButton(getString(R.string.term_cancel), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    mPrefManager.setAgreeWithPolicy(false);
                    finish();
                }
            });
            ab.show();
        } else {
            if (!Utils.IsEmpty(mID)) {
                signInWithoutPw(mID);
            } else {
                autoLogin();
            }
        }
    }

    private void autoLogin() {
        // Auto login
        String userJson = mPrefManager.getUseJson();
        if (Utils.GetIntSharedPreference(mContext, PREF_AUTOLOGIN) == 1) {
            if (!TextUtils.isEmpty(userJson) && !TextUtils.isEmpty(mPrefManager.getToken())) {
                try {
                    UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                    if (!TextUtils.isEmpty(userInfo.id) && !TextUtils.isEmpty(userInfo.pw)) {
                        signIn(userInfo.id, userInfo.pw);
                    } else if (!TextUtils.isEmpty(userInfo.id) && TextUtils.isEmpty(userInfo.pw)) {
                        signInWithoutPw(userInfo.id);
                    } else {
                        mPrefManager.clear(getClass().getSimpleName() , this);
                    }
                } catch (Exception ignored) {
                    mPrefManager.clear(getClass().getSimpleName(), this);
                }
            }
        } else {
            if (!TextUtils.isEmpty(userJson)) {
                UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                if (!TextUtils.isEmpty(userInfo.id)) {
                    mEditId.setText(userInfo.id);
                    mEditId.setSelection(userInfo.id.length());
                }
            }
        }
    }

    private void checkWebLogin() {

        try {
            String webLoginToken = PreferenceManager.getInstance(this).getKeyWebLoginToken();
            if (webLoginToken != "") {
                goToHomeActivity();
                return;
            }

            final String phoneNumber = Utils.getPhoneNumber(this);
            String formattedPhoneNumber = phoneNumber.substring(0, 3) + "-";
            formattedPhoneNumber += phoneNumber.substring(3, 7) + "-";
            formattedPhoneNumber += phoneNumber.substring(7);
            final String fNumber = formattedPhoneNumber;
            final String memID = Utils.IsEmpty(mID) ? "" : mID;
            final String version = Utils.getAppVersion(this);
            final String telecom = Utils.getTelecom(this);
            final String model = Utils.getDeviceModel();

            if (TextUtils.isEmpty(PreferenceManager.getInstance(this).getToken())) {
                FirebaseMessaging.getInstance().getToken()
                        .addOnCompleteListener(task -> {
                            if (!task.isSuccessful()) {
                                return;
                            }

                            String token = task.getResult();
                            RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                                    .webLoginCheck(new WebLoginCheckBody(fNumber, mPrefManager.getServerToken(), memID, telecom, model, version))
                                    .enqueue(new ApiCallback<LoginResult>() {
                                        @Override
                                        public void onSuccess(LoginResult response) {
                                            RealmManager.writeLog("WebLogin Check success");
                                            handleWebLogInCheckResult(response, phoneNumber, token, response.mem_token , response.topics);
                                            Utils.PutSharedPreference(DoorActivity.this, "MEM_CODE", response.mem_code);
                                        }

                                        @Override
                                        public void onFail(int error, String msg) {
                                            RealmManager.writeLog("WebLogin Check Fail:" + msg);
                                            return;
                                        }

                                        @Override
                                        public void onTokenError() {
                                        }
                                    });
                        });

            } else {
                final String token = PreferenceManager.getInstance(this).getToken();
                // check web login
                RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                        .webLoginCheck(new WebLoginCheckBody(formattedPhoneNumber, mPrefManager.getServerToken(), memID, telecom, model, version))
                        .enqueue(new ApiCallback<LoginResult>() {
                            @Override
                            public void onSuccess(LoginResult response) {
                                RealmManager.writeLog("WebLogin Check success");
                                handleWebLogInCheckResult(response, phoneNumber, token, response.mem_token , response.topics);
                                Utils.PutSharedPreference(DoorActivity.this, "MEM_CODE", response.mem_code);
                            }

                            @Override
                            public void onFail(int error, String msg) {
                                RealmManager.writeLog("WebLogin Check Fail:" + msg);
                                return;
                            }

                            @Override
                            public void onTokenError() {
                            }
                        });
            }
        } catch (Exception e) {

        }

    }

    private void handleWebLogInCheckResult(LoginResult response, String num, String fToken, String mem_token ,  List<String> topics) {
        RealmManager.writeLog("id:" + response.mem_id);
        RealmManager.writeLog("password:" + response.mem_pass);
        RealmManager.writeLog("phone:" + response.mem_phone);
        RealmManager.writeLog("token:" + response.mem_token);

        if (LoginResult.LOGIN.equals(response.status)) {
            //웹로그인
            UserInfo userInfo = new UserInfo(response.mem_id, "");
            mPrefManager.setUserPass(userInfo.pw);
            mPrefManager.setUserId(userInfo.id);
            mPrefManager.setSiteIam(response.site_iam);
            mPrefManager.setCardLink(response.card_link);
            mPrefManager.setUserJson(GsonManager.getGson().toJson(userInfo));
            mPrefManager.setToken(fToken);
            mPrefManager.setServerToken(mem_token);
            mPrefManager.setKeyWebLoginToken(response.mem_token);


            if(!mPrefManager.getTopics().isEmpty()) {
                for (String item : mPrefManager.getTopics()) {
                    FirebaseMessaging.getInstance().unsubscribeFromTopic(item)
                            .addOnCompleteListener(unsubscribeTask -> {
                            });
                }
            }
            mPrefManager.setTopics(topics);

            RealmManager.writeLog("token:" + response.mem_token);
            Utils.PutSharedPreference(getApplicationContext(), "ID", userInfo.id);
            CheckTaskService.start(getApplicationContext());
            SyncContactsService.enqueue(getApplicationContext());
            if (!SyncContactsService.getRunning()) {
                SyncContactsService.enqueue(getApplicationContext());
            } else {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        syncContacts();

                    }
                }).start();

            }

            // goToMainActivity();
            goToHomeActivity();
        }
    }

    private void signIn(final String id, final String pw) {
        mBtnLogIn.setEnabled(false);
        mProgress.setVisibility(View.VISIBLE);

        final String phoneNumber = Utils.getPhoneNumber(this);
        final String version = Utils.getAppVersion(this);
        final String telecom = Utils.getTelecom(this);
        final String model = Utils.getDeviceModel();

        if (TextUtils.isEmpty(PreferenceManager.getInstance(this).getToken())) {
            FirebaseMessaging.getInstance().getToken()
                    .addOnCompleteListener(task -> {
                        if (!task.isSuccessful()) {
                            return;
                        }

                        String token = task.getResult();
                        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                                .signIn(new SignInBody(id, pw, phoneNumber, telecom, model, version, token))
                                .enqueue(new ApiCallback<DefaultResult>() {
                                    @Override
                                    public void onSuccess(DefaultResult response) {
                                        mBtnLogIn.setEnabled(true);
                                        mProgress.setVisibility(View.GONE);
                                        handleLogInResult(response.result, new UserInfo(id, pw), token, response.mem_token , response.site_iam , response.card_link , response.topics);
                                        Utils.PutSharedPreference(DoorActivity.this, "MEM_CODE", response.mem_code);
                                    }

                                    @Override
                                    public void onFail(int error, String msg) {
                                        Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
                                        mBtnLogIn.setEnabled(true);
                                        mProgress.setVisibility(View.GONE);
                                    }

                                    @Override
                                    public void onTokenError() {
                                    }
                                });

                    });
        } else {
            final String token = PreferenceManager.getInstance(this).getToken();


            RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                    .signIn(new SignInBody(id, pw, phoneNumber, telecom, model, version, token))
                    .enqueue(new ApiCallback<DefaultResult>() {
                        @Override
                        public void onSuccess(DefaultResult response) {
                            mBtnLogIn.setEnabled(true);
                            mProgress.setVisibility(View.GONE);
                            handleLogInResult(response.result, new UserInfo(id, pw), token, response.mem_token , response.site_iam , response.card_link , response.topics);
                            Utils.PutSharedPreference(DoorActivity.this, "MEM_CODE", response.mem_code);
                        }

                        @Override
                        public void onFail(int error, String msg) {
                            Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
                            mBtnLogIn.setEnabled(true);
                            mProgress.setVisibility(View.GONE);
                        }

                        @Override
                        public void onTokenError() {
                        }
                    });
        }
    }

    private void signInWithoutPw(final String id) {
        mBtnLogIn.setEnabled(false);
        mProgress.setVisibility(View.VISIBLE);

        final String phoneNumber = Utils.getPhoneNumber(this);
        final String version = Utils.getAppVersion(this);
        final String telecom = Utils.getTelecom(this);
        final String model = Utils.getDeviceModel();

        if (TextUtils.isEmpty(PreferenceManager.getInstance(this).getToken())) {
            FirebaseMessaging.getInstance().getToken()
                    .addOnCompleteListener(task -> {
                        if (!task.isSuccessful()) {
                            return;
                        }

                        String token = task.getResult();
                        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                                .signInWithoutPw(new SignInBody(id, "", phoneNumber, telecom, model, version, token))
                                .enqueue(new ApiCallback<DefaultResult>() {
                                    @Override
                                    public void onSuccess(DefaultResult response) {
                                        mBtnLogIn.setEnabled(true);
                                        mProgress.setVisibility(View.GONE);
                                        handleLogInResult(response.result, new UserInfo(id, ""), token, response.mem_token , response.site_iam , response.card_link , response.topics);
                                        Utils.PutSharedPreference(DoorActivity.this, "MEM_CODE", response.mem_code);
                                    }

                                    @Override
                                    public void onFail(int error, String msg) {
                                        Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
                                        mBtnLogIn.setEnabled(true);
                                        mProgress.setVisibility(View.GONE);
                                    }

                                    @Override
                                    public void onTokenError() {
                                    }
                                });
                    });
        } else {
            final String token = PreferenceManager.getInstance(this).getToken();
            RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                    .signInWithoutPw(new SignInBody(id, "", phoneNumber, telecom, model, version, token))
                    .enqueue(new ApiCallback<DefaultResult>() {
                        @Override
                        public void onSuccess(DefaultResult response) {
                            mBtnLogIn.setEnabled(true);
                            mProgress.setVisibility(View.GONE);
                            handleLogInResult(response.result, new UserInfo(id, ""), token, response.mem_token , response.site_iam, response.card_link , response.topics);
                            Utils.PutSharedPreference(DoorActivity.this, "MEM_CODE", response.mem_code);
                        }

                        @Override
                        public void onFail(int error, String msg) {
                            Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
                            mBtnLogIn.setEnabled(true);
                            mProgress.setVisibility(View.GONE);
                        }

                        @Override
                        public void onTokenError() {
                        }
                    });
        }
    }


    private void handleLogInResult(String result, UserInfo userInfo, String token, String server_token, String site_iam, String cardLink , List<String> topics) {
        RealmManager.writeLog("Sign in result: " + result);
        RealmManager.writeLog("Firebase token: " + token);
        mPrefManager.clear(getClass().getSimpleName() , this);

        if (DefaultResult.RESULT_0.equals(result)) {
            //로그인 성공
            Toast.makeText(getApplicationContext(), R.string.msg_success_to_log_in, Toast.LENGTH_SHORT).show();
            mPrefManager.setUserId(userInfo.id);
            mPrefManager.setUserPass(userInfo.pw);
            mPrefManager.setUserJson(GsonManager.getGson().toJson(userInfo));
            mPrefManager.setToken(token);
            mPrefManager.setSiteIam(site_iam);
            mPrefManager.setCardLink(cardLink);
            mPrefManager.setServerToken(server_token);
            mPrefManager.setKeyWebLoginToken("auth_success");

            if(!mPrefManager.getTopics().isEmpty()) {
                for (String item : mPrefManager.getTopics()) {
                    FirebaseMessaging.getInstance().unsubscribeFromTopic(item)
                            .addOnCompleteListener(unsubscribeTask -> {
                            });
                }
            }
            mPrefManager.setTopics(topics);

            Utils.PutSharedPreference(getApplicationContext(), "ID", userInfo.id);

            CheckTaskService.start(getApplicationContext());
            SyncContactsService.enqueue(getApplicationContext());
            if (!SyncContactsService.getRunning()) {
                SyncContactsService.enqueue(getApplicationContext());
            } else {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        syncContacts();

                    }
                }).start();

            }

            goOverlay();
        } else {
            //로그인 실패
            if (DefaultResult.RESULT_1.equals(result)) {
                Toast.makeText(getApplicationContext(), R.string.msg_fail_to_log_in_1, Toast.LENGTH_SHORT).show();
            } else if (DefaultResult.RESULT_2.equals(result)) {
                Toast.makeText(getApplicationContext(), R.string.msg_fail_to_log_in_2, Toast.LENGTH_SHORT).show();
            } else if (DefaultResult.RESULT_3.equals(result)) {
                Toast.makeText(getApplicationContext(), R.string.msg_fail_to_log_in_3, Toast.LENGTH_SHORT).show();
            } else if (DefaultResult.RESULT_4.equals(result)) {
                Toast.makeText(getApplicationContext(), R.string.msg_fail_to_log_in_4, Toast.LENGTH_SHORT).show();
            } else if (DefaultResult.RESULT_5.equals(result)) {
                Toast.makeText(getApplicationContext(), R.string.msg_fail_to_log_in_5, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getApplicationContext(), R.string.msg_fail_to_log_in, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void goToHomeActivity() {
        if (isSystemAlertGranted()) {
            Intent i = new Intent(this, HomeActivity.class);
            i.putExtra(EXTRA_RCV_TEL_NUM, mRcvTelNum);
            startActivity(i);
            finish();
        } else {

            alterOverlayDialog();
        }

    }

    private void goOverlay() {
        if (isSystemAlertGranted()) {
            goToHomeActivity();
        } else {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE);
//            Intent intent = new Intent(this , TutorialOverlayActivity.class);
//            startActivityForResult(intent, ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE);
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

    private String readPrivacyFile() {
        StringBuilder privacy = new StringBuilder();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(getAssets().open("private_privacy_v2.txt"), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                privacy.append(line);
                privacy.append("\n");
            }
        } catch (IOException ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }
        return privacy.toString();
    }

    private void hideKeyBoard() {
        if (getCurrentFocus() != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
            }
        }
    }

    private void alterPhoneDialog() {

        String message = "아이엠 앱은 폰문자발송, 콜백문자발송,데일리문자발송, 퍼널문자발송, PC와 폰의 연동관리, 발송통계관리, 종이명함 촬영, AI명함 분석, 명함내용의 휴대폰 등록관리 등의 기능을 사용하기 위해서 PC와 휴대폰의 전화번호 동기화와 저장기능을 위해 전화번호와 연락처 수집이 필요하므로 동의를 구합니다.";

        AlertDialog.Builder ab = new AlertDialog.Builder(this);
        ab.setCancelable(false);
        ab.setMessage(message);
        ab.setTitle("PC와 휴대폰 동기화를 위한 연락처 주소록 업로드 알림");
        ab.setNegativeButton("취소", new DialogInterface.OnClickListener() {

            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.dismiss();
            }
        });
        ab.setPositiveButton("동의", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.dismiss();
                hideKeyBoard();

                if (isAllValidInput()) {
                    // 2026-02-12: 분산 권한 요청 - 로그인 시 전화번호 권한 체크
                    checkAndRequestPhonePermission();
                }
            }
        });

        AlertDialog alert = ab.create();

        if (!alert.isShowing()) {
            alert.show();
        }

    }

    /**
     * 전화번호 권한 체크 및 요청 (2026-02-12)
     * Google Play 정책: 시스템 권한 팝업으로 충분, 커스텀 다이얼로그 제거
     */
    private void checkAndRequestPhonePermission() {
        if (Utils.hasPhonePermissions(this)) {
            // 권한이 있으면 바로 로그인
            signIn(mEditId.getText().toString(), mEditPw.getText().toString());
        } else {
            // 권한이 없으면 바로 시스템 권한 요청 (커스텀 다이얼로그 제거)
            String[] permissions = Utils.checkPhonePermissions(DoorActivity.this);
            if (permissions.length > 0) {
                ActivityCompat.requestPermissions(
                    DoorActivity.this,
                    permissions,
                    REQUEST_PHONE_PERMISSION
                );
            }
        }
    }

    private void alterOverlayDialog() {

        String message = "아이앰플랫폼이 다른 앱 위에 표시가 비활성상태입니다.\n활성화 후 사용해 주세요.";

        AlertDialog.Builder ab = new AlertDialog.Builder(this);
        ab.setCancelable(false);
        ab.setMessage(message);
        ab.setTitle("알림");
        ab.setPositiveButton("확인", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.dismiss();
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE);
            }
        });

        AlertDialog alert = ab.create();

        if (!alert.isShowing()) {
            alert.show();
        }

    }

    private void syncContacts() {
        String contactsByGroup;
        try {
            contactsByGroup = getPhoneNumsbyGroups();
        } catch (Exception ignored) {
            contactsByGroup = "[\"Can not get phone numbers\"]";
        }

        try {
            String phoneNumber = Utils.getPhoneNumber(getApplicationContext());

            // 2026-02-12: 전화번호 권한 체크 - 권한이 없으면 동기화 건너뛰기
            if (TextUtils.isEmpty(phoneNumber)) {
                RealmManager.writeLog("syncContacts: 전화번호 권한 없음, 동기화 건너뛰기");
                return;
            }

            String id = Utils.GetStringSharedPreference(getApplicationContext(), "ID");

            DefaultResult response = RetrofitManager.retrofit(getApplicationContext())
                    .create(Client.class)
                    .syncContacts(new SyncContactBody(phoneNumber, contactsByGroup, id, mPrefManager.getServerToken(), phoneNumber))
                    .execute()
                    .body();

            if (response != null) {
                if (DefaultResult.RESULT_0.equals(response.result)) {
                    PreferenceManager.getInstance(getApplicationContext())
                            .setContactsUpdatedAt(Calendar.getInstance().getTimeInMillis());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SuppressLint("Range")
    private String getPhoneNumsbyGroups() {
        StringBuilder contacts = new StringBuilder("[");
        mContactId.clear();
        Uri uri = ContactsContract.Groups.CONTENT_URI;
        final String[] GROUP_PROJECTION = new String[]{ContactsContract.Groups._ID, ContactsContract.Groups.TITLE};
        Cursor c = getContentResolver().query(uri, GROUP_PROJECTION, null, null, ContactsContract.Groups.TITLE);
        if (c != null) {
            while (c.moveToNext()) {

                String id = c.getString(c.getColumnIndex(ContactsContract.Groups._ID));
                String gTitle = (c.getString(c.getColumnIndex(ContactsContract.Groups.TITLE)));

                if (gTitle.contains("Group:")) {
                    gTitle = gTitle.substring(gTitle.indexOf("Group:") + 6).trim();
                } else if (gTitle.contains("Favorite_")) {
                    gTitle = "Favorites";
                } else if (gTitle.contains("Starred in Android") || gTitle.contains("My Contacts")) {
                    //continue;
                    gTitle = "MyContacts";
                }
                contacts.append(getContactsByGroupId(gTitle, id));
            }

            c.close();
            contacts.append("{\"NO_GROUP\":" + getNoGroupContacts() + "}");

            contacts.append("]");
        }
        return contacts.toString();
    }

    @SuppressLint("Range")
    private String getContactsByGroupId(String groupName, String groupId) {
        StringBuilder contacts = new StringBuilder();
        String[] cProjection = {
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.GroupMembership.CONTACT_ID
        };
        Cursor gc = getContentResolver().query(
                ContactsContract.Data.CONTENT_URI,
                cProjection,
                ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID + "= ?" + " AND " +
                        ContactsContract.CommonDataKinds.GroupMembership.MIMETYPE + "='" +
                        ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE + "'",
                new String[]{groupId}, null);
        if (gc != null && gc.moveToFirst()) {
            contacts.append("{\"" + groupName + "\":[");
            do {
                String name = gc.getString(gc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                long contactId = gc.getLong(gc.getColumnIndex(ContactsContract.CommonDataKinds.GroupMembership.CONTACT_ID));
                mContactId.add(contactId);
                Cursor cc = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=" + contactId,
                        null,
                        null);
                if (cc != null) {
                    if (cc.moveToFirst()) {
                        String phoneNumber = "";
                        do {
                            phoneNumber = cc.getString(cc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER));
                            //MLog.i(groupName, name,  phoneNumber);
                            contacts.append("{\"" + name + "\":\"" + phoneNumber + "\"},");
                        } while (cc.moveToNext());

                    }
                    cc.close();
                }
            } while (gc.moveToNext());
            gc.close();
            contacts.setLength(contacts.length() - 1);
            contacts.append("]},");
        }

        return contacts.toString();
    }

    private String getNoGroupContacts() {
        Uri uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;
        String[] projection = new String[]{
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
        };

        String[] selectionArgs = new String[]{};
        String sortOrder = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC";
        Cursor c = getContentResolver().query(uri, projection, null, selectionArgs, sortOrder);
        StringBuilder contacts = new StringBuilder("[");
        if (c != null) {
            if (c.moveToFirst()) {
                do {
                    long contactID = c.getLong(0);
                    String number = c.getString(1).replace("-", "").replace("+82", "0").replace(" ", "");
                    String name = c.getString(2);
                    if (mContactId.contains(contactID)) {
                        continue;
                    }
                    contacts.append("{\"" + name + "\":\"" + number + "\"},");

                } while (c.moveToNext());
                contacts.setLength(contacts.length() - 1);
            }
            c.close();
        }
        contacts.append("]");
        return contacts.toString();
    }

    @RequiresApi(api = Build.VERSION_CODES.R)
    public void onsstoreCheck(Context context) {
        HashMap<String, Boolean> appInfo = new HashMap<String, Boolean>();
        try {

            switch (getStateUsim(this)) {
                case "LG": {
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("android.lgt.appstore");
                        appInfo.put("LG", true);
                    } catch (Exception e) {
                        appInfo.put("LG", false);
                    }

                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.lguplus.appstore");
                        appInfo.put("LGU", true);
                    } catch (Exception e) {
                        appInfo.put("LGU", false);
                    }
                    break;
                }

                case "SKT": {
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.skt.skaf.A000Z00040");
                        appInfo.put("SKT", true);
                    } catch (Exception e) {
                        appInfo.put("SKT", false);
                    }
                    break;
                }

                case "KT": {
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.kt.olleh.storefront");
                        appInfo.put("KT", true);
                    } catch (Exception e) {
                        appInfo.put("KT", false);
                    }
                    break;
                }
                default: {
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("android.lgt.appstore");
                        appInfo.put("LG", true);
                    } catch (Exception e) {
                        appInfo.put("LG", false);
                    }

                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.lguplus.appstore");
                        appInfo.put("LGU", true);
                    } catch (Exception e) {
                        appInfo.put("LGU", false);
                    }
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.skt.skaf.A000Z00040");
                        appInfo.put("SKT", true);
                    } catch (Exception e) {
                        appInfo.put("SKT", false);
                    }
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.kt.olleh.storefront");
                        appInfo.put("KT", true);
                    } catch (Exception e) {
                        appInfo.put("KT", false);
                    }
                    break;
                }
            }

            try {

                String keyCheck = "";
                for (String strKey : appInfo.keySet()) {
                    Boolean strValue = appInfo.get(strKey);
                    if (strValue) {
                        keyCheck = strKey;
                    }
                }

                int appStatus = -1;
                String packNme = "";
                switch (keyCheck) {
                    case "LG": {
                        appStatus = context.getPackageManager().getApplicationEnabledSetting("android.lgt.appstore");
                        packNme = "android.lgt.appstore";
                        break;

                    }
                    case "SKT": {
                        appStatus = context.getPackageManager().getApplicationEnabledSetting("com.skt.skaf.A000Z00040");
                        packNme = "com.skt.skaf.A000Z00040";
                        break;
                    }
                    case "LGU": {
                        appStatus = context.getPackageManager().getApplicationEnabledSetting("com.lguplus.appstore");
                        packNme = "com.lguplus.appstore";
                        break;
                    }
                    case "KT": {
                        appStatus = context.getPackageManager().getApplicationEnabledSetting("com.kt.olleh.storefront");
                        packNme = "com.kt.olleh.storefront";
                        break;
                    }
                }
                if (appStatus == 3) {
                    AlertDialog.Builder ab = new AlertDialog.Builder(this);
                    ab.setCancelable(false);
                    ab.setMessage("꼭읽어주세요. \n" +
                            "원스토어가 사용중지된 상태이니 아래 절차대로 진행해주세요. \n" +
                            "1. 아래 '확인' 클릭후  '사용'으로 변경\n" +
                            "2. 변경후 '뒤로가기'하여 계속 설치\n" +
                            "3. IAM앱 로그인창에서 회원가입");
                    ab.setTitle("알림");
                    ab.setNegativeButton("취소", new DialogInterface.OnClickListener() {

                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            dialog.dismiss();
                        }
                    });
                    String finalPackNme = packNme;
                    ab.setPositiveButton("확인", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            dialog.dismiss();

                            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                            intent.addCategory(Intent.CATEGORY_DEFAULT);
                            intent.setData(Uri.parse("package:" + finalPackNme));
                            startActivity(intent);
                        }
                    });

                    AlertDialog alert = ab.create();

                    if (!alert.isShowing()) {
                        alert.show();
                    }

                }

            } catch (Exception e) {

            }

        } catch (Exception e) {
        }
    }


    @RequiresApi(api = Build.VERSION_CODES.R)
    public Boolean onsstoreCheckResult(Context context) {
        HashMap<String, Boolean> appInfo = new HashMap<String, Boolean>();
        try {

            switch (getStateUsim(this)) {
                case "LG": {
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("android.lgt.appstore");
                        appInfo.put("LG", true);
                    } catch (Exception e) {
                        appInfo.put("LG", false);
                    }

                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.lguplus.appstore");
                        appInfo.put("LGU", true);
                    } catch (Exception e) {
                        appInfo.put("LGU", false);
                    }
                    break;
                }

                case "SKT": {
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.skt.skaf.A000Z00040");
                        appInfo.put("SKT", true);
                    } catch (Exception e) {
                        appInfo.put("SKT", false);
                    }
                    break;
                }

                case "KT": {
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.kt.olleh.storefront");
                        appInfo.put("KT", true);
                    } catch (Exception e) {
                        appInfo.put("KT", false);
                    }
                    break;
                }
                default: {
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("android.lgt.appstore");
                        appInfo.put("LG", true);
                    } catch (Exception e) {
                        appInfo.put("LG", false);
                    }

                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.lguplus.appstore");
                        appInfo.put("LGU", true);
                    } catch (Exception e) {
                        appInfo.put("LGU", false);
                    }
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.skt.skaf.A000Z00040");
                        appInfo.put("SKT", true);
                    } catch (Exception e) {
                        appInfo.put("SKT", false);
                    }
                    try {
                        int appUseCheck = context.getPackageManager().getApplicationEnabledSetting("com.kt.olleh.storefront");
                        appInfo.put("KT", true);
                    } catch (Exception e) {
                        appInfo.put("KT", false);
                    }
                    break;
                }
            }

            try {

                String keyCheck = "";
                for (String strKey : appInfo.keySet()) {
                    Boolean strValue = appInfo.get(strKey);
                    if (strValue) {
                        keyCheck = strKey;
                    }
                }

                int appStatus = -1;
                String packNme = "";
                switch (keyCheck) {
                    case "LG": {
                        appStatus = context.getPackageManager().getApplicationEnabledSetting("android.lgt.appstore");
                        packNme = "android.lgt.appstore";
                        break;

                    }
                    case "SKT": {
                        appStatus = context.getPackageManager().getApplicationEnabledSetting("com.skt.skaf.A000Z00040");
                        packNme = "com.skt.skaf.A000Z00040";
                        break;
                    }
                    case "LGU": {
                        appStatus = context.getPackageManager().getApplicationEnabledSetting("com.lguplus.appstore");
                        packNme = "com.lguplus.appstore";
                        break;
                    }
                    case "KT": {
                        appStatus = context.getPackageManager().getApplicationEnabledSetting("com.kt.olleh.storefront");
                        packNme = "com.kt.olleh.storefront";
                        break;
                    }
                }
                if (appStatus == 3) {
                    return true;
                } else {
                    return false;
                }

            } catch (Exception e) {
                return false;
            }

        } catch (Exception e) {
            return false;
        }
    }

    @SuppressLint("MissingPermission")
    public String getStateUsim(Context ctx) {
        String src = null;
        String com = null;
        TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
        src = tm.getLine1Number();
        com = tm.getSimOperator();

        //유심 유무 확인
        if (tm.getSimState() == TelephonyManager.SIM_STATE_ABSENT) {
            //USIM 확인 안됨
        }
        if (com == null && com.length() <= 0) {
            //통신사 조회 안됨
        }
        String ret_operator = "";
        //Operator Error(Other)
        if (com.equals("45008")) {
            ret_operator = "KT";
        } else if (com.equals("45005") || com.equals("45002")) {
            ret_operator = "SKT";
        } else if (com.equals("45006")) {
            ret_operator = "LG";
        } else {
            ret_operator = "other";
        }
        return ret_operator;
    }

    /**
     * 버전 텍스트 업데이트
     */
    private void updateVersionText() {
        String version = Utils.getAppVersion(this);
        String text = "버전: " + version;

        if (mPrefManager.isDevMode()) {
            text += " [개발환경 모드]";
        }

        mTvVersion.setText(text);
    }

    /**
     * 버전 텍스트 탭 처리 (1초 이내 3회 탭 시 개발 모드 토글)
     */
    private void handleVersionTap() {
        long currentTime = System.currentTimeMillis();

        // 이전 탭으로부터 1초 이상 경과했으면 카운트 초기화
        if (currentTime - mLastVersionTapTime > VERSION_TAP_TIMEOUT) {
            mVersionTapCount = 0;
        }

        mVersionTapCount++;
        mLastVersionTapTime = currentTime;

        // 3회 탭 감지
        if (mVersionTapCount >= 3) {
            // 개발 모드 토글
            boolean newDevMode = !mPrefManager.isDevMode();
            mPrefManager.setDevMode(newDevMode);

            // 버전 텍스트 업데이트
            updateVersionText();

            // Toast 메시지
            String message = newDevMode ? "개발 서버로 연결됩니다." : "운영 서버로 연결됩니다.";
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

            // RetrofitManager 재초기화
            RetrofitManager.retrofitCall(getApplicationContext());

            // 카운트 초기화
            mVersionTapCount = 0;
            mLastVersionTapTime = 0;
        }
    }

}

