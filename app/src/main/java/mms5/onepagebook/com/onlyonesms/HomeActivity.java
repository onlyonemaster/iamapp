package mms5.onepagebook.com.onlyonesms;

import static mms5.onepagebook.com.onlyonesms.common.Constants.EXTRA_FROM_DOOR;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CB_AUTO_MSG;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CB_AUTO_MSG2;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CB_AUTO_MSG3;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CB_MSG_CREATE_DATE;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CHECK1;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CHECK2;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CHECK3;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CHECK4;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_CHECK5;
import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_SHORT_CARD_URL;

import java.io.ByteArrayInputStream;

import android.Manifest;
import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DownloadManager;
import android.app.role.RoleManager;
import android.content.ActivityNotFoundException;
import android.content.ContentProviderOperation;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Parcelable;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.telephony.SmsManager;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.CookieSyncManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.text.HtmlCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.messaging.FirebaseMessaging;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Random;

import mms5.call.CallUtils;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CardGetBody;
import mms5.onepagebook.com.onlyonesms.api.body.LogoutBody;
import mms5.onepagebook.com.onlyonesms.api.body.ShortCardResult;
import mms5.onepagebook.com.onlyonesms.api.response.CardResult;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.api.response.SampleMessageResult;
import mms5.onepagebook.com.onlyonesms.camera.KYCCamera;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.db.AppDatabase;
import mms5.onepagebook.com.onlyonesms.db.CallListConfigurationVo;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBCallHelperDao;
import mms5.onepagebook.com.onlyonesms.dialog.CommonDialog;
import mms5.onepagebook.com.onlyonesms.manager.BusManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.util.Utils;

/**
 * Created by jeonghopark on 2020/03/02.
 */
public class HomeActivity extends AppCompatActivity {
    private WebView mWebView;
    private WebSettings mWebSettings;

    private JavaScriptInterface mJavaScriptInterface;
    private static final int REQUEST_PERMISSION_CAMERA = 120;
    private static final int REQUEST_PERMISSION_CALLBACK = 121;


    private PreferenceManager mPrefManager;

    public ValueCallback<Uri> filePathCallbackNormal;
    public ValueCallback<Uri[]> filePathCallbackLollipop;
    public final static int FILECHOOSER_NORMAL_REQ_CODE = 2001;
    public final static int FILECHOOSER_LOLLIPOP_REQ_CODE = 2002;
    private Uri cameraImageUri = null;
    //위치
    private FusedLocationProviderClient mFusedLocationProviderClient = null; // 현재 위치를 가져오기 위한 변수

    private Location mLastLocation;
    private LocationRequest mLocationRequest; // 위치 정보 요청의 매개변수를 저장하는
    private int REQUEST_PERMISSION_LOCATION = 10;

    private RelativeLayout progress_relative;

    private LinearLayout loading_linear;
    private AppCompatImageView loading_image;

    private Boolean clearCashe = false;

    private Boolean mainCallback = false;

    @Override
    protected void onResume() {
        super.onResume();

        BusManager.getInstance().register(this);

        if (OnlyOneApplication.mainIam && mWebView != null) {

            mWebView.post(() -> {
                mWebView.clearCache(true);
                CookieManager.getInstance().flush();

                if (mPrefManager.getSiteIam().equals("kiam")) {
                    mWebView.loadUrl("https://www.kiam.kr/m");
                } else {
                    mWebView.loadUrl("https://" + mPrefManager.getSiteIam() + ".kiam.kr/m");
                }
//                mWebView.loadUrl("https://nm.kiam.kr/m");

                OnlyOneApplication.mainIam = false;
            });

        }

        if (OnlyOneApplication.mainCardInfo && mWebView != null) {
            mWebView.post(() -> {
                mWebView.clearCache(true);
                CookieManager.getInstance().flush();
                String cardUrl = Utils.GetStringSharedPreference(HomeActivity.this, PREF_SHORT_CARD_URL);

                if (mPrefManager.getSiteIam().equals("kiam")) {
                    mWebView.loadUrl("https://www.kiam.kr/?cur_win=paper_card");
                } else {
                    mWebView.loadUrl("https://" + mPrefManager.getSiteIam() + ".kiam.kr/?cur_win=paper_card");
                }

//                mWebView.loadUrl("https://nm.kiam.kr/?" + cardUrl + "&type=image&cur_win=my_info");
                //Handler handler = new Handler();
                //handler.postDelayed(() -> {
                //    mWebView.post(() -> mWebView.loadUrl("javascript:click_paper_tab('')"));

                //}, 1500);
                OnlyOneApplication.mainCardInfo = false;
            });


        }

        if (OnlyOneApplication.mainCardEdit && mWebView != null) {
            String cardUrl = Utils.GetStringSharedPreference(HomeActivity.this, PREF_SHORT_CARD_URL);

            if (mPrefManager.getSiteIam().equals("kiam")) {
                mWebView.loadUrl("https://www.kiam.kr/?cur_win=paper_card");
            } else {
                mWebView.loadUrl("https://" + mPrefManager.getSiteIam() + ".kiam.kr/?cur_win=paper_card");
            }

//            mWebView.loadUrl("https://nm.kiam.kr/?" + cardUrl + "&type=image&cur_win=my_info");

            Handler handler = new Handler();
            handler.postDelayed(() -> {
                mWebView.post(() -> mWebView.loadUrl("javascript:click_paper_tab('')"));
            }, 1500);

            Handler handler1 = new Handler();
            handler1.postDelayed(() -> {
                mWebView.post(() -> mWebView.loadUrl("javascript:edit_paper('" + OnlyOneApplication.mainCardSeq + "')"));
            }, 1800);
            OnlyOneApplication.mainCardSeq = "";
            OnlyOneApplication.mainCardEdit = false;
        }

        if (OnlyOneApplication.mainCardShare && mWebView != null) {
            Handler handler = new Handler();
            handler.postDelayed(() -> {
                //mWebView.post(() -> mWebView.loadUrl("javascript:paper_sms('')"));
                mWebView.post(() -> mWebView.loadUrl("javascript:sns_sendSMS('app_home')"));
            }, 1500);
            OnlyOneApplication.mainCardShare = false;
        }
    }

