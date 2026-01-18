package mms5.onepagebook.com.onlyonesms;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.lyrebirdstudio.croppylib.Croppy;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.response.CallResult;
import mms5.onepagebook.com.onlyonesms.api.response.SampleMessageResult;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.crop.CropUtils;
import mms5.onepagebook.com.onlyonesms.db.AppDatabase;
import mms5.onepagebook.com.onlyonesms.db.entity.CallMsg;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.util.DownloadExUtil;
import mms5.onepagebook.com.onlyonesms.util.Utils;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.http.Part;

/**
 * Created by jeonghopark on 2019-07-14.
 */
public class CBMUpdateActivity extends AppCompatActivity implements Constants, View.OnClickListener {

    private final int REQUEST_IMAGE_ALBUM = 201;
    private final int REQUEST_IMAGE_CAPTURE = 202;
    private final int REQUEST_IMAGE_CROP = 203;
    private final int CROP_IMG = 101;
    private Context mContext;


    private Uri mContentUri;
    private String mCurrentPhotoPath;
    private String mRealPath;
    private Bitmap mBmPhoto;

    private int mPhotoGetMode;

    private CallMsg dMsg = new CallMsg();

    private ImageView iv_photo, iv_delete;
    private FrameLayout fl_photo;
    private EditText edt_msg, edt_category, edt_title;
    private Button btn_save;
    private PreferenceManager mPrefManager;

    private int callPulsCount = 0;
    private int itemSize = 0;

    private ArrayList<CallMsg> mMessageList = new ArrayList<>();
    private ArrayList<CallMsg> mMessageListSave = new ArrayList<>();

    private RelativeLayout progress_relative;

