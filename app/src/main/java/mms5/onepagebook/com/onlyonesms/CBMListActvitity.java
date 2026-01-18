package mms5.onepagebook.com.onlyonesms;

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
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.klinker.android.send_message.ApnUtils;

import org.apache.commons.text.StringEscapeUtils;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.List;

import mms5.onepagebook.com.onlyonesms.adapter.CallMsgAdapter;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CBMSendBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackDeleteBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.api.response.SampleMessageResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.db.AppDatabase;
import mms5.onepagebook.com.onlyonesms.db.CallConfigurationVo;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBHelperDao;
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
 * Created by jeonghopark on 2019-07-11.
 */
public class CBMListActvitity extends AppCompatActivity implements Constants, View.OnClickListener {
    private final int HANDLER_SEND = 301;
    private final int REQ_UPDATE = 500;

    private Context mContext;

    private SwipeRefreshLayout mSrl;
    private RecyclerView mRv;
    private LinearLayoutManager mLayoutManager;
    private CallMsgAdapter mAdapter;
    private TextView mTvPhoneNumber;
    private TextView mTvName;
    private RelativeLayout mLayoutPhoneNumber;
    private RelativeLayout setCallList;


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
        setContentView(R.layout.activity_cbm_list);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        OnlyOneApplication.mActLst.add(new java.lang.ref.WeakReference<>(this));

        mContext = getApplicationContext();
        mPrefManager = PreferenceManager.getInstance(getApplicationContext());

        mTvPhoneNumber = findViewById(R.id.tv_phonenum);
        mTvName = findViewById(R.id.tv_name);
        mLayoutPhoneNumber = findViewById(R.id.ll_phonenum);
        setCallList = findViewById(R.id.set_call_list);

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
        findViewById(R.id.iv_clear).setOnClickListener(this);

        Intent intent = getIntent();

        if(TextUtils.isEmpty(intent.getStringExtra(EXTRA_FROM_DOOR))) {
//            findViewById(R.id.btn_cancel).setVisibility(View.VISIBLE);
            findViewById(R.id.iv_clear).setVisibility(View.VISIBLE);

            setCallList.setVisibility(View.VISIBLE);
            mLayoutPhoneNumber.setVisibility(View.VISIBLE);
            mIsFromMsg = true;
            mSndNumber = intent.getStringExtra(EXTRA_SND_NUM);
            mTvPhoneNumber.setText(makePhonenum(mSndNumber));
            mTvName.setText(getDisplayName(mSndNumber));
            Utils.Log("CBMListActivity mSndNumber => " + mSndNumber);
        } else {
            setCallList.setVisibility(View.GONE);
            mLayoutPhoneNumber.setVisibility(View.GONE);
            mIsFromMsg = false;
            mSndNumber = "";
        }