    private boolean requestPermissionsCheck(final String[] permissionArray, final int Callback) {
        // 2026-02-12: 분산 권한 요청 전략 - 복잡한 다이얼로그 제거, 시스템 팝업만 사용
        if (permissionArray != null && permissionArray.length > 0) {
            ActivityCompat.requestPermissions(HomeActivity.this, permissionArray, Callback);
            return true;
        }
        return false;
    }


    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == REQUEST_PERMISSION_CALLBACK) {
            for (int grantResult : grantResults) {
                if (grantResult != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(getApplicationContext(), "권한을 설정하지 않으면 , 서비스 이용에 제약이 있습니다.", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

        } else if (requestCode == REQUEST_PERMISSION_CAMERA) {
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates();

            } else {
                Toast.makeText(this, "권한이 없어 해당 기능을 실행할 수 없습니다.", Toast.LENGTH_SHORT).show();
            }
        }
        else if (requestCode == REQUEST_PERMISSION_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Phase 9-2: 권한 승인 시 위치 업데이트 시작
                startLocationUpdates();
                Log.d("HomeActivity", "Location permission granted");
            } else {
                // Phase 9-2: 권한 거부 시 친절한 안내
                boolean shouldShowRationale = false;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    shouldShowRationale = shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION);
                }

                if (shouldShowRationale) {
                    // 사용자가 "다시 묻지 않음"을 선택하지 않은 경우
                    new AlertDialog.Builder(this)
                        .setTitle("위치 권한 필요")
                        .setMessage("명함 프로필의 주소를 지도에서 확인하려면 위치 권한이 필요합니다.")
                        .setPositiveButton("설정으로 이동", (dialog, which) -> {
                            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                            intent.setData(Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        })
                        .setNegativeButton("취소", null)
                        .show();
                } else {
                    // "다시 묻지 않음"을 선택한 경우 또는 첫 거부
                    Toast.makeText(this, "위치 권한이 거부되었습니다. 설정에서 권한을 허용해주세요.", Toast.LENGTH_LONG).show();
                }
                Log.w("HomeActivity", "Location permission denied");
            }
        } else {
            String phoneNo = Utils.getPhoneNumber(HomeActivity.this);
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
    }

    @Override
    protected void onPause() {
        super.onPause();
        BusManager.getInstance().unregister(this);
    }

    @SuppressLint("MissingInflatedId")
    @RequiresApi(api = Build.VERSION_CODES.Q)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 절전 방지 기능 추가
        OnlyOneApplication.mActLst.add(new java.lang.ref.WeakReference<>(this));
        mPrefManager = PreferenceManager.getInstance(getApplicationContext());
        super.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.activity_home);

        mWebView = findViewById(R.id.webView);
        OnlyOneApplication.mainOpen = true;

        progress_relative = findViewById(R.id.progress_relative);
        loading_linear = findViewById(R.id.loading_linear);
        loading_image = findViewById(R.id.loading_image);

        mWebSettings = mWebView.getSettings();
        mWebSettings.setJavaScriptEnabled(true);
        mWebSettings.setSupportMultipleWindows(true);  // ✅ 결제 팝업 허용
        mWebSettings.setJavaScriptCanOpenWindowsAutomatically(true);  // ✅ JS 팝업 허용
        mWebSettings.setLoadWithOverviewMode(true);
        mWebSettings.setUseWideViewPort(true);
        mWebSettings.setRenderPriority(WebSettings.RenderPriority.HIGH);
        mWebSettings.setSupportZoom(false);
        mWebSettings.setBuiltInZoomControls(false);
        mWebSettings.setLayoutAlgorithm(WebSettings.LayoutAlgorithm.SINGLE_COLUMN);
        mWebSettings.setCacheMode(WebSettings.LOAD_CACHE_ELSE_NETWORK);
        mWebSettings.setDomStorageEnabled(true);
        mWebSettings.setCacheMode(WebSettings.LOAD_NO_CACHE);

        // Phase 6: WebView 보안 강화 - XSS 방어
        mWebSettings.setAllowFileAccess(false);
        mWebSettings.setAllowContentAccess(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            mWebSettings.setAllowFileAccessFromFileURLs(false);
            mWebSettings.setAllowUniversalAccessFromFileURLs(false);
        }
        loading_linear.setVisibility(View.VISIBLE);
        mWebView.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(mWebView, true);

        Random random = new Random();
        int randomNum = random.nextInt(4) + 1; // 1부터 100까지 랜덤 숫자
        switch (randomNum) {
            case 1: {
                loading_linear.setBackgroundResource(R.color.white);
                loading_image.setImageResource(R.drawable.loading_1);
                break;
            }
            case 2: {
                loading_linear.setBackgroundResource(R.color.white);
                loading_image.setImageResource(R.drawable.loading_2);
                break;
            }
            case 3: {
                loading_linear.setBackgroundResource(R.color.white);
                loading_image.setImageResource(R.drawable.loading_3);
                break;
            }
            case 4: {
                loading_linear.setBackgroundResource(R.color.color6);
                loading_image.setImageResource(R.drawable.loading_4);
                break;
            }

        }

        RetrofitManager.retrofitCall(this);

        // WebView 디버깅 활성화 (Chrome DevTools 연결용)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        mWebView.setWebViewClient(new MyWebViewClient());
        mWebView.setWebChromeClient(new MyWebChromeClient());
        mJavaScriptInterface = new JavaScriptInterface(this);
        mWebView.addJavascriptInterface(mJavaScriptInterface, "AppScript");

        mWebView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimeType, long contentLength) {

                try {
                    DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                    request.addRequestHeader("User-Agent", userAgent);
                    request.setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType));
                    request.setDescription("Downloading file...");
                    request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                            URLUtil.guessFileName(url, contentDisposition, mimeType));
                    DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                    dm.enqueue(request);
                    Toast.makeText(getApplicationContext(), "다운로드 시작", Toast.LENGTH_SHORT).show();

                    /*String test = contentDisposition.replace("attachment; filename=", "");

                    DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));

                    request.setMimeType(mimeType);
                    //------------------------COOKIE!!------------------------
                    //String cookies = CookieManager.getInstance().getCookie(url);
                    //request.addRequestHeader("cookie", cookies);
                    //------------------------COOKIE!!------------------------

                    String str = URLDecoder.decode(url, "UTF-8");
                    String target = "filename=";
                    int target_num = str.indexOf(target);
                    String result = str.substring(target_num, (str.substring(target_num).indexOf("&path") + target_num));

                    request.addRequestHeader("User-Agent", userAgent);
                    request.setDescription("Downloading file...");
                    request.setTitle(result.replace("filename=", ""));
                    request.allowScanningByMediaScanner();
                    request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, result.replace("filename=", ""));
                    DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                    dm.enqueue(request);
                    Toast.makeText(getApplicationContext(), "Downloading File", Toast.LENGTH_LONG).show();*/
                } catch (Exception e) {

                    if (ContextCompat.checkSelfPermission(HomeActivity.this,
                            android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            != PackageManager.PERMISSION_GRANTED) {
                        // Should we show an explanation?
                        Toast.makeText(getBaseContext(), "첨부파일 다운로드를 위해\n동의가 필요합니다.", Toast.LENGTH_LONG).show();
                        ActivityCompat.requestPermissions(HomeActivity.this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                                110);
                    }
                }
            }
        });
        // Phase 9-2: 배터리 드레인 개선 - HIGH_ACCURACY → BALANCED_POWER_ACCURACY
        // HIGH_ACCURACY는 GPS 사용으로 배터리 소모가 크므로 BALANCED_POWER_ACCURACY 사용
        // BALANCED_POWER_ACCURACY는 WiFi, 기지국 정보를 활용하여 배터리 효율적
        mLocationRequest = LocationRequest.create()
                .setPriority(LocationRequest.PRIORITY_BALANCED_POWER_ACCURACY)
                .setInterval(60 * 1000);
        loadWebView();

