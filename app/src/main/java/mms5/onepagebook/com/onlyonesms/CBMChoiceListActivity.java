package mms5.onepagebook.com.onlyonesms;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.ContactsContract;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.klinker.android.send_message.ApnUtils;

import org.apache.commons.text.StringEscapeUtils;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.List;

import mms5.onepagebook.com.onlyonesms.adapter.CallMsgChoiceAdapter;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CBMSendBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallSaveBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.api.response.SampleMessageResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.db.AppDatabase;
import mms5.onepagebook.com.onlyonesms.db.entity.CallMsg;
import mms5.onepagebook.com.onlyonesms.dialog.ProgressDialog;
import mms5.onepagebook.com.onlyonesms.manager.GsonManager;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.util.DownloadExUtil;
import mms5.onepagebook.com.onlyonesms.util.Settings;
import mms5.onepagebook.com.onlyonesms.util.Transaction;
import mms5.onepagebook.com.onlyonesms.util.Utils;

/**
 * Created by jeonghopark on 2020/04/06.
 */
public class CBMChoiceListActivity extends AppCompatActivity implements Constants, View.OnClickListener {
    private final int HANDLER_SEND = 301;
    private final int REQ_UPDATE = 500;
    private final int MENU_VISIBLE = 600;

    private Context mContext;

    private SwipeRefreshLayout mSrl;
    private RecyclerView mRv;
    private LinearLayoutManager mLayoutManager;
    private CallMsgChoiceAdapter mAdapter;
    private TextView mTvPhoneNumber;
    private TextView mTvName;
    private LinearLayout mLayoutPhoneNumber;
    private LinearLayout mLayoutMenu;

    private List<CallMsg> mMsgs;
    private boolean mIsFromMsg;

    private Transaction mSendTransaction;
    private Settings mSettings;
    private CallMsg mMsgForSending;
    private String mSndNumber;

    private ProgressDialog mProgressDialog;
    private PreferenceManager mPrefManager;


    private int callPulsCount = 0;
    private int itemSize = 0;

    private ArrayList<CallMsg> mMessageList = new ArrayList<>();
    private ArrayList<CallMsg> mMessageListSave = new ArrayList<>();

