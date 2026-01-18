package mms5.onepagebook.com.onlyonesms;

import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK;
import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP;
import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;

import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.io.File;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackCheckBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackDenyBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallTypeGetBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallTypeSetBody;
import mms5.onepagebook.com.onlyonesms.api.body.SignInBody;
import mms5.onepagebook.com.onlyonesms.api.response.CallTypeResult;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.api.response.SampleMessageResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.common.RadioGridGroup;
import mms5.onepagebook.com.onlyonesms.db.AppDatabase;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBHelperDao;
import mms5.onepagebook.com.onlyonesms.db.entity.CallMsg;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.model.UserInfo;
import mms5.onepagebook.com.onlyonesms.util.DownloadExUtil;
import mms5.onepagebook.com.onlyonesms.util.Utils;

/**
 * Created by jeonghopark on 2019-07-11.
 */
public class CBMDoor2Activity extends AppCompatActivity implements Constants, View.OnClickListener,
        CompoundButton.OnCheckedChangeListener {

    private Context mContext;
    private CheckBox mCheckBox1;
    private CheckBox mCheckBox2;
    private CheckBox mCheckBox3;
    private CheckBox mCheckBox4;
    private CheckBox mCheckBox5;

    private LinearLayout mLayoutMsgChoice;
    private LinearLayout mLayoutMsgChoice2;

    private RadioGridGroup radGroup1;
    private RadioButton rg_btn1;
    private RadioButton rg_btn2;
    private RadioButton rg_btn3;
    private RadioButton rg_btn4;

    private PreferenceManager mPrefManager;

    private SQLiteDBHelperDao sQLiteDBHelperDao = null;

    private ArrayList<CallMsg> mMessageList = new ArrayList<>();

    private RelativeLayout progress_relative;

    private int callPulsCount = 0;
    private int itemSize = 0;

    final Handler handler = new Handler() {
        public void handleMessage(Message msg) {
            try {
                Bundle bundle = msg.getData();
//                saveImageCallBack(bundle.get("position") , bundle.get("update"));
            } catch (Exception e) {

            }
        }
    };


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cbm_door2);
        mPrefManager = PreferenceManager.getInstance(getApplicationContext());
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        OnlyOneApplication.mActLst.add(new java.lang.ref.WeakReference<>(this));

        mContext = getApplicationContext();

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowCustomEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        findViewById(R.id.btn_cb_reg).setOnClickListener(this);
        findViewById(R.id.iv_home).setOnClickListener(this);
        findViewById(R.id.iv_menu).setOnClickListener(this);
        findViewById(R.id.btn_remove_reg).setOnClickListener(this);

        mCheckBox1 = findViewById(R.id.check1);
        mCheckBox2 = findViewById(R.id.check2);
        mCheckBox3 = findViewById(R.id.check3);
        mCheckBox4 = findViewById(R.id.check4);
        mCheckBox5 = findViewById(R.id.check5);
        progress_relative = findViewById(R.id.progress_relative);

        mLayoutMsgChoice = findViewById(R.id.ll_choice_msg);
        mLayoutMsgChoice2 = findViewById(R.id.ll_choice_msg2);

        radGroup1 = findViewById(R.id.radGroup1);
        rg_btn1 = findViewById(R.id.rg_btn1);
        rg_btn2 = findViewById(R.id.rg_btn2);
        rg_btn3 = findViewById(R.id.rg_btn3);
        rg_btn4 = findViewById(R.id.rg_btn4);


        int sendType = Utils.GetIntSharedPreferenceNew(this, PREF_SMS_SEND_TYPE);
        if (sendType == 1) {
            radGroup1.check(R.id.rg_btn1);
        } else if (sendType == 2) {
            radGroup1.check(R.id.rg_btn2);
        } else if (sendType == 3) {
            radGroup1.check(R.id.rg_btn3);
        } else if (sendType == 4) {
            radGroup1.check(R.id.rg_btn4);
        }
        sQLiteDBHelperDao = new SQLiteDBHelperDao(this);
        rg_btn1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                if (b) {
                    setCallbackType(CBMDoor2Activity.this, "0");
                    sQLiteDBHelperDao.updateConfiguration();
                    Utils.PutSharedPreference(CBMDoor2Activity.this, PREF_SMS_SEND_TYPE, 1);
                }
            }
        });
        rg_btn2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                if (b) {
                    setCallbackType(CBMDoor2Activity.this, "1");
                    sQLiteDBHelperDao.updateConfiguration();
                    Utils.PutSharedPreference(CBMDoor2Activity.this, PREF_SMS_SEND_TYPE, 2);
                }
            }
        });
        rg_btn3.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                if (b) {
                    setCallbackType(CBMDoor2Activity.this, "2");
                    sQLiteDBHelperDao.updateConfiguration();
                    Utils.PutSharedPreference(CBMDoor2Activity.this, PREF_SMS_SEND_TYPE, 3);
                }
            }
        });
        rg_btn4.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                if (b) {
                    setCallbackType(CBMDoor2Activity.this, "3");
                    sQLiteDBHelperDao.updateConfiguration();
                    Utils.PutSharedPreference(CBMDoor2Activity.this, PREF_SMS_SEND_TYPE, 4);
                }
            }
        });

        mCheckBox1.setChecked(Utils.GetBooleanSharedPreference(mContext, PREF_CHECK1));
        mCheckBox2.setChecked(Utils.GetBooleanSharedPreference(mContext, PREF_CHECK2));
        mCheckBox3.setChecked(Utils.GetBooleanSharedPreference(mContext, PREF_CHECK3));
        mCheckBox4.setChecked(Utils.GetBooleanSharedPreference(mContext, PREF_CHECK4));
        mCheckBox5.setChecked(Utils.GetBooleanSharedPreference(mContext, PREF_CHECK5));

        mCheckBox1.setOnCheckedChangeListener(this);
        mCheckBox2.setOnCheckedChangeListener(this);
        mCheckBox3.setOnCheckedChangeListener(this);
        mCheckBox4.setOnCheckedChangeListener(this);
        mCheckBox5.setOnCheckedChangeListener(this);


        mLayoutMsgChoice.setOnClickListener(this);
        mLayoutMsgChoice2.setOnClickListener(this);


        if (Utils.GetBooleanSharedNewPreference(mContext, PREF_CHECK4)) {
            mLayoutMsgChoice.setVisibility(View.VISIBLE);
        } else {
            mLayoutMsgChoice.setVisibility(View.GONE);
        }

        if (Utils.GetBooleanSharedNewPreference(mContext, PREF_CHECK5)) {
            mLayoutMsgChoice2.setVisibility(View.VISIBLE);
        } else {
            mLayoutMsgChoice2.setVisibility(View.GONE);
        }

        File directory = new File(Environment.getExternalStorageDirectory(), DOWNLOAD_DIR);
        try {
            if (!directory.exists()) {
                directory.mkdirs();
            }
        } catch (Exception e) {
        }

    }


    @Override
    protected void onResume() {
        super.onResume();
        new Thread(() -> {
            mMessageList.clear();
            saveDefaultMsg();
        }).start();

        getCallbackType(this);
    }

    @Override
    public void onBackPressed() {
        if (Utils.GetBooleanSharedNewPreference(mContext, PREF_CHECK4)) {
            long msg = Utils.GetLongSharedPreference(mContext, PREF_CB_AUTO_MSG);
            if (msg == 0) {
                Toast.makeText(getApplicationContext(), R.string.please_choice_msg, Toast.LENGTH_LONG).show();
            } else {
                super.onBackPressed();
            }
        } else if (Utils.GetBooleanSharedNewPreference(mContext, PREF_CHECK5)) {
            long msg = Utils.GetLongSharedPreference(mContext, PREF_CB_AUTO_MSG2);
            if (msg == 0) {
                Toast.makeText(getApplicationContext(), R.string.please_choice_ms1g, Toast.LENGTH_LONG).show();
            } else {
                super.onBackPressed();
            }
        } else {
            super.onBackPressed();
        }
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

    @Override
    public void onClick(View view) {
        int vid = view.getId();

        if (vid == R.id.btn_cb_reg) {
            Intent i = new Intent(CBMDoor2Activity.this, CBMListActvitity.class);
// Intent i = new Intent(CBMDoor2Activity.this, CBMNewChoiceListActivity.class);
            i.putExtra(EXTRA_FROM_DOOR, "DOOR");
            startActivity(i);
        } else if (vid == R.id.iv_menu) {
            startActivity(new Intent(CBMDoor2Activity.this, LogActivity.class));
        } else if (vid == R.id.iv_home) {
            if (Utils.GetBooleanSharedNewPreference(mContext, PREF_CHECK4)) {
                long msg = Utils.GetLongSharedPreference(mContext, PREF_CB_AUTO_MSG);
                if (msg == 0) {
                    Toast.makeText(getApplicationContext(), R.string.please_choice_msg, Toast.LENGTH_LONG).show();
                } else {
                    finish();
                }
            } else {
                finish();
            }
        } else if (vid == R.id.ll_choice_msg) {
            Intent i = new Intent(CBMDoor2Activity.this, CBMChoiceListActivity.class);
            i.putExtra(EXTRA_FROM_DOOR, "DOOR");
            startActivity(i);
        } else if (vid == R.id.ll_choice_msg2) {
            Intent i = new Intent(CBMDoor2Activity.this, CBMChoiceList2Activity.class);
            i.putExtra(EXTRA_FROM_DOOR, "DOOR");
            startActivity(i);
        } else if (vid == R.id.btn_remove_reg) {
            try {
                String str = "?userid=" + URLEncoder.encode(mPrefManager.getUseId(), "UTF-8");
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(RetrofitManager.BASE_URL + "/event/add_deny_multiple.php" + str));
                startActivity(intent);
            } catch (UnsupportedEncodingException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
        int vid = buttonView.getId();

        if (vid == R.id.check1) {
            Utils.PutSharedPreference(mContext, PREF_CHECK1, isChecked);
        } else if (vid == R.id.check2) {
            Utils.PutSharedPreference(mContext, PREF_CHECK2, isChecked);
            if (isChecked) {
                Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                mCheckBox4.setChecked(false);
            }
        } else if (vid == R.id.check3) {
            Utils.PutSharedPreference(mContext, PREF_CHECK3, isChecked);
        } else if (vid == R.id.check4) {
            Utils.PutSharedPreference(mContext, PREF_CHECK4, isChecked);
            if (isChecked) {
                mLayoutMsgChoice.setVisibility(View.VISIBLE);
                Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                mCheckBox2.setChecked(false);

                Intent i = new Intent(CBMDoor2Activity.this, CBMChoiceListActivity.class);
                i.putExtra(EXTRA_FROM_DOOR, "DOOR");
                startActivity(i);

                selectMessage("1", "1");

            } else {
                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                mLayoutMsgChoice.setVisibility(View.GONE);
                selectMessage("1", "0");
            }
        } else if (vid == R.id.check5) {
            Utils.PutSharedPreference(mContext, PREF_CHECK5, isChecked);
            if (isChecked) {
                mLayoutMsgChoice2.setVisibility(View.VISIBLE);

                Intent i = new Intent(CBMDoor2Activity.this, CBMChoiceList2Activity.class);
                i.putExtra(EXTRA_FROM_DOOR, "DOOR");
                startActivity(i);

                selectMessage("2", "1");
            } else {

                Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                mLayoutMsgChoice2.setVisibility(View.GONE);
                selectMessage("2", "0");
            }
        }
    }

    private void saveDefaultMsg() {

        String myPhoneNumber = Utils.getPhoneNumber(this);
        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .getSampleMessage(mPrefManager.getUseId(), mPrefManager.getServerToken(), myPhoneNumber)
                .enqueue(new ApiCallback<SampleMessageResult>() {
                    @Override
                    public void onSuccess(final SampleMessageResult response) {


                        if (response.token_res.equals("0")) {
                            AlertDialog.Builder ab = new AlertDialog.Builder(CBMDoor2Activity.this);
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
                                    RetrofitManager.retrofitCall(CBMDoor2Activity.this);
                                    Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, "");
                                    Utils.PutSharedPreference(CBMDoor2Activity.this, "MEM_CODE", "");

                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);

                                    Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK3, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK5, false);

                                    Intent intent = new Intent(CBMDoor2Activity.this, LogInActivity.class);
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
                            if (!response.update.equals(Utils.GetStringSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE))) {
                                try {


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
                                                AppDatabase.getInstance(mContext).getCallMsgDao().deleteAll();
                                            } catch (Exception e) {
                                            }

                                        }
                                    }).start();

                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);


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
                                    });

                                } catch (Exception e) {
                                }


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
                try {
                    AppDatabase.getInstance(mContext).getCallMsgDao().deleteCall(Utils.GetStringSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE));
                }catch (Exception e) {
                    Log.d("CHECK", "삭제에러"+ e);
                }

                for (int i = 0; i < mMessageList.size(); i++) {
                    if (mMessageList.get(i).type.equals("1")) {
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, mMessageList.get(i).regdate);
                        Handler handler = new Handler(Looper.getMainLooper());
                        handler.post(new Runnable() {
                            @Override
                            public void run() {

                                Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                                Utils.PutSharedPreference(mContext, PREF_CHECK4, true);
                                mCheckBox1.setChecked(false);

                                mLayoutMsgChoice.setVisibility(View.VISIBLE);
                                mCheckBox4.setOnCheckedChangeListener(null);
                                mCheckBox4.setChecked(true);
                                mCheckBox4.setOnCheckedChangeListener(CBMDoor2Activity.this);
                            }
                        });

                    } else if (mMessageList.get(i).type.equals("2")) {
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, mMessageList.get(i).regdate);

                        Handler handler = new Handler(Looper.getMainLooper());
                        handler.post(new Runnable() {
                            @Override
                            public void run() {

                                Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                mCheckBox2.setChecked(false);
                                Utils.PutSharedPreference(mContext, PREF_CHECK5, true);
                                mLayoutMsgChoice2.setVisibility(View.VISIBLE);

                                mCheckBox5.setOnCheckedChangeListener(null);
                                mCheckBox5.setChecked(true);
                                mCheckBox5.setOnCheckedChangeListener(CBMDoor2Activity.this);
                            }
                        });

                    } else if (mMessageList.get(i).type.equals("3")) {
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, mMessageList.get(i).regdate);
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, mMessageList.get(i).regdate);
                        Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, true);

                        Utils.PutSharedPreference(mContext, PREF_CHECK4, true);
                        Utils.PutSharedPreference(mContext, PREF_CHECK5, true);


                        Handler handler = new Handler(Looper.getMainLooper());
                        handler.post(() -> {

                            mLayoutMsgChoice.setVisibility(View.VISIBLE);
                            Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                            mCheckBox2.setChecked(false);
                            mCheckBox1.setChecked(false);

                            mLayoutMsgChoice2.setVisibility(View.VISIBLE);

                            Utils.PutSharedPreference(mContext, PREF_CHECK4, true);
                            Utils.PutSharedPreference(mContext, PREF_CHECK5, true);

                            mCheckBox4.setOnCheckedChangeListener(null);
                            mCheckBox5.setOnCheckedChangeListener(null);
                            mCheckBox4.setChecked(true);
                            mCheckBox5.setChecked(true);
                            mCheckBox4.setOnCheckedChangeListener(CBMDoor2Activity.this);
                            mCheckBox5.setOnCheckedChangeListener(CBMDoor2Activity.this);
                        });

                    }
                    Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, update);
                    AppDatabase.getInstance(mContext).getCallMsgDao().insert(mMessageList.get(i));
                }
            }
        }).start();


    }

    private void saveImageCallBack(final int position, final SampleMessageResult.items msg,
                                   final String update) {
        if (msg.image != null && msg.image.length() > 0) {
            try {
                String imgUrl = msg.image;
                if (imgUrl.contains("http://")) {
                    imgUrl = imgUrl.replace("http://", "https://");
                }
                DownloadExUtil downloader = new DownloadExUtil(mContext, imgUrl, (position + 1) + msg.idx + System.currentTimeMillis() + ".png") {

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
//                                mMessageListSave.add(dMsg);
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
//                                mMessageListSave.add(dMsg);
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
                    callPulsCount++;
                    if (callPulsCount == itemSize) {
                        setCallBackListSave(update);
                    }
                }
            }).start();
        }

    }

    private void selectMessage(String type, String checkType) {
        String myNumber = Utils.getPhoneNumber(getApplicationContext());
        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .setCallBackCheck(new CallBackCheckBody(mPrefManager.getUseId(), "Y", type, checkType, mPrefManager.getServerToken(), myNumber))
                .enqueue(new ApiCallback<DefaultResult>() {
                    @Override
                    public void onSuccess(DefaultResult response) {
                        if (response.token_res.equals("0")) {
                            android.app.AlertDialog.Builder ab = new android.app.AlertDialog.Builder(CBMDoor2Activity.this);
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
                                    RetrofitManager.retrofitCall(CBMDoor2Activity.this);
                                    Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, "");
                                    Utils.PutSharedPreference(CBMDoor2Activity.this, "MEM_CODE", "");

                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);

                                    Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK3, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK5, false);

                                    Intent intent = new Intent(CBMDoor2Activity.this, LogInActivity.class);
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
                    }

                    @Override
                    public void onTokenError() {

                    }

                });
    }


    public static Uri path2uri(Context context, String filePath) {
        Cursor cursor = context.getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, null, "_data = '" + filePath + "'", null, null);

        cursor.moveToNext();
        int id = cursor.getInt(cursor.getColumnIndex("_id"));
        Uri uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);

        return uri;
    }

    private void getCallbackType(Context context) {
        try {
            RetrofitManager.retrofit(context).create(Client.class)
                    .getCallType(new CallTypeGetBody(mPrefManager.getUseId(), "get"))
                    .enqueue(new ApiCallback<CallTypeResult>() {
                        @Override
                        public void onSuccess(CallTypeResult response) {
                            try {
                                int type = Integer.parseInt(response.type) + 1;
                                if (type == 1) {
                                    radGroup1.check(R.id.rg_btn1);
                                } else if (type == 2) {
                                    radGroup1.check(R.id.rg_btn2);
                                } else if (type == 3) {
                                    radGroup1.check(R.id.rg_btn3);
                                } else if (type == 4) {
                                    radGroup1.check(R.id.rg_btn4);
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
        } catch (Exception ignored) {
        }
    }

    private void setCallbackType(Context context, String type) {
        try {
            RetrofitManager.retrofit(context).create(Client.class)
                    .setCallType(new CallTypeSetBody(mPrefManager.getUseId(), "set", type))
                    .enqueue(new ApiCallback<CallTypeResult>() {
                        @Override
                        public void onSuccess(CallTypeResult response) {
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