//        if (!isRedirection()) {
//            roleAcquire(RoleManager.ROLE_CALL_SCREENING);
//        }

        getCardShort();
        if( Utils.GetBooleanSharedCallPreference(this ,  Constants.PREF_SPAM)) {
            alterCallDialog();
        }

        checkNotificationListenerPermission();

        if(!mPrefManager.getTopics().isEmpty()) {
            for (String item : mPrefManager.getTopics()) {
                FirebaseMessaging.getInstance().subscribeToTopic(item)
                        .addOnCompleteListener(subscribeTask -> {
                            if (subscribeTask.isSuccessful()) {
                                Log.d("CHECK", "새 토픽 구독 성공");
                            } else {
                                Log.e("CHECK", "새 토픽 구독 실패", subscribeTask.getException());
                            }
                        });
            }
        }

    }


    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        Log.d("testzzz", "BBB 이 액티비티로 재진입 BBB");

        if (intent != null) {
            if (Intent.ACTION_VIEW.equals(intent.getAction())) {
                String url = intent.getDataString();
                if (intent.getDataString().startsWith("dlpact://")) { //android:scheme//////////////////////////////////////////////////////
                    String callBackUrl = url.substring(url.indexOf("http"));
                    mWebView.loadUrl(callBackUrl);
                }
            }
        }
    }

    // Phase 8: WebView 로그인 세션 유지
    private void setWebViewLoginCookies() {
        try {
            CookieManager cookieManager = CookieManager.getInstance();
            cookieManager.setAcceptCookie(true);

            // 로그인 토큰 및 사용자 정보를 쿠키로 설정
            String webLoginToken = mPrefManager.getKeyWebLoginToken();
            String userId = mPrefManager.getUseId();
            String serverToken = mPrefManager.getServerToken();
            String memCode = Utils.GetStringSharedPreference(this, "MEM_CODE");

            // 도메인별 쿠키 설정
            String domain = mPrefManager.getSiteIam();
            String[] domains = new String[]{
                "https://kiam.kr",
                "https://www.kiam.kr",
                "https://" + domain + ".kiam.kr"
            };

            for (String url : domains) {
                if (!TextUtils.isEmpty(webLoginToken)) {
                    cookieManager.setCookie(url, "web_login_token=" + webLoginToken + "; Path=/; Max-Age=2592000");
                }
                if (!TextUtils.isEmpty(userId)) {
                    cookieManager.setCookie(url, "user_id=" + userId + "; Path=/; Max-Age=2592000");
                }
                if (!TextUtils.isEmpty(serverToken)) {
                    cookieManager.setCookie(url, "mem_token=" + serverToken + "; Path=/; Max-Age=2592000");
                }
                if (!TextUtils.isEmpty(memCode)) {
                    cookieManager.setCookie(url, "mem_code=" + memCode + "; Path=/; Max-Age=2592000");
                }
            }

            // 쿠키 동기화
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                cookieManager.flush();
            } else {
                CookieSyncManager.getInstance().sync();
            }

            Log.d("HomeActivity", "WebView 로그인 쿠키 설정 완료: " + userId);
        } catch (Exception e) {
            Log.e("HomeActivity", "WebView 쿠키 설정 실패", e);
        }
    }

    private void loadWebView() {
        // Phase 8: WebView 로그인 세션 유지 - 쿠키 설정 먼저
        setWebViewLoginCookies();

        try {
            String str = "?id=" + URLEncoder.encode(mPrefManager.getUseId(), "UTF-8") + "&mem_code=" + URLEncoder.encode(Utils.GetStringSharedPreference(this, "MEM_CODE"), "UTF-8");
            mWebView.loadUrl(RetrofitManager.BASE_URL + "/omm/app_login_web.php" + str);
        } catch (Exception e) {
            mWebView.loadUrl(RetrofitManager.BASE_URL + "/m/");
        }


       if( !OnlyOneApplication.openSmsList.isEmpty()) {
           mWebView.postDelayed(new Runnable() {
               @Override
               public void run() {
                   mWebView.loadUrl("https://" + mPrefManager.getSiteIam() + ".kiam.kr"+ OnlyOneApplication.openSmsList);
                   OnlyOneApplication.openSmsList = "";
               }
           },500);
       }
    }

    @Override
    public void onBackPressed() {
        String currentUrl = mWebView.getUrl();
        Log.d("HomeActivity", "onBackPressed - 현재 URL: " + currentUrl);

        // 구독결제 페이지에서 뒤로가기 시 메인으로 직접 이동
        if (currentUrl != null && currentUrl.contains("/iam/pay.php")) {
            Log.d("HomeActivity", "구독결제 페이지 감지 - 메인으로 직접 이동");
            mWebView.loadUrl("https://" + mPrefManager.getSiteIam() + ".kiam.kr/m");
        } else if (mWebView.canGoBack()) {
            mWebView.goBack();
            Log.d("HomeActivity", "WebView 뒤로가기");
        } else {
            super.onBackPressed();
            Log.d("HomeActivity", "Activity 종료");
        }
    }

    private class JavaScriptInterface {
        private Context mContext;

        public JavaScriptInterface(Context c) {
            mContext = c;
        }

        @RequiresApi(api = Build.VERSION_CODES.M)
        @JavascriptInterface
        public void goOnlyOneApp(String id) {
            // Intent intent = new Intent(HomeActivity.this, LogInActivity.class);

//            mWebView.post(new Runnable() {
//                @Override
//                public void run() {
//                    mWebView.loadUrl("https://rmacnt.kiam.kr/");
//
////                    mWebView.loadUrl("javascript:click_paper_tab('')");
//                }
//            });
//
            if (!checkPerCallback()) {
                requestPermissionsCheck(Utils.checkPermissionsCallback(HomeActivity.this) , REQUEST_PERMISSION_CALLBACK);
            } else {

                Intent intent = new Intent(HomeActivity.this, MainActivity.class);
                if (Utils.IsEmpty(id)) {
                    intent.putExtra("ID", "");
                } else {
                    intent.putExtra("ID", id);
                }
                startActivity(intent);
            }


        }

        @RequiresApi(api = Build.VERSION_CODES.M)
        @JavascriptInterface
        public void goCallbackCamerapApp(String id) {
            if (!checkPerCamera()) {
                requestPermissionsCheck(Utils.checkPermissionsCamera(HomeActivity.this) , REQUEST_PERMISSION_CAMERA);
            } else {
                if (!CardUploadActivity.isOpend) {
                    KYCCamera.create(HomeActivity.this).openCamera(KYCCamera.TYPE_PANCARD_FRONT);
                }
            }
        }

        @RequiresApi(api = Build.VERSION_CODES.M)
        @JavascriptInterface
        public void goCardCamera() {
            if (!checkPerCamera()) {
                requestPermissionsCheck(Utils.checkPermissionsCamera(HomeActivity.this) , REQUEST_PERMISSION_CAMERA);
            } else {
                if (!CardUploadActivity.isOpend) {
                    KYCCamera.create(HomeActivity.this).openCamera(KYCCamera.TYPE_PANCARD_FRONT);
                }
            }
        }

        @RequiresApi(api = Build.VERSION_CODES.M)
        @JavascriptInterface
        public void callbackList() {
            if (!checkPerCallback()) {
                requestPermissionsCheck(Utils.checkPermissionsCallback(HomeActivity.this) , REQUEST_PERMISSION_CALLBACK);
            } else {
                Intent i = new Intent(HomeActivity.this, CBMListActvitity.class);
                i.putExtra(EXTRA_FROM_DOOR, "DOOR");
                startActivity(i);
            }
        }

        @JavascriptInterface
        public void goIamHome(String domain) {
            // Phase 6: JavascriptInterface 입력 검증 - XSS 방어
            if (domain == null) {
                domain = "";
            }
            // 허용된 문자만 사용 (영문자, 숫자, 하이픈만)
            if (!domain.matches("^[a-zA-Z0-9\\-]*$")) {
                Utils.Log("Invalid domain parameter: " + domain);
                domain = "kiam"; // 기본값으로 설정
            }

            final String safeDomain = domain;
            mWebView.post(new Runnable() {
                @Override
                public void run() {
                    do {
                        mWebView.goBack();
                    } while (mWebView.canGoBack());

                    if (!mWebView.canGoBack()) {
                        if (safeDomain.equals("kiam") || safeDomain.length() == 0) {
                            mWebView.loadUrl("https://kiam.kr/m");
                        } else {
                            mWebView.loadUrl("https://" + safeDomain + ".kiam.kr/m");
                        }
                    }
                }
            });

        }

        @JavascriptInterface
        public void savePaper(String DisplayName,String MobileNumber,String HomeNumber,String WorkNumber,String emailID,String company,String jobTitle) {
            //명함 저장 로직
            ArrayList<ContentProviderOperation> ops = new ArrayList<>();

            ops.add(ContentProviderOperation.newInsert(
                            ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build());

            //------------------------------------------------------ Names
            if (DisplayName != null) {
                ops.add(ContentProviderOperation.newInsert(
                                ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE,
                                ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                        .withValue(
                                ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                                DisplayName).build());
            }

            //------------------------------------------------------ Mobile Number
            if (MobileNumber != null) {
                ops.add(ContentProviderOperation.
                        newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE,
                                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, MobileNumber)
                        .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                                ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                        .build());
            }

            //------------------------------------------------------ Home Numbers
            if (HomeNumber != null) {
                ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE,
                                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, HomeNumber)
                        .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                                ContactsContract.CommonDataKinds.Phone.TYPE_HOME)
                        .build());
            }

            //------------------------------------------------------ Work Numbers
            if (WorkNumber != null) {
                ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE,
                                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, WorkNumber)
                        .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                                ContactsContract.CommonDataKinds.Phone.TYPE_WORK)
                        .build());
            }

            //------------------------------------------------------ Email
            if (emailID != null) {
                ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE,
                                ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Email.DATA, emailID)
                        .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
                        .build());
            }

            //------------------------------------------------------ Organization
            if (!company.equals("") && !jobTitle.equals("")) {
                ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE,
                                ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Organization.COMPANY, company)
                        .withValue(ContactsContract.CommonDataKinds.Organization.TYPE, ContactsContract.CommonDataKinds.Organization.TYPE_WORK)
                        .withValue(ContactsContract.CommonDataKinds.Organization.TITLE, jobTitle)
                        .withValue(ContactsContract.CommonDataKinds.Organization.TYPE, ContactsContract.CommonDataKinds.Organization.TYPE_WORK)
                        .build());
            }

            // Asking the Contact provider to create a new contact
            try {
                getContentResolver().applyBatch(ContactsContract.AUTHORITY, ops);
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(HomeActivity.this, "Exception: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }

        @JavascriptInterface
        public void getPhonePos() {

            if (!isEnableLocationSystem(getApplicationContext())) {
                Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                intent.addCategory(Intent.CATEGORY_DEFAULT);
                startActivityForResult(intent, 9000);
            } else {
                if (checkPermissionForLocation(getApplicationContext())) {
                    startLocationUpdates();
                }
            }
        }

        @JavascriptInterface
        public void getPhoneStatus() {
            String result = "";
            if (isEnableLocationSystem(getApplicationContext())) {
                result = "Y";
            } else {
                result = "N";
            }

            final String finalResult = result;
            mWebView.post(new Runnable() {
                @Override
                public void run() {
                    mWebView.loadUrl("javascript:recvPhoneStatus('" + finalResult + "')");
                }
            });
        }

        @RequiresApi(api = Build.VERSION_CODES.M)
        @JavascriptInterface
        public void goCallbackApp(String id) {
            String myId = Utils.GetStringSharedPreference(getApplicationContext(), "ID");
            Intent intent = null;
            if (myId.equals("")) {
                intent = new Intent(HomeActivity.this, LogInActivity.class);
            } else {

                if (!checkPerCallback()) {
                    requestPermissionsCheck(Utils.checkPermissionsCallback(HomeActivity.this) , REQUEST_PERMISSION_CALLBACK);
                    return;
                } else {

                    intent = new Intent(HomeActivity.this, CBMDoor2Activity.class);
                }

            }
            if (Utils.IsEmpty(id)) {
                intent.putExtra("ID", "");
            } else {
                intent.putExtra("ID", id);
            }
            startActivity(intent);
        }

        @JavascriptInterface
        public void setLogout() {
            Log.d("CHECK", "값확인로그아웃 - 시작");

            // 백그라운드에서 데이터 초기화 먼저 시작
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        // API 로그아웃 호출
                        HomeActivity.this.setLogout();

                        // DB 삭제
                        AppDatabase.getInstance(mContext).getCallMsgDao().deleteAll();

                        // 설정 초기화
                        mPrefManager.setServerToken("");
                        mPrefManager.setUserId("");
                        mPrefManager.setUserJson("");
                        mPrefManager.setToken("");
                        mPrefManager.setUserPass("");
                        mPrefManager.setKeyWebLoginToken("");
                        mPrefManager.setSiteIam("");
                        mPrefManager.setCardLink("");
                        mPrefManager.setTopic("");

                        Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, "");
                        Utils.PutSharedPreference(mContext, "MEM_CODE", "");
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);
                        Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                        Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                        Utils.PutSharedPreference(mContext, PREF_CHECK3, false);
                        Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                        Utils.PutSharedPreference(mContext, PREF_CHECK5, false);

                        Log.d("CHECK", "로그아웃 - 데이터 초기화 완료");
                    } catch (Exception e) {
                        Log.e("CHECK", "로그아웃 에러: " + e.getMessage());
                    }
                }
            }).start();

            // UI 스레드에서 즉시 로그인 화면으로 전환
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Log.d("CHECK", "로그아웃 - 화면 전환 시작");

                    // 로그인 화면으로 이동
                    Intent intent = new Intent(HomeActivity.this, LogInActivity.class);
                    intent.putExtra("EXPLICIT_LOGOUT", true);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);

                    // finish()는 호출하지 않음 - FLAG_ACTIVITY_CLEAR_TASK가 자동으로 처리
                }
            });
        }

        @JavascriptInterface
        public void setClearCache() {
            clearCashe = true;
            mWebView.post(() -> {
                mWebView.clearCache(true);
                CookieManager.getInstance().flush();
            });

        }

        // Phase 10: 위치 기능 상태 확인 (웹에서 지도 아이콘 표시 여부 결정)
        @JavascriptInterface
        public boolean isLocationFeatureEnabled() {
            return mPrefManager.isLocationFeatureEnabled();
        }

        // Phase 10: 프로필 주소를 지도에 표시 (지도 아이콘 클릭 시 호출)
        @JavascriptInterface
        public void openProfileMap(String address, String name) {
            if (address == null || address.trim().isEmpty()) {
                runOnUiThread(() -> {
                    Toast.makeText(mContext, "주소 정보가 없습니다.", Toast.LENGTH_SHORT).show();
                });
                return;
            }

            // 입력 검증 (XSS 방어)
            if (name == null) {
                name = "";
            }

            final String safeAddress = address.trim();
            final String safeName = name;

            Log.d("HomeActivity", "Opening map for: " + safeName + " at " + safeAddress);

            runOnUiThread(() -> {
                // Phase 10: 구글 지도로 주소 표시 (Google Maps Intent 사용)
                try {
                    // 주소를 URI 인코딩
                    String encodedAddress = Uri.encode(safeAddress);
                    // Google Maps URI 생성 (q 파라미터로 주소 검색)
                    Uri gmmIntentUri = Uri.parse("geo:0,0?q=" + encodedAddress);
                    Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
                    mapIntent.setPackage("com.google.android.apps.maps");

                    // Google Maps 앱이 설치되어 있는지 확인
                    if (mapIntent.resolveActivity(getPackageManager()) != null) {
                        startActivity(mapIntent);
                        Log.d("HomeActivity", "Google Maps app opened with address: " + safeAddress);
                    } else {
                        // Google Maps 앱이 없으면 웹 브라우저로 열기
                        Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + encodedAddress);
                        Intent webIntent = new Intent(Intent.ACTION_VIEW, webUri);
                        startActivity(webIntent);
                        Log.d("HomeActivity", "Google Maps web opened with address: " + safeAddress);
                    }
                } catch (Exception e) {
                    Log.e("HomeActivity", "Failed to open map", e);
                    Toast.makeText(mContext, "지도를 열 수 없습니다.", Toast.LENGTH_SHORT).show();
                }
            });
        }

        /**
         * 웹뷰에서 뒤로가기 기능 처리 (2026-02-12 수정)
         * 구독결제 페이지 등에서 호출되어 이전 페이지로 이동
         * 구독결제 페이지는 history가 여러 단계 쌓여있어 메인으로 직접 이동
         */
        @JavascriptInterface
        public void goBack() {
            Log.d("HomeActivity", "goBack() called from JavaScript");

            mWebView.post(() -> {
                String currentUrl = mWebView.getUrl();
                Log.d("HomeActivity", "현재 URL: " + currentUrl);

                // 구독결제 페이지에서 호출된 경우 메인으로 직접 이동
                if (currentUrl != null && currentUrl.contains("/iam/pay.php")) {
                    Log.d("HomeActivity", "구독결제 페이지 감지 - 메인으로 직접 이동");
                    mWebView.loadUrl("https://" + mPrefManager.getSiteIam() + ".kiam.kr/m");
                } else if (mWebView.canGoBack()) {
                    // 일반 페이지는 뒤로가기
                    mWebView.goBack();
                    Log.d("HomeActivity", "WebView 뒤로가기 실행");
                } else {
                    // 뒤로갈 페이지가 없으면 홈으로 이동
                    mWebView.loadUrl("https://kiam.kr/m");
                    Log.d("HomeActivity", "뒤로갈 페이지 없음. 홈으로 이동");
                }
            });
        }

        /**
         * Firebase FCM 토큰 업데이트 (2026-02-12 추가)
         * MainActivity에서 획득한 FCM 토큰을 웹 서버로 전송
         * @param token Firebase Cloud Messaging 토큰
         */
        @JavascriptInterface
        public void updateFCMToken(String token) {
            Log.d("HomeActivity", "FCM Token received from app: " + token);

            if (token == null || token.isEmpty()) {
                Log.w("HomeActivity", "FCM Token이 비어있음");
                return;
            }

            // 웹뷰를 통해 서버로 토큰 전송
            mWebView.post(() -> {
                String jsCode = "javascript:updateFCMToken('" + token.replace("'", "\\'") + "')";
                mWebView.evaluateJavascript(jsCode, result -> {
                    Log.d("HomeActivity", "FCM 토큰 업데이트 JavaScript 실행: " + result);
                });
            });
        }
    }

    private class MyWebViewClient extends WebViewClient {

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            Utils.Log("shouldOverrideUrlLoading() " + url);
            Log.d("CHECK", "URL체크" + url + "캐시:" +clearCashe);

            if (clearCashe) {
                Log.d("CHECK", "리로드확인");
                clearCashe = false;
                new Handler().postDelayed(() -> runOnUiThread(() -> mWebView.reload()), 500);

            }

            if (url.startsWith("sms")) {
                Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse(url));
                startActivity(intent);

                return true;
            }

            if (url.startsWith("tel")) {
                Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse(url));
                startActivity(intent);
                return true;
            }

            if (url.contains("naver")) {
                String urlResult = url;
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.addCategory(Intent.CATEGORY_BROWSABLE);
                i.addCategory(Intent.CATEGORY_DEFAULT);
                i.setData(Uri.parse(urlResult));
                try {
                    startActivity(i);
                } catch (Exception e) {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.addCategory(Intent.CATEGORY_DEFAULT);
                    intent.setData(Uri.parse("market://details?id=com.nhn.android.search"));
                    startActivity(intent);
                }


                return true;
            }

            if (url.contains("onesto")) {

                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(i);
                return true;
            }

            Intent intent = null;

            try { // 인텐트 정합성 체크 : 2014 .01 추가
                intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
            } catch (URISyntaxException ex) {
                return false;
            }

            if (url.startsWith("intent:")) {
                if (getPackageManager().resolveActivity(intent, 0) == null) {
                    String packagename = intent.getPackage();
                    if (packagename != null) {
                        try {
                            Uri uri = Uri.parse("market://details?id=" + packagename); //Uri uri = Uri.parse("market://search?q=pname:" + packagename);
                            intent = new Intent(Intent.ACTION_VIEW, uri);
                            startActivity(intent);
                            return true;
                        } catch (ActivityNotFoundException ex) {
                            return false;
                        }
                    } else {
                        return false;
                    }
                } else {
                    try {
                        intent.addCategory(Intent.CATEGORY_BROWSABLE);
                        intent.setComponent(null);
                        return startActivityIfNeeded(intent, -1);
                    } catch (ActivityNotFoundException ex) {
                        return false;
                    }
                }
            } else if (url.startsWith("ispmobile:")) {
                try {
                    Uri uri = Uri.parse(url);
                    intent = new Intent(Intent.ACTION_VIEW, uri);
                    startActivity(intent);
                    return true;
                } catch (ActivityNotFoundException ae) {
                    intent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=kvp.jjy.MispAndroid320"));
                    startActivity(intent);
                    return true;
                }
            } else if (url.startsWith("supertoss:")) {
                try {
                    Uri uri = Uri.parse(url);
                    intent = new Intent(Intent.ACTION_VIEW, uri);
                    startActivity(intent);
                    return true;
                } catch (ActivityNotFoundException ae) {
                    intent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=viva.republica.toss"));
                    startActivity(intent);
                    return true;
                }
            } else if (url.startsWith("kakaotalk:")) {
                try {
                    Uri uri = Uri.parse(url);
                    intent = new Intent(Intent.ACTION_VIEW, uri);
                    startActivity(intent);
                    return true;
                } catch (ActivityNotFoundException ae) {
                    intent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.kakao.talk"));
                    startActivity(intent);
                    return true;
                }
            } else if (url.startsWith("nidlogin:")) {
                try {
                    Uri uri = Uri.parse(url);
                    intent = new Intent(Intent.ACTION_VIEW, uri);
                    startActivity(intent);
                    return true;
                } catch (ActivityNotFoundException ae) {
                    intent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.nhn.android.search"));
                    startActivity(intent);
                    return true;
                }
            } else if (url.contains("kb-acp")) {
                try {
                    Log.d("CHECK", "국민카드앱");
                    intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                    intent = new Intent(Intent.ACTION_VIEW);
                    intent.setData(Uri.parse("market://details?id=com.kbcard.kbkookmincard"));

                    startActivity(intent);
                } catch (URISyntaxException e1) {
                }
            } else if (url.startsWith("market:") ||
                    url.startsWith("vguardend:")) {
                try {
                    Uri uri = Uri.parse(url);
                    intent = new Intent(Intent.ACTION_VIEW, uri);
                    startActivity(intent);
                    return true;
                } catch (ActivityNotFoundException ex) {
                    return false;
                }
            } else if (url.startsWith("https://play.google.com") ||
                    url.startsWith("https://play.app.goo.gl")) {
                try {
                    Uri uri = Uri.parse(url);
                    intent = new Intent(Intent.ACTION_VIEW, uri);
                    startActivity(intent);
                    return true;
                } catch (ActivityNotFoundException ex) {
                    return false;
                }
            }

            view.loadUrl(url);

            return true;

            //if(url.contains("http://obmms.net/iam/")) {