    private AlertDialog alertDialog;


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cbm_reg2);
        mPrefManager = PreferenceManager.getInstance(getApplicationContext());
        OnlyOneApplication.mActLst.add(new java.lang.ref.WeakReference<>(this));

        mContext = getApplicationContext();

        iv_photo = findViewById(R.id.iv_photo);
        iv_delete = findViewById(R.id.iv_delete);

        edt_msg = findViewById(R.id.edt_msg);
        edt_category = findViewById(R.id.edt_category);
        edt_title = findViewById(R.id.edt_title);
        progress_relative = findViewById(R.id.progress_relative);

        btn_save = findViewById(R.id.btn_save);
        btn_save.setText(R.string.update);
        btn_save.setOnClickListener(this);


        findViewById(R.id.btn_cancel).setOnClickListener(this);
        findViewById(R.id.iv_menu).setOnClickListener(this);
        findViewById(R.id.iv_home).setOnClickListener(this);

        fl_photo = findViewById(R.id.fl_photo);
        fl_photo.setOnClickListener(this);

        dMsg = (CallMsg)getIntent().getSerializableExtra("data");
        edt_msg.setText(dMsg.contents);
        edt_category.setText(dMsg.category);
        edt_title.setText(dMsg.title);

        mCurrentPhotoPath = dMsg.imgpath;

        if(!TextUtils.isEmpty(mCurrentPhotoPath)) {
            iv_delete.setVisibility(View.VISIBLE);
            mBmPhoto = BitmapFactory.decodeFile(mCurrentPhotoPath);
            Glide.with(this)
                    .load(mBmPhoto)
                    .into(iv_photo);
        }

    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_IMAGE_CAPTURE) {
                if (rotatePhoto()) {
                    Croppy.INSTANCE.start(CBMUpdateActivity.this , CropUtils.INSTANCE.setOption(mContentUri));
                } else {
                    Message msg = new Message();
                    msg.what = REQUEST_IMAGE_CAPTURE;
                    mHandler.sendMessage(msg);
                }
            } else if (requestCode == REQUEST_IMAGE_ALBUM) {
                mContentUri = data.getData();
                mRealPath = getPath(mContentUri);
                Croppy.INSTANCE.start(CBMUpdateActivity.this , CropUtils.INSTANCE.setOption(mContentUri));
            } else if (requestCode == CROP_IMG) {
                iv_delete.setVisibility(View.VISIBLE);
                mCurrentPhotoPath = data.getData().getPath();
                mBmPhoto = BitmapFactory.decodeFile(mCurrentPhotoPath);
                Glide.with(this)
                        .load(mBmPhoto)
                        .into(iv_photo);
            } else if (requestCode == REQUEST_CODE_MSGBOX) {
//                case CropImage.CROP_IMAGE_ACTIVITY_REQUEST_CODE:
//                    CropImage.ActivityResult result = CropImage.getActivityResult(data);
//                    if (resultCode == AppCompatActivity.RESULT_OK) {
//                        Uri resultUri = result.getUri();
//                        mCurrentPhotoPath = resultUri.getPath();
//
//                        iv_delete.setVisibility(View.VISIBLE);
//                        mBmPhoto = BitmapFactory.decodeFile(mCurrentPhotoPath);
//                        Glide.with(this)
//                                .load(mBmPhoto)
//                                .into(iv_photo);
//                    } else if (resultCode == CropImage.CROP_IMAGE_ACTIVITtnY_RESULT_ERROR_CODE) {
//                        Exception error = result.getError();
//                        Utils.Log("CropImage error => " + error.getMessage());
//                    }
//                    break;

                if (resultCode == Activity.RESULT_OK) {
                    finish();
                }
            } else if (requestCode == REQUEST_CODE_IMGBOX) {
                if (resultCode == Activity.RESULT_OK) {
                    mCurrentPhotoPath = data.getStringExtra(EXTRA_IMG_PATH);
                    iv_photo.setVisibility(View.VISIBLE);
                    mBmPhoto = BitmapFactory.decodeFile(mCurrentPhotoPath);
                    Glide.with(this)
                            .load(mBmPhoto)
                            .into(iv_photo);
                }
            }
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onClick(View view) {
        int vid = view.getId();

        if (vid == R.id.btn_save) {
            save();
        } else if (vid == R.id.btn_cancel) {
            finish();
        } else if (vid == R.id.fl_photo) {
            if(mCurrentPhotoPath == null || mCurrentPhotoPath.length() <= 0) {
                onClickImageLoad();
            } else {
                qDeletePhoto();
            }
        } else if (vid == R.id.iv_menu) {
            startActivity(new Intent(CBMUpdateActivity.this, LogActivity.class));
        } else if (vid == R.id.iv_home) {
            finish();
        }
    }

    private void save() {
        // dMsg.category = edt_category.getText().toString();
        dMsg.category = "";
        dMsg.title = edt_title.getText().toString();
        dMsg.contents = edt_msg.getText().toString();

        /*if (Utils.IsEmpty(dMsg.category)) {
            Toast.makeText(getApplicationContext(), R.string.please_input_category, Toast.LENGTH_LONG).show();
            return;
        }*/

        if (Utils.IsEmpty(dMsg.title)) {
            Toast.makeText(getApplicationContext(), R.string.please_input_title, Toast.LENGTH_LONG).show();
            return;
        }

        if (Utils.IsEmpty(dMsg.contents)) {
            Toast.makeText(getApplicationContext(), R.string.please_input_msg, Toast.LENGTH_LONG).show();
            return;
        }

        dMsg.imgpath = mCurrentPhotoPath;

        updateCallback(dMsg.title , dMsg.contents , dMsg.idx);
        Utils.Log("mCurrentPhotoPath => " + mCurrentPhotoPath);
    }

    private void onClickImageLoad() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        String[] options = new String[2];
        options[0] = getString(R.string.photo_take);
        options[1] = getString(R.string.photo_capture);

        builder.setItems(options, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                if (i == 0) {
                    mPhotoGetMode = REQUEST_IMAGE_ALBUM;
                    getPhoto();
                } else if (i == 1) {
                    mPhotoGetMode = REQUEST_IMAGE_CAPTURE;
                    getPhoto();
                }
            }
        });

        builder.setNegativeButton(getString(R.string.cancel), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {

            }
        });

        AlertDialog alert = builder.create();
        alert.show();
    }

    private void qDeletePhoto() {
        AlertDialog.Builder builder = new AlertDialog.Builder(CBMUpdateActivity.this);
        builder.setCancelable(false);

        builder.setTitle(getString(R.string.img_delete));
        builder.setMessage(getString(R.string.q_img_delete));

        builder.setPositiveButton(getString(R.string.delete), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int arg1) {
                iv_photo.setImageDrawable(null);
                iv_delete.setVisibility(View.GONE);
                fl_photo.setBackgroundResource(R.drawable.box_cancel);
                mCurrentPhotoPath = null;
                dialog.dismiss();
            }
        });

        builder.setNegativeButton(getString(R.string.cancel), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int arg1) {
                dialog.dismiss();
            }
        });

        if (CBMUpdateActivity.this.isFinishing() == false) {
            builder.show();
        }
    }


    private void getPhoto() {
        if (mPhotoGetMode == REQUEST_IMAGE_ALBUM) {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            startActivityForResult(intent, REQUEST_IMAGE_ALBUM);
        } else if (mPhotoGetMode == REQUEST_IMAGE_CAPTURE) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                dispatchTakePictureIntentEx();
            } else {
                dispatchTakePictureIntent();
            }
        }
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException ex) {
                Utils.Log("dispatchTakePictureIntent()" + ex.toString());
            }

            if (photoFile != null) {
                mContentUri = Uri.fromFile(photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, Uri.fromFile(photoFile));
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
            }
        }
    }

    private void dispatchTakePictureIntentEx() {

        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFileEx();
            } catch (IOException e) {
                Utils.Log("dispatchTakePictureIntentEx() " + e.toString());
            }

            if (photoFile != null) {

                mContentUri = FileProvider.getUriForFile(this, getApplicationContext().getPackageName() + ".provider", photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, mContentUri);
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(
                imageFileName,  /* prefix */
                ".jpg",         /* suffix */
                storageDir      /* directory */
        );

        mCurrentPhotoPath = image.getAbsolutePath(); //나중에 Rotate하기 위한 파일 경로.

        return image;
    }

    private File createImageFileEx() throws IOException {

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir;
        if(Build.VERSION.SDK_INT >  Build.VERSION_CODES.Q) {
            storageDir = new File(getFilesDir() , imageFileName);

            mCurrentPhotoPath = storageDir.getAbsolutePath(); //나중에 Rotate하기 위한 파일 경로.
            return storageDir;
        } else {
            storageDir = new File(Environment.getExternalStorageDirectory().getAbsolutePath() + "/onepagebook/");
            if (!storageDir.exists()) {
                storageDir.mkdirs();
            }

            File image = File.createTempFile(
                    imageFileName,  /* prefix */
                    ".jpg",    /* suffix */
                    storageDir      /* directory */
            );

            mCurrentPhotoPath = image.getAbsolutePath(); //나중에 Rotate하기 위한 파일 경로.
            return image;
        }

    }


    private String getPath(Uri uri) {
        String[] projection = {MediaStore.Images.Media.DATA};
        Cursor cursor = managedQuery(uri, projection, null, null, null);
        startManagingCursor(cursor);
        int columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
        cursor.moveToFirst();

        return cursor.getString(columnIndex);
    }

    private boolean rotatePhoto() {
        Utils.Log("rotatePhoto()");
        ExifInterface exif;
        try {
            if (mCurrentPhotoPath == null) {
                if (mContentUri == null) {
                    Utils.Log("rotatePhoto() - 1");
                    return false;
                } else {
                    mCurrentPhotoPath = mContentUri.getPath();
                }
            }
            exif = new ExifInterface(mCurrentPhotoPath);
            int exifOrientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            int exifDegree = exifOrientationToDegrees(exifOrientation);
            if (exifDegree != 0) {
                Bitmap bitmap = getBitmap();
                Bitmap rotatePhoto = rotate(bitmap, exifDegree);
                saveBitmap(rotatePhoto);
            }
        } catch (IOException e) {
            e.printStackTrace();
            Utils.Log("rotatePhoto() - 2");
            return false;
        }

        return true;
    }

    private int exifOrientationToDegrees(int exifOrientation) {
        if (exifOrientation == ExifInterface.ORIENTATION_ROTATE_90) {
            return 90;
        } else if (exifOrientation == ExifInterface.ORIENTATION_ROTATE_180) {
            return 180;
        } else if (exifOrientation == ExifInterface.ORIENTATION_ROTATE_270) {
            return 270;
        }

        return 0;
    }

    private static Bitmap rotate(Bitmap image, int degrees) {
        if (degrees != 0 && image != null) {
            Matrix m = new Matrix();
            m.setRotate(degrees, (float) image.getWidth(), (float) image.getHeight());

            try {
                Bitmap b = Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), m, true);

                if (image != b) {
                    image.recycle();
                    image = b;
                }

                image = b;
            } catch (OutOfMemoryError ex) {
                ex.printStackTrace();
            }
        }

        return image;
    }

    private void saveBitmap(Bitmap bitmap) {
        File file = new File(mCurrentPhotoPath);

        OutputStream out = null;
        try {
            out = new FileOutputStream(file);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
        try {
            out.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private Bitmap getBitmap() {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inInputShareable = true;
        options.inDither = false;
        options.inTempStorage = new byte[32 * 1024];
        options.inPurgeable = true;
        options.inJustDecodeBounds = false;

        File f = new File(mCurrentPhotoPath);

        FileInputStream fs = null;
        try {
            fs = new FileInputStream(f);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        Bitmap bm = null;

        try {
            if (fs != null) bm = BitmapFactory.decodeFileDescriptor(fs.getFD(), null, options);
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (fs != null) {
                try {
                    fs.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        return bm;
    }

    private Handler mHandler = new Handler() {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == REQUEST_IMAGE_CAPTURE) {
                Toast.makeText(getApplicationContext(), R.string.donot_take_photo, Toast.LENGTH_LONG).show();
            }
        }
    };

    private void updateCallback(String title , String content , String idx) {


        MultipartBody.Part body = null;

        RequestBody idRequest = RequestBody.create(MediaType.parse("text/plain"), mPrefManager.getUseId());
        RequestBody titleRequest = RequestBody.create(MediaType.parse("text/plain"), title);
        RequestBody messageRequest = RequestBody.create(MediaType.parse("text/plain"), content);
        RequestBody callBackidx = RequestBody.create(MediaType.parse("text/plain"), idx);
        RequestBody updateMsg = RequestBody.create(MediaType.parse("text/plain"), "Y");
        RequestBody memToken = RequestBody.create(MediaType.parse("text/plain"), mPrefManager.getServerToken());
        RequestBody myNumber = RequestBody.create(MediaType.parse("text/plain"), Utils.getPhoneNumber(getApplicationContext()));

        if(mCurrentPhotoPath != null && mCurrentPhotoPath.length() > 0) {
            File file = new File(mCurrentPhotoPath);
            RequestBody requestFile = RequestBody.create(MediaType.parse("multipart/form-data"), file);
            body = MultipartBody.Part.createFormData("msg_img", file.getName(), requestFile);

            RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                    .setCallEdit(updateMsg ,idRequest,  callBackidx , titleRequest , messageRequest , memToken, myNumber,  body)
                    .enqueue(new ApiCallback<CallResult>() {

                        @Override
                        public void onSuccess(final CallResult response) {
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    saveDefaultMsg();
                                }
                            }).start();
                        }

                        @Override
                        public void onFail(int error, String msg) {
                            return;
                        }

                        @Override
                        public void onTokenError() {
                        }
                    });
        }else {
            RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                    .setCallEditNo(updateMsg ,idRequest,  callBackidx , titleRequest , messageRequest , memToken, myNumber)
                    .enqueue(new ApiCallback<CallResult>() {

                        @Override
                        public void onSuccess(final CallResult response) {
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    saveDefaultMsg();
                                }
                            }).start();
                        }

                        @Override
                        public void onFail(int error, String msg) {
                            return;
                        }

                        @Override
                        public void onTokenError() {
                        }
                    });
        }



    }


    private void saveDefaultMsg() {
        String myPhoneNumber = Utils.getPhoneNumber(this);
        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .getSampleMessage(mPrefManager.getUseId() , mPrefManager.getServerToken() , myPhoneNumber)
                .enqueue(new ApiCallback<SampleMessageResult>() {
                    @Override
                    public void onSuccess(final SampleMessageResult response) {

                        if(response.token_res.equals("0")) {
                            android.app.AlertDialog.Builder ab = new android.app.AlertDialog.Builder(CBMUpdateActivity.this);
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
                                    RetrofitManager.retrofitCall(CBMUpdateActivity.this);
                                    Utils.PutSharedPreference(mContext, PREF_CB_MSG_CREATE_DATE, "");
                                    Utils.PutSharedPreference(CBMUpdateActivity.this, "MEM_CODE", "");

                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG2, Long.valueOf(0));
                                    Utils.PutSharedPreference(mContext, PREF_CB_AUTO_MSG3, false);

                                    Utils.PutSharedPreference(mContext, PREF_CHECK1, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK2, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK3, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK4, false);
                                    Utils.PutSharedPreference(mContext, PREF_CHECK5, false);

                                    Intent intent = new Intent(CBMUpdateActivity.this, LogInActivity.class);
                                    startActivity(intent);

                                    OnlyOneApplication.FinishAct();
                                }
                            });

                            android.app.AlertDialog alert = ab.create();

                            if (!alert.isShowing()) {
                                alert.show();
                            }
                        }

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


        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                updateDialog();
            }
        });
    }

    private void updateDialog() {

        try {
            if(alertDialog == null) {
                AlertDialog.Builder builder = new AlertDialog.Builder(CBMUpdateActivity.this);
                builder.setCancelable(false);

                builder.setTitle("알림");
                builder.setMessage("수정이 완료되었습니다.");
                builder.setCancelable(false);

                builder.setPositiveButton(getString(R.string.ok), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int arg1) {
                        dialog.dismiss();
                        finish();

                    }
                });

                alertDialog = builder.create();
            }


            if(alertDialog != null && !alertDialog.isShowing())
                alertDialog.show();

        }catch (Exception e) {

        }
    }

}