    private RelativeLayout progress_relative;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cbm_choice_list);
        OnlyOneApplication.mActLst.add(new java.lang.ref.WeakReference<>(this));

        mContext = getApplicationContext();

        mPrefManager = PreferenceManager.getInstance(getApplicationContext());
        mTvPhoneNumber = findViewById(R.id.tv_phonenum);
        mTvName = findViewById(R.id.tv_name);
        mLayoutPhoneNumber = findViewById(R.id.ll_phonenum);
        mLayoutMenu = findViewById(R.id.ll_menu);

        mSrl = findViewById(R.id.srl_base);
        mSrl.setOnRefreshListener(onRefresh);
        mRv = findViewById(R.id.rv_base);
        progress_relative = findViewById(R.id.progress_relative);
        mLayoutManager = new LinearLayoutManager(mContext);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowCustomEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        findViewById(R.id.btn_write).setOnClickListener(this);
        findViewById(R.id.btn_cancel).setOnClickListener(this);
        findViewById(R.id.iv_home).setOnClickListener(this);
        findViewById(R.id.iv_menu).setOnClickListener(this);

        Intent intent = getIntent();

        if (TextUtils.isEmpty(intent.getStringExtra(EXTRA_FROM_DOOR))) {
            findViewById(R.id.btn_cancel).setVisibility(View.VISIBLE);
            mLayoutPhoneNumber.setVisibility(View.VISIBLE);
            mIsFromMsg = true;
            mSndNumber = intent.getStringExtra(EXTRA_SND_NUM);
            mTvPhoneNumber.setText(makePhonenum(mSndNumber));
            mTvName.setText(getDisplayName(mSndNumber));
            Utils.Log("CBMListActivity mSndNumber => " + mSndNumber);
        } else {
            mLayoutPhoneNumber.setVisibility(View.GONE);
            mIsFromMsg = false;
            mSndNumber = "";
        }

        mProgressDialog = new ProgressDialog(CBMChoiceListActivity.this);

        // 서버 동기화는 onCreate에서 1회만 실행 (onResume 매번 호출 → 16초 지연 해결)
        mMessageList.clear();
        mMessageListSave.clear();
        saveDefaultMsg();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 서브 화면에서 돌아올 때: 로컬 DB에서만 로드 (빠름)
        if (mAdapter != null) {
            init();
        }
    }

    @Override
    public void onClick(View view) {
        int vid = view.getId();

        if (vid == R.id.btn_write) {
            Intent i = new Intent(CBMChoiceListActivity.this, CBMReg2Activity.class);
            startActivity(i);
        } else if (vid == R.id.btn_cancel) {
            finish();
        } else if (vid == R.id.iv_menu) {
            startActivity(new Intent(CBMChoiceListActivity.this, LogActivity.class));
        } else if (vid == R.id.iv_home) {
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        Utils.Log("requestCode ==> " + requestCode + ", resultCode ==> " + resultCode);
        if (requestCode == REQ_UPDATE) {
            if (resultCode == Activity.RESULT_OK) {
                finish();
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (mIsFromMsg) {
            finish();
        } else {
            super.onBackPressed();
        }
    }

    SwipeRefreshLayout.OnRefreshListener onRefresh = new SwipeRefreshLayout.OnRefreshListener() {
        @Override
        public void onRefresh() {
            if (mSrl.isRefreshing()) {
                mSrl.setRefreshing(false);
            }
        }
    };

    private String makePhonenum(String p) {
        if (p.length() == 11) {
            return p.substring(0, 3) + "-" + p.substring(3, 7) + "-" + p.substring(7, 11);
        } else if (p.length() == 10) {
            return p.substring(0, 3) + "-" + p.substring(3, 6) + "-" + p.substring(6, 10);
        } else {
            return p;
        }
    }

    private void saveDefaultMsg() {

        String myPhoneNumber = Utils.getPhoneNumber(this);
        Log.d("CBMChoiceListActivity", "샘플 메시지 API 호출 시작 - userId: " + mPrefManager.getUseId() + ", phone: " + myPhoneNumber);

        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .getSampleMessage(mPrefManager.getUseId(), mPrefManager.getServerToken(), myPhoneNumber)
                .enqueue(new ApiCallback<SampleMessageResult>() {
                    @Override
                    public void onSuccess(final SampleMessageResult response) {
                        Log.d("CBMChoiceListActivity", "샘플 메시지 API 응답 받음");

                        // Null 체크 추가 (2026-02-12 크래시 수정, 샘플 메시지 리스트 표시 문제 수정)
                        if (response == null) {
                            Log.e("CBMChoiceListActivity", "샘플 메시지 응답 객체가 null입니다");
                            init();
                            return;
                        }

                        if (response.token_res == null) {
                            Log.e("CBMChoiceListActivity", "token_res가 null입니다");
                            init();
                            return;
                        }

                        String storedUpdate = Utils.GetStringSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE);
                        Log.d("CBMChoiceListActivity", "token_res: " + response.token_res + ", items: " + (response.items != null ? response.items.length : "null"));
                        Log.d("CBMChoiceListActivity", "서버 update: [" + response.update + "], 저장된 update: [" + storedUpdate + "], 일치여부: " + (response.update != null ? response.update.equals(storedUpdate) : "null"));

                        if (response.token_res.equals("0")) {
                            AlertDialog.Builder ab = new AlertDialog.Builder(CBMChoiceListActivity.this);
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
                                    RetrofitManager.retrofitCall(CBMChoiceListActivity.this);
                                    Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, "");
                                    Utils.PutSharedPreference(CBMChoiceListActivity.this, "MEM_CODE", "");

                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);

                                    Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK3, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK5, false);

                                    Intent intent = new Intent(CBMChoiceListActivity.this, LogInActivity.class);
                                    startActivity(intent);

                                    OnlyOneApplication.FinishAct();
                                }
                            });

                            AlertDialog alert = ab.create();

                            if (!alert.isShowing()) {
                                alert.show();
                            }
                        }

                        try {
                            // response.update null 체크 추가 (2026-02-12 샘플 메시지 리스트 표시 문제 수정)
                            if (response.update != null && !response.update.equals(Utils.GetStringSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE))) {
                                try {
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);

                                    // 1단계: 텍스트 데이터를 먼저 DB에 저장하고 화면에 즉시 표시
                                    Log.d("CBMChoiceListActivity", "★ 새로운 코드 경로 진입 - 텍스트 먼저 저장 시작");
                                    new Thread(() -> {
                                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)
                                            setDirEmpty(DOWNLOAD_DIR);

                                        File directory = new File(Environment.getExternalStorageDirectory(), DOWNLOAD_DIR);
                                        try {
                                            if (!directory.exists()) {
                                                directory.mkdirs();
                                            }
                                        } catch (Exception e) {
                                        }
                                        AppDatabase.getInstance(mContext).getCallMsgDao().deleteAll();

                                        // 텍스트만 먼저 DB에 저장 (이미지는 나중에)
                                        for (int i = 0; i < response.items.length; i++) {
                                            SampleMessageResult.items msg = response.items[i];
                                            CallMsg dMsg = new CallMsg();
                                            dMsg.category = "콜백" + (i + 1);
                                            dMsg.title = msg.title;
                                            dMsg.contents = msg.content;
                                            dMsg.service_state = msg.service_state;
                                            dMsg.idx = msg.idx;
                                            dMsg.imgpath = ""; // 나중에 다운로드 후 업데이트
                                            dMsg.regdate = System.currentTimeMillis() + Integer.parseInt(msg.idx);
                                            dMsg.updateDate = response.update;
                                            dMsg.type = msg.type;

                                            // type별 설정
                                            if (dMsg.type.equals("1")) {
                                                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, dMsg.regdate);
                                                Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                                                Utils.PutSharedPreference(mContext, PREF_CHECK4, true);
                                            } else if (dMsg.type.equals("2")) {
                                                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, dMsg.regdate);
                                                Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                                Utils.PutSharedPreference(mContext, PREF_CHECK5, true);
                                            } else if (dMsg.type.equals("3")) {
                                                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, dMsg.regdate);
                                                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, dMsg.regdate);
                                                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, true);
                                                Utils.PutSharedPreference(mContext, PREF_CHECK4, true);
                                                Utils.PutSharedPreference(mContext, PREF_CHECK5, true);
                                                Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                            }

                                            Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, response.update);
                                            AppDatabase.getInstance(mContext).getCallMsgDao().insert(dMsg);
                                        }

                                        // DB에서 저장된 데이터 재조회 (seq 값 포함)
                                        List<CallMsg> dbMsgs = AppDatabase.getInstance(mContext).getCallMsgDao().getAll();

                                        // 화면에 텍스트 먼저 표시
                                        Log.d("CBMChoiceListActivity", "★ DB 저장 완료 (" + response.items.length + "건), init() 호출 예정");
                                        runOnUiThread(() -> {
                                            Log.d("CBMChoiceListActivity", "★ init() 호출 - 텍스트 표시");
                                            init();

                                            // 화면 순서대로 이미지 다운로드 (화면에 보이는 것 우선)
                                            Log.d("CBMChoiceListActivity", "★ 화면 순서 우선 다운로드 시작");
                                            downloadImagesByScreenOrder(response.items);
                                        });
                                    }).start();

                                } catch (Exception e) {
                                    Log.e("CBMChoiceListActivity", "샘플 메시지 다운로드 중 에러", e);
                                    init();
                                }


                            } else {
                                Log.d("CBMChoiceListActivity", "★ 캐시 사용 - update 값 동일, DB에서 로드");
                                init();

                                // 캐시 모드에서도 이미지가 없는 항목이 있으면 다운로드
                                new Thread(() -> {
                                    List<CallMsg> dbMsgs = AppDatabase.getInstance(mContext).getCallMsgDao().getAll();
                                    boolean needDownload = false;
                                    for (CallMsg msg : dbMsgs) {
                                        if (msg.imgpath == null || msg.imgpath.isEmpty()) {
                                            needDownload = true;
                                            break;
                                        }
                                    }

                                    if (needDownload && response.items != null && response.items.length > 0) {
                                        Log.d("CBMChoiceListActivity", "★ 캐시 모드지만 imgpath 비어있음 - 화면 순서 우선 다운로드 시작");
                                        runOnUiThread(() -> downloadImagesByScreenOrder(response.items));
                                    } else {
                                        Log.d("CBMChoiceListActivity", "★ 캐시 모드 - 모든 이미지 이미 다운로드됨");
                                    }
                                }).start();
                            }
                        } catch (Exception e) {
                            Log.e("CBMChoiceListActivity", "샘플 메시지 처리 중 에러", e);
                            init();
                        }

                    }

                    @Override
                    public void onFail(int error, String msg) {
                        Log.e("CBMChoiceListActivity", "샘플 메시지 API 실패 - error: " + error + ", msg: " + msg);
                        // 실패 시에도 로컬 데이터 표시
                        init();
                    }

                    @Override
                    public void onTokenError() {
                        Log.e("CBMChoiceListActivity", "샘플 메시지 API 토큰 에러");
                        // 토큰 에러 시에도 로컬 데이터 표시
                        init();
                    }
                });
    }


    private void init() {
        if (mAdapter != null) {
            mAdapter.removeAll();
        }

        mRv.setHasFixedSize(true);
        mRv.setLayoutManager(mLayoutManager);
        mAdapter = new CallMsgChoiceAdapter(mContext, mIsFromMsg, Utils.GetLongSharedPreference(mContext, PREF_CB_AUTO_MSG)) {
            @Override
            public void load() {
                loadData();
            }

            @Override
            public void onSelect(int position, long regdate) {
                mAdapter.check(position);
                selectCallBack(regdate);

            }

            @Override
            public void onUpdate(final CallMsg item) {
                if (mIsFromMsg) {
                    Intent i = new Intent(CBMChoiceListActivity.this, CBMUpdate2Activity.class);
                    i.putExtra(EXTRA_SND_NUM, mSndNumber);
                    i.putExtra("data", item);
                    startActivityForResult(i, REQ_UPDATE);
                } else {
                    Intent i = new Intent(CBMChoiceListActivity.this, CBMUpdateActivity.class);
                    i.putExtra("data", item);
                    startActivity(i);
                }
            }

            @Override
            public void onDel(final CallMsg item) {
                AlertDialog.Builder builder = new AlertDialog.Builder(CBMChoiceListActivity.this);
                builder.setCancelable(false);

                builder.setTitle(getString(R.string.msg_delete));
                builder.setMessage(getString(R.string.q_msg_delete));

                builder.setPositiveButton(getString(R.string.delete), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int arg1) {
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                AppDatabase.getInstance(mContext).getCallMsgDao().delete(item);
                                Message m = handler.obtainMessage();
                                m.what = 100;
                                m.obj = item;
                                handler.sendMessage(m);
                            }
                        }).start();
                        dialog.dismiss();
                    }
                });

                builder.setNegativeButton(getString(R.string.cancel), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int arg1) {
                        dialog.dismiss();
                    }
                });

                if (CBMChoiceListActivity.this.isFinishing() == false) {
                    builder.show();
                }
            }

            @Override
            public void onContents(int pos) {
                mAdapter.selected(pos);
            }
        };

        mRv.setAdapter(mAdapter);
        mAdapter.load();
    }

    private void showFinDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(CBMChoiceListActivity.this);
        builder.setCancelable(false);

        builder.setTitle(getString(R.string.app_name));
        builder.setMessage(getString(R.string.sended_msg));

        builder.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int arg1) {
                dialog.dismiss();
                finish();
            }
        });

        if (CBMChoiceListActivity.this.isFinishing() == false) {
            builder.show();
        }
    }

    private void loadData() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                mMsgs = AppDatabase
                        .getInstance(mContext)
                        .getCallMsgDao()
                        .getAll();

                mAdapter.add(mMsgs);
                if (mMsgs.size() == 0) {
                    Message msg = new Message();
                    msg.what = MENU_VISIBLE;
                    handler.sendMessage(msg);
                }
                Handler handler = new Handler(Looper.getMainLooper());
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        mAdapter.notifyDataSetChanged();
                    }
                });

            }
        }).start();

        if (mSrl.isRefreshing()) {
            mSrl.setRefreshing(false);
        }
    }

    final Handler handler = new Handler() {
        public void handleMessage(Message msg) {
            if (msg.what == 100) {
                mAdapter.remove((CallMsg) msg.obj);
            } else if (msg.what == HANDLER_SEND) {
                Utils.PutSharedPreference(mContext, PREF_CB_MSG_SENT, true);
                showFinDialog();
            } else if (msg.what == MENU_VISIBLE) {
                mLayoutMenu.setVisibility(View.VISIBLE);
            }
        }
    };


    private void prepareSending() {
        mProgressDialog.show();

        mSettings = Settings.get(getApplicationContext());
        com.klinker.android.send_message.Settings sendSettings = new com.klinker.android.send_message.Settings();
        /*sendSettings.setMmsc(mSettings.getMmsc());
        sendSettings.setProxy(mSettings.getMmsProxy());
        sendSettings.setPort(mSettings.getMmsPort());*/
        sendSettings.setUseSystemSending(true);
        mSendTransaction = new Transaction(getApplicationContext(), sendSettings);

        ApnUtils.initDefaultApns(getApplicationContext(), new ApnUtils.OnApnFinishedListener() {
            @Override
            public void onFinished() {
                mSettings = Settings.get(getApplicationContext(), true);
                com.klinker.android.send_message.Settings sendSettings = new com.klinker.android.send_message.Settings();
                /*sendSettings.setMmsc(mSettings.getMmsc());
                sendSettings.setProxy(mSettings.getMmsProxy());
                sendSettings.setPort(mSettings.getMmsPort());*/
                sendSettings.setUseSystemSending(true);

                mSendTransaction = new Transaction(getApplicationContext(), sendSettings);

                new SendMsgTask().execute();
            }
        });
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
            resizeBitmap = bitmap;

        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        return resizeBitmap;
    }

    private class SendMsgTask extends AsyncTask<Void, Void, Void> {
        @Override
        protected Void doInBackground(Void... voids) {
            Utils.Log("SendMsgTask 1");
            Utils.Log("SendMsgTask " + mMsgForSending.imgpath);
            Utils.Log("SendMsgTask " + mMsgForSending.title);
            Utils.Log("SendMsgTask " + mMsgForSending.contents);

            com.klinker.android.send_message.Message msg = new com.klinker.android.send_message.Message();
            if (!TextUtils.isEmpty(mMsgForSending.imgpath)) {
                msg.setImage(resize(mContext, mMsgForSending.imgpath, 640));
            }
            msg.setSubject(StringEscapeUtils.unescapeHtml4(mMsgForSending.title).replace("\\", ""));
            msg.setText(StringEscapeUtils.unescapeHtml4(mMsgForSending.contents).replace("\\", ""));
            msg.setAddress(mSndNumber);
            msg.setSave(true);

            long send_id = android.os.Process.getThreadPriority(android.os.Process.myTid());
            mSendTransaction.sendNewMessage(msg, send_id);
            Utils.Log("SendMsgTask 2");

            try {
                String userJson = PreferenceManager.getInstance(getApplicationContext()).getUseJson();
                UserInfo userInfo = GsonManager.getGson().fromJson(userJson, UserInfo.class);
                String myNumber = Utils.getPhoneNumber(getApplicationContext());
                // save callback message log to server
                PreferenceManager preferenceManager = PreferenceManager.getInstance(getApplicationContext());
                RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                        .saveCBMLog(new CBMSendBody(userInfo.id, myNumber, mSndNumber, mMsgForSending.title, mMsgForSending.contents, "1", preferenceManager.getServerToken(), myNumber))
                        .enqueue(new ApiCallback<DefaultResult>() {
                            @Override
                            public void onSuccess(DefaultResult response) {
                                Utils.Log("SendMsgTask 3 Success");
                            }

                            @Override
                            public void onFail(int error, String msg) {
                                Utils.Log("SendMsgTask 3 Error");
                            }

                            @Override
                            public void onTokenError() {
                            }
                        });
            } catch (Exception e) {
                Utils.Log("SendMsgTask 3 Exception");
            }


            return null;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
        }

        @Override
        protected void onPostExecute(Void aVoid) {
            super.onPostExecute(aVoid);

            mProgressDialog.dismiss();

            Message msg = new Message();
            msg.what = HANDLER_SEND;
            handler.sendMessage(msg);
        }
    }

    private String getDisplayName(String tel) {
        String name = "";

        Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(tel));
        String[] projection = new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME};

        Cursor cursor = getBaseContext().getContentResolver().query(uri, projection, null, null, null);
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                name = cursor.getString(0);
            }
            cursor.close();
        }

        return name;
    }

    private void selectCallBack(final long regdate) {


        CallMsg msg = null;
        for (int i = 0; i < mMsgs.size(); i++) {
            if (mMsgs.get(i).regdate == regdate) {
                msg = mMsgs.get(i);
            }
        }
        String myNumber = Utils.getPhoneNumber(getApplicationContext());
        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .setSampleMessageSelect(new CallSaveBody(mPrefManager.getUseId(), msg.service_state, "Y", msg.idx, "1", mPrefManager.getServerToken(), myNumber))
                .enqueue(new ApiCallback<DefaultResult>() {
                    @Override
                    public void onSuccess(final DefaultResult response) {
                        // Null 체크 추가 (2026-02-12 크래시 수정)
                        if (response == null || response.token_res == null) {
                            Log.e("CBMChoiceListActivity", "콜백 저장 응답이 null입니다");
                            return;
                        }

                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, regdate);

                        if (response.token_res.equals("0")) {
                            android.app.AlertDialog.Builder ab = new android.app.AlertDialog.Builder(CBMChoiceListActivity.this);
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
                                    mPrefManager.setTopic("");
                                    mPrefManager.setCardLink("");
                                    RetrofitManager.retrofitCall(CBMChoiceListActivity.this);
                                    Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, "");
                                    Utils.PutSharedPreference(CBMChoiceListActivity.this, "MEM_CODE", "");

                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);

                                    Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK3, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK5, false);

                                    Intent intent = new Intent(CBMChoiceListActivity.this, LogInActivity.class);
                                    startActivity(intent);

                                    OnlyOneApplication.FinishAct();
                                }
                            });

                            android.app.AlertDialog alert = ab.create();

                            if (!alert.isShowing()) {
                                alert.show();
                            }
                        }
                    }

                    @Override
                    public void onFail(int error, String msg) {
                        Log.d("CHECK", "msg:" + msg);
                    }

                    @Override
                    public void onTokenError() {
                    }
                });
    }

    /**
     * 화면 순서대로 이미지 다운로드 (화면에 보이는 것 우선)
     */
    @SuppressLint("StaticFieldLeak")
    private void downloadImagesByScreenOrder(final SampleMessageResult.items[] items) {
        new Thread(() -> {
            try {
                // Adapter에 표시된 순서대로 DB 조회 (화면 순서)
                List<CallMsg> screenOrderMsgs = AppDatabase.getInstance(mContext).getCallMsgDao().getAll();

                if (screenOrderMsgs == null || screenOrderMsgs.isEmpty()) {
                    Log.d("CBMChoiceListActivity", "DB에 데이터 없음");
                    return;
                }

                Log.d("CBMChoiceListActivity", "★ 화면 순서 다운로드 - 총 " + screenOrderMsgs.size() + "개");

                // API items를 Map으로 변환 (idx를 키로)
                java.util.Map<String, SampleMessageResult.items> itemsMap = new java.util.HashMap<>();
                for (SampleMessageResult.items item : items) {
                    itemsMap.put(item.idx, item);
                }

                // 우선순위 1: 화면에 보이는 첫 15개
                int priorityCount = Math.min(15, screenOrderMsgs.size());
                java.util.concurrent.ExecutorService priorityExecutor =
                    java.util.concurrent.Executors.newFixedThreadPool(3);

                Log.d("CBMChoiceListActivity", "★ 우선순위 다운로드 시작: 0~" + (priorityCount-1));
                for (int i = 0; i < priorityCount; i++) {
                    final CallMsg dbMsg = screenOrderMsgs.get(i);
                    final SampleMessageResult.items apiItem = itemsMap.get(dbMsg.idx);
                    final int position = i;

                    if (apiItem != null && apiItem.image != null && apiItem.image.length() > 0) {
                        priorityExecutor.execute(() -> downloadSingleImage(dbMsg, apiItem, position, true));
                    }
                }
                priorityExecutor.shutdown();

                // 우선순위 2: 나머지 (백그라운드)
                if (screenOrderMsgs.size() > priorityCount) {
                    java.util.concurrent.ExecutorService backgroundExecutor =
                        java.util.concurrent.Executors.newFixedThreadPool(2);

                    Log.d("CBMChoiceListActivity", "★ 백그라운드 다운로드 시작: " + priorityCount + "~" + (screenOrderMsgs.size()-1));
                    for (int i = priorityCount; i < screenOrderMsgs.size(); i++) {
                        final CallMsg dbMsg = screenOrderMsgs.get(i);
                        final SampleMessageResult.items apiItem = itemsMap.get(dbMsg.idx);
                        final int position = i;

                        if (apiItem != null && apiItem.image != null && apiItem.image.length() > 0) {
                            backgroundExecutor.execute(() -> downloadSingleImage(dbMsg, apiItem, position, false));
                        }
                    }
                    backgroundExecutor.shutdown();
                }

            } catch (Exception e) {
                Log.e("CBMChoiceListActivity", "화면 순서 다운로드 에러", e);
            }
        }).start();
    }

    /**
     * 단일 이미지 다운로드
     */
    @SuppressLint("StaticFieldLeak")
    private void downloadSingleImage(CallMsg dbMsg, SampleMessageResult.items apiItem, int position, boolean isPriority) {
        try {
            String imgUrl = apiItem.image;
            if (imgUrl.contains("http://")) {
                imgUrl = imgUrl.replace("http://", "https://");
            }

            String priority = isPriority ? "[우선]" : "[백그라운드]";
            Log.d("CBMChoiceListActivity", "★ " + priority + " 다운로드 시작 #" + position + " idx=" + dbMsg.idx);

            final String finalUrl = imgUrl;
            DownloadExUtil downloader = new DownloadExUtil(mContext, finalUrl,
                (position + 1) + dbMsg.idx + System.currentTimeMillis() + ".png") {
                @Override
                public void callback(String result) {
                    Log.d("CBMChoiceListActivity", "★ " + priority + " 다운로드 완료 #" + position + " seq=" + dbMsg.seq);
                    new Thread(() -> {
                        AppDatabase.getInstance(mContext).getCallMsgDao().updateImgPath(dbMsg.seq, result);
                        runOnUiThread(() -> {
                            if (mAdapter != null) {
                                mAdapter.updateImagePath(dbMsg.seq, result);
                            }
                        });
                    }).start();
                }

                @Override
                public void fail(String result) {
                    Log.e("CBMChoiceListActivity", priority + " 다운로드 실패 #" + position + " idx=" + dbMsg.idx);
                }
            };
            runOnUiThread(() -> downloader.execute());

        } catch (Exception e) {
            Log.e("CBMChoiceListActivity", "이미지 다운로드 에러", e);
        }
    }

    private void downloadImagesInBackground(SampleMessageResult.items[] items, List<CallMsg> dbMsgs) {
        Log.d("CBMChoiceListActivity", "★ downloadImagesInBackground 시작 - items: " + items.length + ", dbMsgs: " + dbMsgs.size());
        java.util.concurrent.ExecutorService executor =
            java.util.concurrent.Executors.newFixedThreadPool(5);

        int imageCount = 0;
        for (int i = 0; i < items.length; i++) {
            final SampleMessageResult.items msg = items[i];
            final int index = i;
            // idx로 매칭하여 DB의 seq 찾기
            long targetSeq = -1;
            for (CallMsg dbMsg : dbMsgs) {
                if (dbMsg.idx != null && dbMsg.idx.equals(msg.idx)) {
                    targetSeq = dbMsg.seq;
                    break;
                }
            }
            final long seq = targetSeq;

            if (msg.image != null && msg.image.length() > 0 && seq > 0) {
                imageCount++;
                Log.d("CBMChoiceListActivity", "★ 이미지 다운로드 예약 #" + imageCount + " idx=" + msg.idx + " seq=" + seq + " url=" + msg.image.substring(0, Math.min(50, msg.image.length())));
                executor.execute(() -> {
                    try {
                        String imgUrl = msg.image;
                        if (imgUrl.contains("http://")) {
                            imgUrl = imgUrl.replace("http://", "https://");
                        }
                        @SuppressLint("StaticFieldLeak") DownloadExUtil downloader = new DownloadExUtil(mContext, imgUrl, (index + 1) + msg.idx + System.currentTimeMillis() + ".png") {
                            @Override
                            public void callback(String result) {
                                Log.d("CBMChoiceListActivity", "★ 이미지 다운로드 완료 seq=" + seq + " path=" + result);
                                new Thread(() -> {
                                    AppDatabase.getInstance(mContext).getCallMsgDao().updateImgPath(seq, result);
                                    runOnUiThread(() -> {
                                        if (mAdapter != null) {
                                            mAdapter.updateImagePath(seq, result);
                                        }
                                    });
                                }).start();
                            }

                            @Override
                            public void fail(String result) {
                                Log.d("CBMChoiceListActivity", "Image download failed for idx: " + msg.idx);
                            }
                        };
                        runOnUiThread(() -> downloader.execute());
                    } catch (Exception e) {
                        Log.e("CBMChoiceListActivity", "이미지 다운로드 에러", e);
                    }
                });
            }
        }
        executor.shutdown();
    }

    public void setDirEmpty(String dirName) {

        String path = Environment.getExternalStorageDirectory().toString() + File.separator + dirName;
        File dir = new File(path);
        File[] childFileList = dir.listFiles();
        if (dir.exists()) {
            for (File childFile : childFileList) {
                if (childFile.isDirectory()) {
                    setDirEmpty(childFile.getAbsolutePath()); //하위 디렉토리
                } else {
                    childFile.delete(); //하위 파일
                }
            }
        }
    }

    private void saveImageCallBack(final int position, final SampleMessageResult.items msg, final String update) {
        if (msg.image != null && msg.image.length() > 0) {
            try {
                String imgUrl = msg.image;
                if (imgUrl.contains("http://")) {
                    imgUrl = imgUrl.replace("http://", "https://");
                }
                @SuppressLint("StaticFieldLeak") DownloadExUtil downloader = new DownloadExUtil(mContext, imgUrl, (position + 1) + msg.idx + System.currentTimeMillis() + ".png") {

                    @Override
                    public void callback(String result) {
                        final CallMsg dMsg = new CallMsg();

                        dMsg.category = "콜백" + (position + 1);
                        dMsg.title = msg.title;
                        dMsg.contents = msg.content;
                        dMsg.service_state = msg.service_state;
                        dMsg.idx = msg.idx;

                        dMsg.imgpath = result;
                        dMsg.regdate = System.currentTimeMillis() + Integer.parseInt(msg.idx);
                        dMsg.updateDate = update;
                        dMsg.type = msg.type;


                        new Thread(() -> {
                            mMessageList.add(dMsg);
                            callPulsCount++;
                            if (callPulsCount == itemSize) {
                                setCallBackListSave(update);
                            }
                        }).start();
                    }

                    @Override
                    public void fail(String result) {
                        super.onCancelled();

                        final CallMsg dMsg = new CallMsg();

                        dMsg.category = "콜백" + (position + 1);
                        dMsg.title = msg.title;
                        dMsg.contents = msg.content;
                        dMsg.service_state = msg.service_state;
                        dMsg.idx = msg.idx;

                        dMsg.regdate = System.currentTimeMillis() + Integer.parseInt(msg.idx);
                        dMsg.updateDate = update;
                        dMsg.type = msg.type;

                        new Thread(() -> {
                            mMessageList.add(dMsg);
                            callPulsCount++;
                            if (callPulsCount == itemSize) {
                                setCallBackListSave(update);
                            }
                        }).start();

                    }

                };
                downloader.execute();
            } catch (Exception e) {
            }

        } else {
            final CallMsg dMsg = new CallMsg();

            dMsg.category = "콜백" + (position + 1);
            dMsg.title = msg.title;
            dMsg.contents = msg.content;
            dMsg.service_state = msg.service_state;
            dMsg.idx = msg.idx;

            dMsg.imgpath = "";
            dMsg.regdate = System.currentTimeMillis() + Integer.parseInt(msg.idx);
            dMsg.updateDate = update;
            dMsg.type = msg.type;

            new Thread(() -> {
                mMessageList.add(dMsg);
                callPulsCount++;
                if (callPulsCount == itemSize) {
                    setCallBackListSave(update);
                }
            }).start();
        }

    }

    private void setCallBackListSave(final String update) {
        Handler handler = new Handler(Looper.getMainLooper());
        handler.post(() -> progress_relative.setVisibility(View.GONE));

        new Thread(() -> {
            AppDatabase.getInstance(mContext).getCallMsgDao().deleteCall(Utils.GetStringSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE));

            for (int i = 0; i < mMessageList.size(); i++) {
                if (mMessageList.get(i).type.equals("1")) {
                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, mMessageList.get(i).regdate);
                    Handler handler1 = new Handler(Looper.getMainLooper());
                    handler1.post(new Runnable() {
                        @Override
                        public void run() {

                            Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                            Utils.PutSharedPreference(mContext, PREF_CHECK4, true);
                        }
                    });

                } else if (mMessageList.get(i).type.equals("2")) {
                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, mMessageList.get(i).regdate);

                    Handler handler1 = new Handler(Looper.getMainLooper());
                    handler1.post(new Runnable() {
                        @Override
                        public void run() {

                            Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                            Utils.PutSharedPreference(mContext, PREF_CHECK5, true);
                        }
                    });

                } else if (mMessageList.get(i).type.equals("3")) {
                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, mMessageList.get(i).regdate);
                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, mMessageList.get(i).regdate);
                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, true);

                    Utils.PutSharedPreference(mContext, PREF_CHECK4, true);
                    Utils.PutSharedPreference(mContext, PREF_CHECK5, true);

                    Handler handler1 = new Handler(Looper.getMainLooper());
                    handler1.post(() -> {
                        Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                        Utils.PutSharedPreference(mContext, PREF_CHECK4, true);
                        Utils.PutSharedPreference(mContext, PREF_CHECK5, true);
                    });

                }
                Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, update);
                AppDatabase.getInstance(mContext).getCallMsgDao().insert(mMessageList.get(i));
            }

            runOnUiThread(this::init);

        }).start();


    }


}