//            if (url.contains("http://obmms.net")) {
//                Intent i = new Intent(Intent.ACTION_VIEW);
//                Uri u = Uri.parse(url);
//                i.setData(u);
//                startActivity(i);
//                return true;
//            } else {
//                return super.shouldOverrideUrlLoading(view, url);
//            }
        }

        @Override
        public void onPageStarted(WebView view, String url, Bitmap f1avicon) {
            super.onPageStarted(view, url, f1avicon);
            Log.d("CHECK", "시작URL확인" + url);
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            super.onReceivedError(view, request, error);

        }

        @Override
        public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse errorResponse) {
            super.onReceivedHttpError(view, request, errorResponse);
        }

        // Phase 6: WebView 보안 강화 - SSL 오류 차단
        @Override
        public void onReceivedSslError(WebView view, android.webkit.SslErrorHandler handler, android.net.http.SslError error) {
            // SSL 오류 발생 시 차단 (보안 강화)
            handler.cancel();
            Utils.Log("SSL Error blocked: " + error.toString());
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            loading_linear.setVisibility(View.GONE);
            // 2026-02-12: 분산 권한 요청 전략 - 로그인 후 자동 권한 요청 제거
            // 콜백 권한은 사용자가 콜백 기능을 실제로 사용할 때만 요청 (goOnlyOneApp, goCallbackApp 등)
            // if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            //     if (!checkPerCallback() && !mainCallback) {
            //         mainCallback = true;
            //         requestPermissionsCheck(Utils.checkPermissionsCallback(HomeActivity.this) , REQUEST_PERMISSION_CALLBACK);
            //     }
            // }

            // Phase 10: 명함 프로필 페이지 접속 시 위치기능 알림
            if (url.contains("cur_win=paper_card")) {
                if (!mPrefManager.hasSeenLocationPermissionDialog()) {
                    showLocationPermissionDialog();
                }
            }
//            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
//                CookieSyncManager.getInstance().sync();
//            } else {
//                CookieManager.getInstance().flush();
//            }
        }