        mProgressDialog = new ProgressDialog(CBMListActvitity.this);

    }

    @Override
    protected void onResume() {
        super.onResume();
        init();

    }

    @Override
    public void onClick(View view) {
        int vid = view.getId();

        if (vid == R.id.btn_write) {
            Intent i = new Intent(CBMListActvitity.this, CBMReg2Activity.class);
            startActivity(i);
        } else if (vid == R.id.iv_clear || vid == R.id.btn_cancel || vid == R.id.iv_home) {
            if(OnlyOneApplication.mainOpen) {
                finish();
            } else {
                startActivity(new Intent(CBMListActvitity.this, HomeActivity.class));
                finish();
            }
        } else if (vid == R.id.iv_menu) {
            startActivity(new Intent(CBMListActvitity.this, LogActivity.class));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        Utils.Log("requestCode ==> " + requestCode + ", resultCode ==> " + resultCode);
        if(requestCode == REQ_UPDATE) {
            if(resultCode == Activity.RESULT_OK) {
                finish();
            }
        }
    }

    @Override
    public void onBackPressed() {
        if(mIsFromMsg) {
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
        if(p.length() == 11) {
            return p.substring(0,3) + "-" + p.substring(3,7) + "-" + p.substring(7,11);
        } else if(p.length() == 10) {
            return p.substring(0,3) + "-" + p.substring(3,6) + "-" + p.substring(6,10);
        } else {
            return p;
        }
    }

    private void init() {
        if (mAdapter != null) {
            mAdapter.removeAll();
        }

        mRv.setHasFixedSize(true);
        mRv.setLayoutManager(mLayoutManager);
        mAdapter = new CallMsgAdapter(mContext, mIsFromMsg, Utils.GetLongSharedPreference(mContext, PREF_CB_AUTO_MSG)) {
            @Override
            public void load() {
                loadData();
            }

            @Override
            public void onSend(final CallMsg item) {
                if(!TextUtils.isEmpty(mSndNumber)) {
                    mMsgForSending = item;
                    prepareSending();
                }
            }

            @Override
            public void onUpdate(CallMsg item) {
                if(mIsFromMsg) {
                    Intent i = new Intent(CBMListActvitity.this, CBMUpdate2Activity.class);
                    i.putExtra(EXTRA_SND_NUM, mSndNumber);
                    i.putExtra("data", item);
                    startActivityForResult(i, REQ_UPDATE);
                } else {
                    Intent i = new Intent(CBMListActvitity.this, CBMUpdateActivity.class);
                    i.putExtra("data", item);
                    startActivity(i);
                }
            }

            @Override
            public void onContents(int pos) {
                mAdapter.selected(pos);
            }

            @Override
            public void onDel(final CallMsg item) {

                if(item.regdate == Utils.GetLongSharedPreference(mContext, PREF_CB_AUTO_MSG2) || item.regdate == Utils.GetLongSharedPreference(mContext, PREF_CB_AUTO_MSG)) {
                    AlertDialog.Builder builder = new AlertDialog.Builder(CBMListActvitity.this);
                    builder.setCancelable(false);

                    builder.setTitle("알림");
                    builder.setMessage("현재 사용중인 콜백은 삭제할 수 없습니다.\n 콜백 선택 해제 후 삭제해주세요.");

                    builder.setPositiveButton(getString(R.string.ok), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int arg1) {
                            dialog.dismiss();
                        }
                    });

                    if (CBMListActvitity.this.isFinishing() == false) {
                        builder.show();
                    }
                }else {
                    AlertDialog.Builder builder = new AlertDialog.Builder(CBMListActvitity.this);
                    builder.setCancelable(false);

                    builder.setTitle(getString(R.string.msg_delete));
                    builder.setMessage(getString(R.string.q_msg_delete));

                    builder.setPositiveButton(getString(R.string.delete), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int arg1) {
                            deleteMessage(item);
                            dialog.dismiss();
                        }
                    });

                    builder.setNegativeButton(getString(R.string.cancel), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int arg1) {
                            dialog.dismiss();
                        }
                    });

                    if (CBMListActvitity.this.isFinishing() == false) {
                        builder.show();
                    }
                }



            }
        };

        mRv.setAdapter(mAdapter);
        mAdapter.load();
    }

    private void showFinDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(CBMListActvitity.this);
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

        if (CBMListActvitity.this.isFinishing() == false) {
            builder.show();
        }
    }

    private void loadData() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                mMsgs = null;
                mMsgs = AppDatabase
                        .getInstance(mContext)
                        .getCallMsgDao()
                        .getAll();

                mAdapter.add(mMsgs);

                Handler handler = new Handler(Looper.getMainLooper());
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        mAdapter.notifyDataSetChanged();
                    }
                } );

            }
        }).start();

        if (mSrl.isRefreshing()) {
            mSrl.setRefreshing(false);
        }
    }

    final Handler handler = new Handler() {
        public void handleMessage(Message msg) {
            if (msg.what == 1) {
                mAdapter.remove((CallMsg) msg.obj);
            } else if (msg.what == HANDLER_SEND) {
                Utils.PutSharedPreference(mContext, PREF_CB_MSG_SENT, true);
                showFinDialog();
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
            resizeBitmap=bitmap;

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
                        .saveCBMLog(new CBMSendBody(userInfo.id, myNumber, mSndNumber, mMsgForSending.title, mMsgForSending.contents, "1" , preferenceManager.getServerToken() , myNumber))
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
            }catch (Exception e) {
                Utils.Log("SendMsgTask 3 Exception");
            }

            try {
                long now = System.currentTimeMillis();
                SQLiteDBHelperDao sQLiteDBHelperDao = new SQLiteDBHelperDao(mContext);
                sQLiteDBHelperDao.addConfigurationVo(new CallConfigurationVo(now , mSndNumber , 2 , ""));
            }catch (Exception e) {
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
        String[] projection = new String[] { ContactsContract.PhoneLookup.DISPLAY_NAME };

        Cursor cursor = getBaseContext().getContentResolver().query(uri, projection, null, null, null);
        if(cursor != null) {
            if(cursor.moveToFirst()) {
                name = cursor.getString(0);
            }
            cursor.close();
        }

        return name;
    }

    private void deleteMessage(final CallMsg item) {
        try {
            String myNumber = Utils.getPhoneNumber(getApplicationContext());
            RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                    .setCallBackDelete(new CallBackDeleteBody("Y", mPrefManager.getUseId(), item.idx , mPrefManager.getServerToken() , myNumber))
                    .enqueue(new ApiCallback<DefaultResult>() {
                        @Override
                        public void onSuccess(DefaultResult response) {

                            if(response.token_res.equals("0")) {
                                android.app.AlertDialog.Builder ab = new android.app.AlertDialog.Builder(CBMListActvitity.this);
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
                                        RetrofitManager.retrofitCall(CBMListActvitity.this);
                                        Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, "");
                                        Utils.PutSharedPreference(CBMListActvitity.this, "MEM_CODE", "");

                                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);

                                        Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                                        Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                        Utils.PutSharedPreference(mContext, PREF_CHECK3, false);
                                        Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                                        Utils.PutSharedPreference(mContext, PREF_CHECK5, false);

                                        Intent intent = new Intent(CBMListActvitity.this, LogInActivity.class);
                                        startActivity(intent);

                                        OnlyOneApplication.FinishAct();
                                    }
                                });

                                android.app.AlertDialog alert = ab.create();

                                if (!alert.isShowing()) {
                                    alert.show();
                                }
                            }

                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    AppDatabase.getInstance(mContext).getCallMsgDao().delete(item);
                                    Message m = handler.obtainMessage();
                                    m.what = 1;
                                    m.obj = item;
                                    handler.sendMessage(m);
                                }
                            }).start();
                        }

                        @Override
                        public void onFail(int error, String msg) {
                            Utils.Log("SendMsgTask 3 Error");
                        }

                        @Override
                        public void onTokenError() {
                        }

                    });
        }catch (Exception e) {
            Utils.Log("SendMsgTask 3 Exception");
        }
    }

    private void saveDefaultMsg() {
        String myPhoneNumber = Utils.getPhoneNumber(this);
        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .getSampleMessage(mPrefManager.getUseId() , mPrefManager.getServerToken(), myPhoneNumber)
                .enqueue(new ApiCallback<SampleMessageResult>() {
                    @Override
                    public void onSuccess(final SampleMessageResult response) {


                        try {
                            if (!response.update.equals(Utils.GetStringSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE))) {
                                try {
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);
                                    new Thread(new Runnable() {
                                        @Override
                                        public void run() {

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
                                        }
                                    });

                                    Handler handler = new Handler(Looper.getMainLooper());
                                    handler.post(new Runnable() {
                                        @Override
                                        public void run() {
                                            callPulsCount = 0;
                                            progress_relative.setVisibility(View.VISIBLE);

                                            itemSize = response.items.length;
                                            for (int i = 0; i < response.items.length; i++) {
                                                saveImageCallBack(i, response.items[i], response.update);
                                            }
                                        }
                                    } );



                                } catch (Exception e) {
                                }


                            } else {
                                loadData();
                            }
                        } catch (Exception e) {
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

    public void setDirEmpty(String dirName) {
        String path = Environment.getExternalStorageDirectory().toString() +File.separator + dirName;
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
        Handler handler = new Handler(Looper.getMainLooper());
        handler.post(new Runnable() {
            @Override
            public void run() {
                if (msg.image != null && msg.image.length() > 0) {
                    try {
                        String imgUrl = msg.image;
                        if(imgUrl.contains("http://")) {
                            imgUrl = imgUrl.replace("http://", "https://");
                        }
                        DownloadExUtil downloader = new DownloadExUtil(mContext, imgUrl, (position + 1) +msg.idx + System.currentTimeMillis()+ ".png") {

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

                                new Thread(new Runnable() {
                                    @Override
                                    public void run() {
                                        mMessageList.add(dMsg);
                                        mMessageListSave.add(dMsg);
                                        callPulsCount++;
                                        if (callPulsCount == itemSize) {
                                            setCallBackListSave(update);
                                        }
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

                                new Thread(new Runnable() {
                                    @Override
                                    public void run() {
                                        mMessageList.add(dMsg);
                                        mMessageListSave.add(dMsg);
                                        callPulsCount++;
                                        if (callPulsCount == itemSize) {
                                            setCallBackListSave(update);
                                        }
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

                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            mMessageList.add(dMsg);
                            mMessageListSave.add(dMsg);
                            callPulsCount++;
                            if (callPulsCount == itemSize) {
                                setCallBackListSave(update);
                            }
                        }
                    }).start();
                }
            }
        } );
    }

    private void setCallBackListSave(final String update) {
        Handler handler = new Handler(Looper.getMainLooper());
        handler.post(new Runnable() {
            @Override
            public void run() {
                progress_relative.setVisibility(View.GONE);
            }
        });

        new Thread(new Runnable() {
            @Override
            public void run() {
                AppDatabase.getInstance(mContext).getCallMsgDao().deleteCall(Utils.GetStringSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE));

                for (int i = 0; i < mMessageListSave.size(); i++) {
                    if (mMessageListSave.get(i).service_state.equals("1")) {
                        if (mMessageListSave.get(i).type.equals("1")) {
                            Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, mMessageListSave.get(i).regdate);
                        } else if (mMessageListSave.get(i).type.equals("2")) {
                            Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, mMessageListSave.get(i).regdate);
                        } else if (mMessageListSave.get(i).type.equals("3")) {
                            Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, mMessageListSave.get(i).regdate);
                            Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, mMessageListSave.get(i).regdate);
                            Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, true);

                            Utils.PutSharedPreference(mContext, PREF_CHECK4, true);
                            Utils.PutSharedPreference(mContext, PREF_CHECK5, true);

                            Handler handler = new Handler(Looper.getMainLooper());
                            handler.post(new Runnable() {
                                @Override
                                public void run() {
                                    Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                }
                            });


                        }

                        Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, update);
                        AppDatabase.getInstance(mContext).getCallMsgDao().insert(mMessageListSave.get(i));
                        mMessageList.remove(mMessageListSave.get(i));

                        break;
                    }
                }

                for (int i = 0; i < mMessageList.size(); i++) {
                    if (mMessageList.get(i).type.equals("1")) {
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, mMessageList.get(i).regdate);
                    } else if (mMessageList.get(i).type.equals("2")) {
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, mMessageList.get(i).regdate);
                    } else if (mMessageList.get(i).type.equals("3")) {
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, mMessageList.get(i).regdate);
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, mMessageList.get(i).regdate);
                    }
                    Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, update);
                    AppDatabase.getInstance(mContext).getCallMsgDao().insert(mMessageList.get(i));
                }
            }
        }).start();

        loadData();


    }

}