//        @Nullable
//        @Override
//        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
//
//            try {
//                if(request.getUrl().toString().toLowerCase(Locale.ROOT).contains(".jpg") || request.getUrl().toString().toLowerCase(Locale.ROOT).contains(".jpeg")){
//                    Bitmap bitmap = Glide.with(mWebView).asBitmap().diskCacheStrategy(DiskCacheStrategy.ALL).load(request.getUrl().toString()).submit().get();
//                    return new WebResourceResponse("image/jpg", "UTF-8",getBitmapInputStream(bitmap, Bitmap.CompressFormat.JPEG));
//                }else if(request.getUrl().toString().toLowerCase(Locale.ROOT).contains(".png")){
//                    Bitmap bitmap = Glide.with(mWebView).asBitmap().diskCacheStrategy(DiskCacheStrategy.ALL).load(request.getUrl().toString()).submit().get();
//                    return new WebResourceResponse("image/png", "UTF-8",getBitmapInputStream(bitmap, Bitmap.CompressFormat.PNG));
//                }else if(request.getUrl().toString().toLowerCase(Locale.ROOT).contains(".webp")){
//                    Bitmap bitmap = Glide.with(mWebView).asBitmap().diskCacheStrategy(DiskCacheStrategy.ALL).load(request.getUrl().toString()).submit().get();
//                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
//                        return new WebResourceResponse("image/webp", "UTF-8",getBitmapInputStream(bitmap, Bitmap.CompressFormat.WEBP_LOSSY));
//                    }
//                }else{
//                    return super.shouldInterceptRequest(view, request);
//                }
//            }catch (Exception e ){
//                return super.shouldInterceptRequest(view, request);
//            }
//            return super.shouldInterceptRequest(view, request);
//        }

    }


    private InputStream getBitmapInputStream(Bitmap bitmap, Bitmap.CompressFormat compressFormat) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(compressFormat, 80, byteArrayOutputStream);
        byte[] bitmapData = byteArrayOutputStream.toByteArray();
        return new ByteArrayInputStream(bitmapData);
    }


    class MyWebChromeClient extends WebChromeClient {

        public void openFileChooser(ValueCallback<Uri> uploadMsg) {
            openFileChooser(uploadMsg, "");
        }

        // For Android 3.0+
        public void openFileChooser(ValueCallback<Uri> uploadMsg, String acceptType) {
            filePathCallbackNormal = uploadMsg;
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(Intent.createChooser(i, "File Chooser"), FILECHOOSER_NORMAL_REQ_CODE);
        }

        // For Android 5.0+
        @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
        public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, FileChooserParams fileChooserParams) {

            // Callback 초기화 (중요!)
            if (filePathCallbackLollipop != null) {
                filePathCallbackLollipop.onReceiveValue(null);
                filePathCallbackLollipop = null;
            }
            filePathCallbackLollipop = filePathCallback;

//            boolean isCapture = fileChooserParams.isCaptureEnabled();
//            runCamera(isCapture);

            Intent i = new Intent(Intent.ACTION_PICK);
            i.setType(MediaStore.Images.Media.CONTENT_TYPE);
            i.setData(MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(Intent.createChooser(i, "File Chooser"), FILECHOOSER_NORMAL_REQ_CODE);
            return true;
        }


        @SuppressLint("SetJavaScriptEnabled")
        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
            WebView childView = new WebView(view.getContext());
            childView.getSettings().setJavaScriptEnabled(true);
            childView.getSettings().setSupportMultipleWindows(true);
            childView.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
            childView.setWebChromeClient(this);
            childView.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            final Dialog dialog = new Dialog(HomeActivity.this);
            dialog.setContentView(childView);
            dialog.show();


            childView.setWebChromeClient(new WebChromeClient() {
                @Override
                public void onCloseWindow(WebView window) {
                    dialog.dismiss();
                }
            });

            ((WebView.WebViewTransport) resultMsg.obj).setWebView(childView);
            resultMsg.sendToTarget();


            return true;
        }

        @Override
        public void onCloseWindow(WebView window) {
            super.onCloseWindow(window);
        }
        @Override
        public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
            Log.d("JS_LOG", consoleMessage.message()
                    + " -- From line "
                    + consoleMessage.lineNumber() + " of "
                    + consoleMessage.sourceId());
            return true;
        }
    }

    private void runCamera(boolean _isCapture) {
        if (!_isCapture) {
            Intent pickIntent = new Intent(Intent.ACTION_PICK);
            pickIntent.setType(MediaStore.Images.Media.CONTENT_TYPE);
            pickIntent.setData(MediaStore.Images.Media.EXTERNAL_CONTENT_URI);

            String pickTitle = "사진 가져올 방법을 선택하세요.";
            Intent chooserIntent = Intent.createChooser(pickIntent, pickTitle);

            startActivityForResult(chooserIntent, FILECHOOSER_LOLLIPOP_REQ_CODE);
            return;
        }

        Intent intentCamera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        //intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        File path = getFilesDir();
        File file = new File(path, "fokCamera.png");
        // File 객체의 URI 를 얻는다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            String strpa = getApplicationContext().getPackageName();
            cameraImageUri = FileProvider.getUriForFile(this, getApplicationContext().getPackageName() + ".provider", file);
        } else {
            cameraImageUri = Uri.fromFile(file);
        }
        intentCamera.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);

        if (!_isCapture) { // 선택팝업 카메라, 갤러리 둘다 띄우고 싶을 때..
            Intent pickIntent = new Intent(Intent.ACTION_PICK);
            pickIntent.setType(MediaStore.Images.Media.CONTENT_TYPE);
            pickIntent.setData(MediaStore.Images.Media.EXTERNAL_CONTENT_URI);

            String pickTitle = "사진 가져올 방법을 선택하세요.";
            Intent chooserIntent = Intent.createChooser(pickIntent, pickTitle);

            // 카메라 intent 포함시키기..
            chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Parcelable[]{intentCamera});
            startActivityForResult(chooserIntent, FILECHOOSER_LOLLIPOP_REQ_CODE);
        } else {// 바로 카메라 실행..
            startActivityForResult(intentCamera, FILECHOOSER_LOLLIPOP_REQ_CODE);
        }
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        //super.onActivityResult(requestCode, resultCode, data);

        switch (requestCode) {
            case FILECHOOSER_NORMAL_REQ_CODE:
                if (resultCode == RESULT_OK) {
                    if (data != null && data.getClipData() != null && data.getClipData().getItemCount() > 0) {
                        int count = data.getClipData().getItemCount();

                        Uri[] uriArr = new Uri[count];
                        for (int i = 0; i < count; i++) {
                            uriArr[i] = data.getClipData().getItemAt(i).getUri();
                        }

                        filePathCallbackLollipop.onReceiveValue(uriArr);

                    } else if (data != null && data.getData() != null) {
                        // 파일 1개 선택한 경우
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            filePathCallbackLollipop.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                        } else {
                            filePathCallbackLollipop.onReceiveValue(new Uri[]{data.getData()});
                        }
                    }
                    filePathCallbackLollipop = null;
                    filePathCallbackNormal = null;
                } else {
                    if (filePathCallbackLollipop != null) {
                        filePathCallbackLollipop.onReceiveValue(null);
                        filePathCallbackLollipop = null;
                    }
                }
                break;
            case FILECHOOSER_LOLLIPOP_REQ_CODE:
                if (resultCode == RESULT_OK) {
                    if (filePathCallbackLollipop == null) return;
                    if (data == null)
                        data = new Intent();
                    if (data.getData() == null)
                        data.setData(cameraImageUri);

                    filePathCallbackLollipop.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                    filePathCallbackLollipop = null;
                } else {
                    if (filePathCallbackLollipop != null) {
                        filePathCallbackLollipop.onReceiveValue(null);
                        filePathCallbackLollipop = null;
                    }

                    if (filePathCallbackNormal != null) {
                        filePathCallbackNormal.onReceiveValue(null);
                        filePathCallbackNormal = null;
                    }
                }
                break;

            case 9000: {
                if (isEnableLocationSystem(getApplicationContext())) {
                    if (checkPermissionForLocation(getApplicationContext())) {
                        startLocationUpdates();
                    }
                }
                break;
            }
            default:

                break;
        }

        super.onActivityResult(requestCode, resultCode, data);
    }

    private void getCard(String uesrid) {
        runOnUiThread(() -> {
            progress_relative.setVisibility(View.VISIBLE);
        });

        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .getCard(new CardGetBody(uesrid, "2"))
                .enqueue(new ApiCallback<CardResult>() {

                    @Override
                    public void onSuccess(CardResult response) {
                        Intent intent = null;
                        if (response.result.equals("true")) {
                            runOnUiThread(() -> {
                                progress_relative.setVisibility(View.GONE);
                            });
                            intent = new Intent(HomeActivity.this, CardInfoActivity.class);
                            intent.putExtra("data", response);
                            intent.putExtra("URL", response.img_url);
                            intent.putExtra("OPEN", true);
                            intent.putExtra("CARD_SWQ", response.seq);
                            intent.putExtra("data", response);
                            startActivity(intent);
//                            Log.d("CHECK", "값확인"+RetrofitManager.BASE_URL + "/upload/" + response.img_url);
                        } else {
                            runOnUiThread(() -> {
                                progress_relative.setVisibility(View.GONE);
                            });
//                            intent = new Intent(HomeActivity.this, CardUploadActivity.class);
                            KYCCamera.create(HomeActivity.this).openCamera(KYCCamera.TYPE_PANCARD_FRONT);
                        }
                    }

                    @Override
                    public void onFail(int error, String msg) {
                        runOnUiThread(() -> {
                            progress_relative.setVisibility(View.GONE);
                        });
                    }

                    @Override
                    public void onTokenError() {
                        runOnUiThread(() -> {
                            progress_relative.setVisibility(View.GONE);
                        });
                    }
                });
    }


    @RequiresApi(api = Build.VERSION_CODES.M)
    private boolean checkPerCallback() {
        boolean result = true;
        for (int i = 0; i < Utils.checkPermissionsCallback(this).length; i++) {
            if (checkSelfPermission(Utils.checkPermissionsCallback(this)[i]) != PackageManager.PERMISSION_GRANTED) {
                result = false;
                break;
            }
        }
        return result;
    }
    @RequiresApi(api = Build.VERSION_CODES.M)
    private boolean checkPerCamera() {
        boolean result = true;
        for (int i = 0; i < Utils.checkPermissionsCamera(this).length; i++) {
            if (checkSelfPermission(Utils.checkPermissionsCamera(this)[i]) != PackageManager.PERMISSION_GRANTED) {
                result = false;
                break;
            }
        }
        return result;
    }

//    private void alterDialog() {
//        CommonDialog commonDialog = new CommonDialog(HomeActivity.this);
//        commonDialog.setCanceledOnTouchOutside(false);
//        commonDialog.setCancelable(false);
//        commonDialog.setPositiveButton(new DialogInterface.OnClickListener() {
//            @Override
//            public void onClick(DialogInterface dialogInterface, int i) {
//                dialogInterface.dismiss();
//                requestPermissions(Utils.checkPermissionsCallback(HomeActivity.this));
//            }
//        });
//        commonDialog.show();
//    }
//
//    private void alterDialogCamera() {
//        CommonDialog commonDialog = new CommonDialog(HomeActivity.this);
//        commonDialog.setCanceledOnTouchOutside(false);
//        commonDialog.setCancelable(false);
//        commonDialog.setPositiveButton(new DialogInterface.OnClickListener() {
//            @Override
//            public void onClick(DialogInterface dialogInterface, int i) {
//                dialogInterface.dismiss();
//                requestPermissions(Utils.checkPermissionsCamera(HomeActivity.this));
//            }
//        });
//        commonDialog.show();
//    }


    private Boolean checkPermissionForLocation(Context context) {
        // Android 6.0 Marshmallow 이상에서는 위치 권한에 추가 런타임 권한이 필요
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            boolean hasFineLocation = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
            boolean hasCoarseLocation = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

            // Phase 9-1: Android 10+ 백그라운드 위치 권한 체크
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                boolean hasBackgroundLocation = context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;

                if (!hasFineLocation || !hasCoarseLocation) {
                    // 기본 위치 권한 요청
                    ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    }, REQUEST_PERMISSION_LOCATION);
                    return false;
                } else if (!hasBackgroundLocation) {
                    // 백그라운드 위치 권한 요청 (별도로)
                    ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                    }, REQUEST_PERMISSION_LOCATION);
                    return false;
                }
                return true;
            } else {
                // Android 9 이하: 기본 위치 권한만 체크
                if (hasFineLocation) {
                    return true;
                } else {
                    ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_PERMISSION_LOCATION);
                    return false;
                }
            }
        } else {
            return true;
        }
    }

    // Phase 10: 위치기능 사용 알림 다이얼로그
    private void showLocationPermissionDialog() {
        new AlertDialog.Builder(this)
            .setTitle("위치기능 사용하기")
            .setMessage("명함 프로필에 등록된 지인들의 주소가 지도에 보여지기를 원하시면 위치기능을 사용하시면 됩니다.")
            .setPositiveButton("사용하기", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    // 위치기능 사용 설정
                    mPrefManager.setLocationFeatureEnabled(true);
                    mPrefManager.setHasSeenLocationPermissionDialog(true);

                    // 위치 권한 체크 및 요청
                    if (!checkPermissionForLocation(HomeActivity.this)) {
                        Log.d("HomeActivity", "Location permission requested from dialog");
                    } else {
                        Log.d("HomeActivity", "Location permission already granted");
                    }
                }
            })
            .setNegativeButton("다음에 사용", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    // 다음에 다시 물어보기 위해 hasSeenDialog는 false로 유지
                    dialog.dismiss();
                    Log.d("HomeActivity", "Location permission dialog postponed");
                }
            })
            .setCancelable(false)
            .show();
    }

    private void startLocationUpdates() {
        // Phase 9-3: FusedLocationProviderClient 재생성 방지 (재사용)
        if (mFusedLocationProviderClient == null) {
            mFusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this);
            Log.d("HomeActivity", "FusedLocationProviderClient created");
        } else {
            Log.d("HomeActivity", "Reusing existing FusedLocationProviderClient");
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.w("HomeActivity", "Location permission not granted");
            return;
        }

        // Phase 9-2: 캐시된 위치 먼저 확인 (빠른 응답, 배터리 절약)
        mFusedLocationProviderClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        // 캐시된 위치가 있으면 즉시 사용
                        Log.d("HomeActivity", "Using cached location");
                        onLocationChanged(location);
                    } else {
                        // 캐시된 위치가 없으면 새로 요청
                        Log.d("HomeActivity", "No cached location, requesting new location");
                        requestNewLocation();
                    }
                })
                .addOnFailureListener(this, e -> {
                    // 캐시 조회 실패 시 새로 요청
                    Log.e("HomeActivity", "Failed to get cached location", e);
                    requestNewLocation();
                });
    }

    // Phase 9-2: 새로운 위치 업데이트 요청
    private void requestNewLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.w("HomeActivity", "Location permission not granted for new request");
            return;
        }

        // Phase 9-1: LocationCallback 초기화
        if (mLocationCallback == null) {
            mLocationCallback = new SafeLocationCallback(this);
        }

        // Phase 9-3: 에러 핸들링 및 타임아웃 처리
        try {
            Log.d("HomeActivity", "Requesting new location updates");
            mFusedLocationProviderClient.requestLocationUpdates(mLocationRequest, mLocationCallback, Looper.myLooper());

            // Phase 9-3: 10초 타임아웃 설정
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (mLastLocation == null) {
                    Log.w("HomeActivity", "Location request timeout (10 seconds)");
                    // 타임아웃 시 LocationCallback 제거
                    if (mFusedLocationProviderClient != null && mLocationCallback != null) {
                        mFusedLocationProviderClient.removeLocationUpdates(mLocationCallback);
                    }
                    runOnUiThread(() -> {
                        Toast.makeText(this, "위치 정보를 가져올 수 없습니다. 잠시 후 다시 시도해주세요.", Toast.LENGTH_SHORT).show();
                    });
                }
            }, 10000); // 10초 타임아웃
        } catch (SecurityException e) {
            // Phase 9-3: 권한 관련 예외 처리
            Log.e("HomeActivity", "SecurityException while requesting location", e);
            Toast.makeText(this, "위치 권한이 필요합니다.", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            // Phase 9-3: 기타 예외 처리
            Log.e("HomeActivity", "Exception while requesting location", e);
            Toast.makeText(this, "위치 서비스 오류가 발생했습니다.", Toast.LENGTH_SHORT).show();
        }
    }

    // Phase 9-1: 메모리 누수 해결 - static inner class + WeakReference
    private static class SafeLocationCallback extends LocationCallback {
        private final WeakReference<HomeActivity> activityRef;

        SafeLocationCallback(HomeActivity activity) {
            this.activityRef = new WeakReference<>(activity);
        }

        @Override
        public void onLocationResult(LocationResult locationResult) {
            super.onLocationResult(locationResult);
            HomeActivity activity = activityRef.get();
            if (activity == null || activity.isFinishing()) {
                return;
            }
            Location location = locationResult.getLastLocation();
            activity.onLocationChanged(location);
        }
    }

    private LocationCallback mLocationCallback;


    // 시스템으로 부터 받은 위치정보를 화면에 갱신해주는 메소드
    private void onLocationChanged(Location location) {
        // Phase 9-1: null 체크 추가하여 크래시 방지
        if (location == null) {
            Log.w("HomeActivity", "Location is null");
            return;
        }

        // Phase 9-2: 위치 정확도 검증
        float accuracy = location.getAccuracy();
        if (accuracy > 500) {
            // 정확도가 500m 이상이면 너무 부정확하므로 경고
            Log.w("HomeActivity", "Location accuracy too low: " + accuracy + "m");
            // 너무 부정확하지만 일단 사용 (사용자에게 대략적인 위치라도 제공)
        } else if (accuracy > 100) {
            // 정확도가 100-500m 사이면 보통 수준
            Log.i("HomeActivity", "Location accuracy moderate: " + accuracy + "m");
        } else {
            // 정확도가 100m 이하면 양호
            Log.d("HomeActivity", "Location accuracy good: " + accuracy + "m");
        }

        mLastLocation = location;

        // Phase 9-1: WebView null 체크 및 Activity 상태 체크
        if (mWebView == null || isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
            Log.w("HomeActivity", "WebView is null or Activity is finishing/destroyed");
            if (mFusedLocationProviderClient != null && mLocationCallback != null) {
                mFusedLocationProviderClient.removeLocationUpdates(mLocationCallback);
            }
            return;
        }

        mWebView.post(new Runnable() {
            @Override
            public void run() {
                // Phase 9-1: WebView 다시 한 번 체크 (post 실행 시점에도 null일 수 있음)
                if (mWebView != null && !isFinishing()) {
                    mWebView.loadUrl("javascript:recvPhonePos('" + mLastLocation.getLatitude() + "' ,'" + mLastLocation.getLongitude() + "' )");
                }
                if (mFusedLocationProviderClient != null && mLocationCallback != null) {
                    mFusedLocationProviderClient.removeLocationUpdates(mLocationCallback);
                }
            }
        });
    }

    private Boolean isEnableLocationSystem(Context context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            return locationManager.isLocationEnabled();
        } else {
            int mode = Settings.Secure.getInt(context.getContentResolver(), Settings.Secure.LOCATION_MODE, Settings.Secure.LOCATION_MODE_OFF);
            if (mode != Settings.Secure.LOCATION_MODE_OFF) {
                return true;
            } else {
                return false;
            }

        }

    }

    private void setLogout() {

        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .appLogout(new LogoutBody(mPrefManager.getUseId(), mPrefManager.getServerToken()))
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

    private Boolean isRedirection() {
        return isRoleHeldByApp(RoleManager.ROLE_CALL_REDIRECTION);
    }

    private Boolean isRoleHeldByApp(String roleName) {
        RoleManager roleManager = null;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            roleManager = (RoleManager) getSystemService(Context.ROLE_SERVICE);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return roleManager.isRoleHeld(roleName);
        } else {
            return false;
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void roleAcquire(String roleName) {
        RoleManager roleManager = null;
        if (roleAvailable(roleName)) {
            roleManager = (RoleManager) getSystemService(Context.ROLE_SERVICE);
            Intent intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING);
            startActivityForResult(intent, 1);
        } else {
            Toast.makeText(
                    this,
                    "Redirection call with role in not available",
                    Toast.LENGTH_SHORT
            ).show();
        }

    }

    private boolean roleAvailable(String roleName) {
        RoleManager roleManager = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            roleManager = (RoleManager) getSystemService(Context.ROLE_SERVICE);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return roleManager.isRoleAvailable(roleName);
        } else {
            return false;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        OnlyOneApplication.mainOpen = false;

        // Phase 9-1: 메모리 누수 방지 - LocationCallback 정리
        // Phase 9-3: FusedLocationProviderClient도 null로 설정
        if (mFusedLocationProviderClient != null && mLocationCallback != null) {
            try {
                mFusedLocationProviderClient.removeLocationUpdates(mLocationCallback);
                Log.d("HomeActivity", "LocationCallback removed in onDestroy");
                mLocationCallback = null;
                mFusedLocationProviderClient = null;
            } catch (Exception e) {
                Log.e("HomeActivity", "LocationCallback 제거 실패", e);
            }
        }
    }

    private void getCardShort() {
        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .getCardShort(mPrefManager.getUseId(), mPrefManager.getServerToken())
                .enqueue(new ApiCallback<ShortCardResult>() {
                    @Override
                    public void onSuccess(final ShortCardResult response) {
                        if (response.card_short_url == null || response.card_short_url.isEmpty() || response.card_short_url.equals("null")) {
                            Utils.PutSharedPreference(HomeActivity.this, PREF_SHORT_CARD_URL, mPrefManager.getCardLink());
                        } else {
                            Utils.PutSharedPreference(HomeActivity.this, PREF_SHORT_CARD_URL, response.card_short_url);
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

    private boolean isNotificationListenerEnabled() {
        String enabledListeners = Settings.Secure.getString(
            getContentResolver(), "enabled_notification_listeners");
        return enabledListeners != null && enabledListeners.contains(getPackageName());
    }

    private void checkNotificationListenerPermission() {
        if (!isNotificationListenerEnabled()) {
            showNotificationListenerDialog();
        }
    }

    private void showNotificationListenerDialog() {
        new AlertDialog.Builder(this)
            .setTitle("알림 접근 허용 안내")
            .setMessage("문자수신 자동콜백 기능을 사용하려면 알림 접근 허용이 필요합니다.\n\n설정 화면에서 '아이엠' 앱의 알림 접근을 허용해 주세요.")
            .setCancelable(false)
            .setPositiveButton("설정하기", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Intent intent = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
                    startActivity(intent);
                }
            })
            .setNegativeButton("나중에", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    dialog.dismiss();
                }
            })
            .show();
    }

    private void alterCallDialog() {

        String message = "구글정책에 의해 미등록번호에 대해 스팸 전화 알림 기능을 제공합니다. 하지만 미등록번호가 스팸 알림이 되는 것이 불편하면 비활성화하겠습니까?";

        AlertDialog.Builder ab = new AlertDialog.Builder(this);
        ab.setCancelable(false);
        ab.setMessage(message);
        ab.setNegativeButton("취소", new DialogInterface.OnClickListener() {

            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.dismiss();
            }
        });
        ab.setPositiveButton("확인", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.dismiss();
                Utils.PutSharedPreference(HomeActivity.this, Constants.PREF_SPAM , false);
            }
        });

        AlertDialog alert = ab.create();

        if (!alert.isShowing()) {
            alert.show();
        }

    }

}
