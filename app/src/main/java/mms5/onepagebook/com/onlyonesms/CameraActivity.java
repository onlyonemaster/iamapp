package mms5.onepagebook.com.onlyonesms;

import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_SHORT_CARD_URL;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentProviderOperation;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.hardware.Camera;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.ContactsContract;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.core.text.HtmlCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.window.layout.DisplayFeature;
import androidx.window.layout.FoldingFeature;
import androidx.window.layout.WindowInfoTracker;
import androidx.window.layout.WindowLayoutInfo;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import kotlinx.coroutines.CoroutineScope;
import kotlinx.coroutines.flow.Flow;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.response.CardResult;
import mms5.onepagebook.com.onlyonesms.camera.CameraPreview;
import mms5.onepagebook.com.onlyonesms.camera.CameraUtils;
import mms5.onepagebook.com.onlyonesms.camera.CommonUtils;
import mms5.onepagebook.com.onlyonesms.camera.CoroutineHelper;
import mms5.onepagebook.com.onlyonesms.camera.CropImageView;
import mms5.onepagebook.com.onlyonesms.camera.CropListener;
import mms5.onepagebook.com.onlyonesms.camera.FileUtils;
import mms5.onepagebook.com.onlyonesms.camera.FoldStatus;
import mms5.onepagebook.com.onlyonesms.camera.ImageUtils;
import mms5.onepagebook.com.onlyonesms.camera.ScreenUtils;
import mms5.onepagebook.com.onlyonesms.dialog.CardDialog;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.util.Utils;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;


public class CameraActivity extends AppCompatActivity implements View.OnClickListener {


    private PreferenceManager mPrefManager;
    private CropImageView mCropImageView;
    private CameraPreview mCameraPreview;
    private Bitmap mCropBitmap;
    private View mLlCameraCropContainer;
    private ImageView mIvCameraCrop;
    private ImageView mIvCameraFlash;
    private View mLlCameraOption;
    private View mLlCameraResult;
    private TextView mViewCameraCropBottom;
    private FrameLayout mFlCameraOption;
    private View mViewCameraCropLeft;
    private boolean isToast = true;
    private Bitmap bm;
    private RelativeLayout progress_relative;
    private AppCompatImageView mIClose;

    private LinearLayoutCompat lv_success;

    private LinearLayoutCompat lv_share;

    private LinearLayoutCompat lv_success_1;

    private LinearLayout cl_add;


    TextRecognizer recognizer;
    InputImage image;

    private String comment = "";

    private FaceDetector faceDetector;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        FaceDetectorOptions options =
                new FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)  // 정확도 우선
                        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)  // 랜드마크 감지 안 함
                        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)  // 감정 분석 안 함
                        .build();

        faceDetector = FaceDetection.getClient(options);
        mPrefManager = PreferenceManager.getInstance(getApplicationContext());
        setContentView(R.layout.activity_camera);
        recognizer = TextRecognition.getClient(new KoreanTextRecognizerOptions.Builder().build());
        init();
        checkFoldState();
    }

    private void init() {
        initView();
        initListener();
//        noticeDialog();
    }

    private void initView() {
        mCameraPreview = findViewById(R.id.camera_preview);
        mLlCameraCropContainer = findViewById(R.id.ll_camera_crop_container);
        mIvCameraCrop = findViewById(R.id.iv_camera_crop);
        mIvCameraFlash = findViewById(R.id.iv_camera_flash);
        mLlCameraOption = findViewById(R.id.ll_camera_option);
        mLlCameraResult = findViewById(R.id.ll_camera_result);
        mCropImageView = findViewById(R.id.crop_image_view);
        mViewCameraCropBottom = findViewById(R.id.view_camera_crop_bottom);
        mFlCameraOption = findViewById(R.id.fl_camera_option);
        mViewCameraCropLeft = findViewById(R.id.view_camera_crop_left);
        progress_relative = findViewById(R.id.progress_relative);
        mIClose = findViewById(R.id.ic_close);
        lv_success = findViewById(R.id.lv_success);
        lv_share = findViewById(R.id.lv_share);
        lv_success_1 = findViewById(R.id.lv_success_1);
        cl_add = findViewById(R.id.cl_add);

        float screenMinSize = Math.min(ScreenUtils.getScreenWidth(this), ScreenUtils.getScreenHeight(this));
        float width = screenMinSize - ConvertDPtoPX(this, 60);
        float height = (float) (width * 1.8);

        LinearLayout.LayoutParams containerParams = new LinearLayout.LayoutParams((int) width, ViewGroup.LayoutParams.MATCH_PARENT);
        LinearLayout.LayoutParams cropParams = new LinearLayout.LayoutParams((int) width, (int) height);
        mLlCameraCropContainer.setLayoutParams(containerParams);
        mIvCameraCrop.setLayoutParams(cropParams);

//        mFlCameraOption.setLayoutParams(cameraOptionParams);

        new Handler().postDelayed(() -> runOnUiThread(() -> mCameraPreview.setVisibility(View.VISIBLE)), 500);

        mIClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        lv_success.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                OnlyOneApplication.mainCardInfo = true;
                finish();
            }
        });
        lv_share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                OnlyOneApplication.mainCardShare = true;
                finish();
            }
        });
        cl_add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                cl_add.setVisibility(View.GONE);
                findViewById(R.id.iv_camera_take).setVisibility(View.VISIBLE);
                mViewCameraCropBottom.setVisibility(View.VISIBLE);
                lv_success_1.setVisibility(View.GONE);
                mCameraPreview.setEnabled(true);
                mCameraPreview.addCallback();
                mCameraPreview.startPreview();
                mIvCameraFlash.setImageResource(R.drawable.camera_flash_off);
                setTakePhotoLayout();

                mIvCameraCrop.setVisibility(View.VISIBLE);
                mCameraPreview.setVisibility(View.VISIBLE);
                mCropImageView.setVisibility(View.GONE);
                mViewCameraCropBottom.setText(R.string.camera_test2);
            }
        });
    }


    private void initListener() {
        mCameraPreview.setOnClickListener(this);
        mIvCameraFlash.setOnClickListener(this);
        findViewById(R.id.iv_camera_close).setOnClickListener(this);
        findViewById(R.id.iv_camera_take).setOnClickListener(this);
        findViewById(R.id.iv_camera_result_ok).setOnClickListener(this);
        findViewById(R.id.iv_camera_result_cancel).setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.camera_preview) {
            mCameraPreview.focus();
        } else if (id == R.id.iv_camera_close) {
            OnlyOneApplication.mainCardInfo = true;
            finish();
        } else if (id == R.id.iv_camera_take) {
            if (!CommonUtils.isFastClick()) {
                takePhoto();
            }
        } else if (id == R.id.iv_camera_flash) {
            if (CameraUtils.hasFlash(this)) {
                boolean isFlashOn = mCameraPreview.switchFlashLight();
                mIvCameraFlash.setImageResource(isFlashOn ? R.drawable.camera_flash_on : R.drawable.camera_flash_off);
            } else {
                Toast.makeText(this, getString(R.string.camera_test9), Toast.LENGTH_SHORT).show();
            }
        } else if (id == R.id.iv_camera_result_ok) {
            confirm();
        } else if (id == R.id.iv_camera_result_cancel) {
            mCameraPreview.setEnabled(true);
            mCameraPreview.addCallback();
            mCameraPreview.startPreview();
            mIvCameraFlash.setImageResource(R.drawable.camera_flash_off);
            setTakePhotoLayout();
        }
    }

    private void setTakePhotoLayout() {
        mIvCameraCrop.setVisibility(View.VISIBLE);
        mCameraPreview.setVisibility(View.VISIBLE);
        mLlCameraOption.setVisibility(View.VISIBLE);
        mCropImageView.setVisibility(View.GONE);
        mLlCameraResult.setVisibility(View.GONE);
        mViewCameraCropBottom.setText(getString(R.string.camera_test2));

        mCameraPreview.focus();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        checkFoldState();

    }


    private void checkFoldState() {
        if (!isDeviceFolded(this)) {
            handleCoverDisplay();
        } else {
            handleMainDisplay();
        }
    }

    private void handleCoverDisplay() {


        int margin = ScreenUtils.getScreenWidth(this) - ScreenUtils.getScreenHeight(this) + ConvertDPtoPX(this, 260);

        float width = ScreenUtils.getScreenWidth(this) - margin;
        float height = ScreenUtils.getScreenHeight(this) - ConvertDPtoPX(this, 260);

        float finalWidth = ScreenUtils.getScreenWidth(this) - width;
        ViewGroup.MarginLayoutParams layoutParams = (ViewGroup.MarginLayoutParams) mCameraPreview.getLayoutParams();
        layoutParams.setMargins((int) (finalWidth/2),  ConvertDPtoPX(this, 60), (int) (finalWidth/2), ConvertDPtoPX(this, 200)); // 원하는 마진 값으로 설정
        mCameraPreview.seWidth((int) width);
        mCameraPreview.seHeight((int) height);

        LinearLayout.LayoutParams containerParams = new LinearLayout.LayoutParams((int) width,ViewGroup.LayoutParams.MATCH_PARENT);
        LinearLayout.LayoutParams cropParams = new LinearLayout.LayoutParams((int) width, (int) height);


        mLlCameraCropContainer.setLayoutParams(containerParams);
        mIvCameraCrop.setLayoutParams(cropParams);
        mCameraPreview.setLayoutParams(layoutParams);
        mCameraPreview.requestLayout();
        mCameraPreview.startPreview();
    }

    private void handleMainDisplay() {

        float screenMinSize = Math.min(ScreenUtils.getScreenWidth(this), ScreenUtils.getScreenHeight(this));
        float width = screenMinSize - ConvertDPtoPX(this, 60);
        float height = ScreenUtils.getScreenHeight(this) - ConvertDPtoPX(this, 360);

        mCameraPreview.seHeight((int) (ScreenUtils.getScreenWidth(this) / 1.9));
        mCameraPreview.seWidth((int) width);

        LinearLayout.LayoutParams containerParams = new LinearLayout.LayoutParams((int) width, ViewGroup.LayoutParams.MATCH_PARENT);
        LinearLayout.LayoutParams cropParams = new LinearLayout.LayoutParams((int) width, (int) height);
        mLlCameraCropContainer.setLayoutParams(containerParams);
        mIvCameraCrop.setLayoutParams(cropParams);
        mCameraPreview.requestLayout();
        mCameraPreview.startPreview();

    }

    private void takePhoto() {
        mCameraPreview.setEnabled(false);

//        CameraUtils.getCamera().setOneShotPreviewCallback((bytes, camera) -> {
//            final Camera.Size size = camera.getParameters().getPreviewSize(); // Get preview size
//            camera.stopPreview();
//
//            new Thread(new Runnable() {
//                @Override
//                public void run() {
//                    final int w = size.width;
//                    final int h = size.height;
//                    Bitmap bitmap = ImageUtils.getBitmapFromByte(bytes, w, h);
//
//                    final int viewWidth = mIvCameraCrop.getWidth();
//                    final int viewHeight = mIvCameraCrop.getHeight();
//
//                    // 중앙 자르기
//                    Bitmap croppedBitmap = cropToCenter(bitmap, viewWidth, viewHeight);
//                    cropImage(croppedBitmap);
//                }
//            }).start();
//        });


        CameraUtils.getCamera().setOneShotPreviewCallback((bytes, camera) -> {
            final Camera.Size size = camera.getParameters().getPreviewSize(); //Get preview size
            camera.stopPreview();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final int w = size.width;
                    final int h = size.height;
                    Bitmap bitmap = ImageUtils.getBitmapFromByte(bytes, w, h);
                    cropImage(bitmap);
                }
            }).start();
        });
    }

    // 중앙 부분을 자르는 메서드
    private Bitmap cropToCenter(Bitmap originalBitmap, int targetWidth, int targetHeight) {
        int centerX = (originalBitmap.getWidth() - targetWidth) / 2;
        int centerY = (originalBitmap.getHeight() - targetHeight) / 2;

        // 원본 비트맵에서 중앙 부분 자르기
        return Bitmap.createBitmap(originalBitmap, centerX, centerY, targetWidth, targetHeight);
    }

    private void noticeDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(CameraActivity.this);
        builder.setCancelable(false);

        builder.setTitle(getString(R.string.camera_test10));
        builder.setMessage(getString(R.string.camera_test11));

        builder.setPositiveButton(getString(R.string.ok), (dialog, arg1) -> {
            dialog.dismiss();
        });
        builder.show();
    }

    private void cropImage(Bitmap bitmap) {
        /*Calculate the coordinate points of the scan frame*/
        float left = mViewCameraCropLeft.getWidth();
        float top = mIvCameraCrop.getTop();
        float right = mIvCameraCrop.getRight() + left;
        float bottom = mIvCameraCrop.getBottom();

        /*Calculate the ratio of the coordinate points of the scan frame to the coordinate points of the original image*/
        float leftProportion = left / mCameraPreview.getWidth();
        float topProportion = top / mCameraPreview.getHeight();
        float rightProportion = right / mCameraPreview.getWidth();
        float bottomProportion = bottom / mCameraPreview.getBottom();


        Matrix matrix = new Matrix();
        matrix.postRotate(90);


        if (!isDeviceFolded(this)) {
            mCropBitmap = Bitmap.createBitmap(bitmap,
                    0,
                    0,
                    bitmap.getWidth(),
                    bitmap.getHeight(), matrix, true);
        }else {

            Bitmap test = Bitmap.createBitmap(bitmap,
                    0,
                    0,
                    bitmap.getWidth(),
                    bitmap.getHeight(), matrix, true);

            mCropBitmap = Bitmap.createBitmap(test,
                    (int) (leftProportion * (float) test.getWidth()),
                    (int) (topProportion * (float) test.getHeight()),
                    (int) ((rightProportion - leftProportion) * (float) test.getWidth()),
                    (int) ((bottomProportion - topProportion) * (float) test.getHeight()));

        }



        runOnUiThread(() -> {

//            mCropImageView.setLayoutParams(new LinearLayout.LayoutParams(mIvCameraCrop.getWidth(), mIvCameraCrop.getHeight()));
            setCropLayout();
//            mCropImageView.setImageBitmap(mCropBitmap);
            Handler handler = new Handler();
            handler.postDelayed(() -> {
                progress_relative.setVisibility(View.VISIBLE);
                setCropFile(mCropBitmap);
            }, 100);

        });

    }


    private void setCropLayout() {
//        mIvCameraCrop.setVisibility(View.GONE);
//        mCameraPreview.setVisibility(View.GONE);
//        mCropImageView.setVisibility(View.VISIBLE);
//        mLlCameraOption.setVisibility(View.GONE);
//        mLlCameraResult.setVisibility(View.VISIBLE);
        mViewCameraCropBottom.setText(R.string.camera_test23);
    }

    private void setCropFile(Bitmap bitmap) {
        String imagePath = new StringBuffer().append(FileUtils.getImageCacheDir(CameraActivity.this)).append(File.separator)
                .append(System.currentTimeMillis()).append(".jpg").toString();
        if (ImageUtils.save(bitmap, imagePath, Bitmap.CompressFormat.JPEG)) {

            try {
                File tempFile = new File(imagePath);


                Uri localUri = Uri.fromFile(tempFile);
                Intent localIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, localUri);
                sendBroadcast(localIntent);

                FileOutputStream fos2 = new FileOutputStream(tempFile.getAbsolutePath());
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight());
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos2);
                fos2.flush();
                fos2.close();
                setImage(imagePath);
            } catch (Exception e) {
                progress_relative.setVisibility(View.GONE);
                Toast.makeText(CameraActivity.this, getString(R.string.camera_test18), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void confirm() {

        mCropImageView.crop(new CropListener() {
            @Override
            public void onFinish(Bitmap bitmap) {
                if (bitmap == null) {
                    Toast.makeText(getApplicationContext(), getString(R.string.camera_test12), Toast.LENGTH_SHORT).show();
                    finish();
                }

                String imagePath = new StringBuffer().append(FileUtils.getImageCacheDir(CameraActivity.this)).append(File.separator)
                        .append(System.currentTimeMillis()).append(".jpg").toString();
                if (ImageUtils.save(bitmap, imagePath, Bitmap.CompressFormat.JPEG)) {

                    try {
                        File tempFile = new File(imagePath);


                        Uri localUri = Uri.fromFile(tempFile);
                        Intent localIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, localUri);
                        sendBroadcast(localIntent);

                        FileOutputStream fos2 = new FileOutputStream(tempFile.getAbsolutePath());
                        bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight());
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos2);
                        fos2.flush();
                        fos2.close();
                        setImage(imagePath);
                        progress_relative.setVisibility(View.VISIBLE);
                    } catch (Exception e) {
                        progress_relative.setVisibility(View.GONE);
                        Toast.makeText(CameraActivity.this, getString(R.string.camera_test18), Toast.LENGTH_SHORT).show();
                    }
                }
            }
        }, true);
    }


    @Override
    protected void onStart() {
        super.onStart();
        if (mCameraPreview != null) {
            mCameraPreview.onStart();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mCameraPreview != null) {
            mCameraPreview.onStop();
        }
    }

    public static int ConvertDPtoPX(Context context, int dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round((float) dp * density);
    }

    private void uploadImage(String uesrid, String userType, String filePath, String comment) {

        File file = new File(filePath);
        RequestBody requestFile = RequestBody.create(MediaType.parse("multipart/form-data"), file);
        MultipartBody.Part body = MultipartBody.Part.createFormData("photo", file.getName(), requestFile);

        RequestBody idRequest = RequestBody.create(MediaType.parse("text/plain"), uesrid);
        RequestBody typeRequest = RequestBody.create(MediaType.parse("text/plain"), userType);
        RequestBody idxRequest = RequestBody.create(MediaType.parse("text/plain"), "1");
        RequestBody textComment = RequestBody.create(MediaType.parse("text/plain"), comment);

        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .getCardInsert(idRequest, typeRequest, idxRequest, textComment, body)
                .enqueue(new ApiCallback<CardResult>() {

                    @Override
                    public void onSuccess(CardResult response) {
                        progress_relative.setVisibility(View.GONE);
                        editCardDialog(response);
                    }

                    @Override
                    public void onFail(int error, String msg) {
                    }

                    @Override
                    public void onTokenError() {

                    }
                });
    }

    private void editCardDialog(CardResult cardResult) {
        CardDialog cardDialog = new CardDialog(CameraActivity.this, cardResult, true, cardResult.comment);
        cardDialog.setCanceledOnTouchOutside(false);
        cardDialog.setCancelable(false);
        cardDialog.setDialogListener(item -> {

            RequestBody idRequest = RequestBody.create(MediaType.parse("text/plain"), mPrefManager.getUseId());
            RequestBody typeRequest = RequestBody.create(MediaType.parse("text/plain"), "4");
            RequestBody name = RequestBody.create(MediaType.parse("text/plain"), item.name);
            RequestBody job = RequestBody.create(MediaType.parse("text/plain"), item.job);
            RequestBody seq = RequestBody.create(MediaType.parse("text/plain"), cardResult.seq);
            RequestBody orgName = RequestBody.create(MediaType.parse("text/plain"), item.org_name);
            RequestBody address = RequestBody.create(MediaType.parse("text/plain"), item.address);
            RequestBody phone1 = RequestBody.create(MediaType.parse("text/plain"), item.phone1);
            RequestBody phone2 = RequestBody.create(MediaType.parse("text/plain"), item.phone2);
            RequestBody mobile = RequestBody.create(MediaType.parse("text/plain"), item.mobile);
            RequestBody fax = RequestBody.create(MediaType.parse("text/plain"), item.fax);
            RequestBody email1 = RequestBody.create(MediaType.parse("text/plain"), item.email1);
            RequestBody email2 = RequestBody.create(MediaType.parse("text/plain"), item.email2);
            RequestBody memo = RequestBody.create(MediaType.parse("text/plain"), item.memo);

            RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                    .setEditCard(idRequest, typeRequest, name, seq, job, orgName, address, phone1, phone2, mobile, fax, email1, email2, memo)
                    .enqueue(new ApiCallback<CardResult>() {

                        @Override
                        public void onSuccess(CardResult response) {

                            cl_add.setVisibility(View.VISIBLE);
                            findViewById(R.id.iv_camera_take).setVisibility(View.GONE);

                            mCameraPreview.setVisibility(View.GONE);
                            mIvCameraCrop.setVisibility(View.GONE);
                            lv_success_1.setVisibility(View.VISIBLE);
                            AppCompatTextView message = findViewById(R.id.tv_message);
                            mViewCameraCropBottom.setVisibility(View.GONE);
                            message.setText(HtmlCompat.fromHtml(getString(R.string.camera_test24), HtmlCompat.FROM_HTML_MODE_LEGACY));


//                            Intent intent = new Intent(CameraActivity.this, CardInfoActivity.class);
//                            intent.putExtra("data", response);
//                            intent.putExtra("URL", response.img_url);
//                            intent.putExtra("OPEN", true);
//                            intent.putExtra("CARD_SWQ", response.seq);
//                            intent.putExtra("data", response);
//
//                            intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
//                            startActivity(intent);
                            saveCard(response);

//                            finish();

                        }

                        @Override
                        public void onFail(int error, String msg) {
                            Log.d("CHECK", "Fail" + msg);
                        }

                        @Override
                        public void onTokenError() {
                            Log.d("CHECK", "토큰에러");
                        }
                    });

            cardDialog.setPositiveButton((dialogInterface, i) -> RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                    .deleteCard(idRequest, seq)
                    .enqueue(new ApiCallback<CardResult>() {

                        @Override
                        public void onSuccess(CardResult response) {
                            Toast.makeText(CameraActivity.this, getString(R.string.camera_test14), Toast.LENGTH_SHORT).show();

                            lv_success_1.setVisibility(View.GONE);
                            mCameraPreview.setEnabled(true);
                            mCameraPreview.addCallback();
                            mCameraPreview.startPreview();
                            mIvCameraFlash.setImageResource(R.drawable.camera_flash_off);
                            setTakePhotoLayout();

                            mIvCameraCrop.setVisibility(View.VISIBLE);
                            mCameraPreview.setVisibility(View.VISIBLE);
                            mCropImageView.setVisibility(View.GONE);
                            mViewCameraCropBottom.setText(R.string.camera_test2);


                        }

                        @Override
                        public void onFail(int error, String msg) {
                            Log.d("CHECK", "Fail" + msg);
                        }

                        @Override
                        public void onTokenError() {

                        }
                    }));
            cardDialog.dismiss();
        });
        cardDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialogInterface) {

                mCameraPreview.setEnabled(true);
                mCameraPreview.addCallback();
                mCameraPreview.startPreview();
                mIvCameraFlash.setImageResource(R.drawable.camera_flash_off);
                setTakePhotoLayout();

                mIvCameraCrop.setVisibility(View.VISIBLE);
                lv_success_1.setVisibility(View.GONE);
                mCameraPreview.setVisibility(View.VISIBLE);
                mCropImageView.setVisibility(View.GONE);
                mViewCameraCropBottom.setText(R.string.camera_test2);
            }
        });
        cardDialog.show();
    }

    private void setImage(String imageUrl) {
        try {
            FileInputStream fis = new FileInputStream(imageUrl);
            bm = BitmapFactory.decodeStream(fis);
        } catch (Exception e) {
            progress_relative.setVisibility(View.GONE);
            Toast.makeText(CameraActivity.this, getString(R.string.camera_test18), Toast.LENGTH_SHORT).show();
        }


        image = InputImage.fromBitmap(bm, 0);

        Task<Text> ocrTask = recognizer.process(image);
        Task<List<Face>> faceTask = faceDetector.process(image);

        Tasks.whenAllComplete(ocrTask, faceTask).addOnSuccessListener(tasks -> {
            Text visionText = ocrTask.getResult();
            List<Face> faces = faceTask.getResult();

            // 최적 크롭 영역 계산 (OCR + 얼굴 고려)
            Rect cropRect = getOptimalCropRect(bm.getWidth(), bm.getHeight(), visionText, faces);

            // 크롭 수행
            Bitmap croppedBitmap = Bitmap.createBitmap(bm,
                    cropRect.left, cropRect.top,
                    cropRect.width(), cropRect.height());

            // 자동 회전 적용
            Bitmap rotatedBitmap = rotateBitmapIfNeeded(croppedBitmap, visionText);

            // 결과 저장 및 업로드
            boolean saved = saveBitmapToFile(rotatedBitmap, imageUrl);
            if (saved) {
                comment = visionText.getText();
                uploadImage(mPrefManager.getUseId(), "1", imageUrl, comment);
            }

        }).addOnFailureListener(e -> {
            progress_relative.setVisibility(View.GONE);
            uploadImage(mPrefManager.getUseId(), "1", imageUrl, "");
        });

//        recognizer.process(image)
//                .addOnSuccessListener(visionText -> {
//                    Rect cropRect = getOptimalCropRectWithFace(bm.getWidth(), bm.getHeight(), visionText);
//
//                    // 크롭 수행
//                    Bitmap croppedBitmap = Bitmap.createBitmap(bm,
//                            cropRect.left, cropRect.top,
//                            cropRect.width(), cropRect.height());
//
//                    // 자동 회전 적용
//                    Bitmap rotatedBitmap = rotateBitmapIfNeeded(croppedBitmap, visionText);
//
//                    // 결과 저장 및 업로드
//                    boolean saved = saveBitmapToFile(rotatedBitmap, imageUrl);
//
//                    if (saved) {
//                        comment = visionText.getText();
//                        uploadImage(mPrefManager.getUseId(), "1", imageUrl, comment);
//                    }
//
//                })
//                .addOnFailureListener(
//                        e -> {
//                            progress_relative.setVisibility(View.GONE);
//                            uploadImage(mPrefManager.getUseId(), "1", imageUrl, "");
//                        });
    }


    //    private void setImageTwo(String imageUrl) {
//        try {
//            FileInputStream fis = new FileInputStream(imageUrl);
//            bm = BitmapFactory.decodeStream(fis);
//        } catch (Exception e) {
//            progress_relative.setVisibility(View.GONE);
//            Toast.makeText(CameraActivity.this, getString(R.string.camera_test18), Toast.LENGTH_SHORT).show();
//        }
//
//        image = InputImage.fromBitmap(bm, 0);
//
//        // OCR 작업
//        Task<Text> ocrTask = recognizer.process(image);
//
//        // 얼굴 인식 작업
//        Task<List<Face>> faceTask = faceDetector.process(image);
//
//        // 객체 인식 (이미지 라벨링) 작업 - 옵션 추가
//        ImageLabeler labeler = ImageLabeling.getClient(new ImageLabelerOptions.Builder().build());
//        Task<List<ImageLabel>> labelTask = labeler.process(image);
//
//        Tasks.whenAllComplete(ocrTask, faceTask, labelTask).addOnSuccessListener(tasks -> {
//            Text visionText = ocrTask.getResult();
//            List<Face> faces = faceTask.getResult();
//            List<ImageLabel> labels = labelTask.getResult();
//
//            // OCR과 객체 인식 라벨 출력
//            for (ImageLabel label : labels) {
//                String labelText = label.getText();
//                float confidence = label.getConfidence();
//                Log.d("ImageLabel", "Label: " + labelText + ", Confidence: " + confidence);
//            }
//
//            // 최적 크롭 영역 계산 (OCR + 얼굴 인식 + 객체 라벨 고려)
//            Rect cropRect = getOptimalCropRect(bm.getWidth(), bm.getHeight(), visionText, faces); // faces로 변경
//
//            // 크롭 수행
//            Bitmap croppedBitmap = Bitmap.createBitmap(bm,
//                    cropRect.left, cropRect.top,
//                    cropRect.width(), cropRect.height());
//
//            // 자동 회전 적용
//            Bitmap rotatedBitmap = rotateBitmapIfNeeded(croppedBitmap, visionText);
//
//            // 결과 저장 및 업로드
//            boolean saved = saveBitmapToFile(rotatedBitmap, imageUrl);
//            if (saved) {
//                comment = visionText.getText();
//                uploadImage(mPrefManager.getUseId(), "1", imageUrl, comment);
//            }
//
//        }).addOnFailureListener(e -> {
//            progress_relative.setVisibility(View.GONE);
//            uploadImage(mPrefManager.getUseId(), "1", imageUrl, "");
//        });
//    }
    private Rect getOptimalCropRect(int imgWidth, int imgHeight, Text visionText, List<Face> faces) {
        int minX = imgWidth, minY = imgHeight;
        int maxX = 0, maxY = 0;

        // OCR 영역 분석
        for (Text.TextBlock block : visionText.getTextBlocks()) {
            Rect boundingBox = block.getBoundingBox();
            if (boundingBox != null) {
                minX = Math.min(minX, boundingBox.left);
                minY = Math.min(minY, boundingBox.top);
                maxX = Math.max(maxX, boundingBox.right);
                maxY = Math.max(maxY, boundingBox.bottom);
            }
        }

        // 얼굴 영역 고려 (추가됨)
        for (Face face : faces) {
            Rect faceBox = face.getBoundingBox();
            minX = Math.min(minX, faceBox.left);
            minY = Math.min(minY, faceBox.top);
            maxX = Math.max(maxX, faceBox.right);
            maxY = Math.max(maxY, faceBox.bottom);
        }

        // 패딩 추가 (명함 경계 포함)
        int padding = dpToPx(5);
        minX = Math.max(minX - padding, 0);
        minY = Math.max(minY - padding, 0);
        maxX = Math.min(maxX + padding, imgWidth);
        maxY = Math.min(maxY + padding, imgHeight);

        return new Rect(minX, minY, maxX, maxY);
    }


    private int detectRotationAngle(Text visionText) {
        for (Text.TextBlock block : visionText.getTextBlocks()) {
            Rect rect = block.getBoundingBox();
            if (rect != null) {
                if (rect.width() < rect.height()) {
                    return 270;  // 세로 방향
                } else if (rect.width() > rect.height()) {
                    return 0;   // 가로 방향
                }
            }
        }
        return 0;  // 기본값 (회전 없음)
    }

    private Bitmap rotateBitmapIfNeeded(Bitmap source, Text visionText) {
        int rotationDegree = detectRotationAngle(visionText);

        if (rotationDegree == 90 || rotationDegree == 270) {
            Matrix matrix = new Matrix();
            matrix.postRotate(rotationDegree);
            return Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
        }

        return source;
    }


    private void saveCard(CardResult cardResult) {

        String DisplayName = cardResult.name;
        String MobileNumber = cardResult.mobile;
        String HomeNumber = cardResult.phone1;
        String WorkNumber = cardResult.phone2;
        String address = cardResult.address;
        String memo = cardResult.memo;
        String emailID = cardResult.email1;
        String emailID1 = cardResult.email2;
        String company = cardResult.org_name;
        String jobTitle = cardResult.job;
        String fax = cardResult.fax;

        ArrayList<ContentProviderOperation> ops = new ArrayList<>();

        ops.add(ContentProviderOperation.newInsert(
                        ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build());

        //------------------------------------------------------ Names
        if (DisplayName != null && !DisplayName.isEmpty()) {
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
        if (MobileNumber != null && !MobileNumber.isEmpty()) {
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
        if (HomeNumber != null && !HomeNumber.isEmpty()) {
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
        if (WorkNumber != null && !WorkNumber.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, WorkNumber)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                            ContactsContract.CommonDataKinds.Phone.TYPE_WORK)
                    .build());
        }

        //------------------------------------------------------ address
        if (address != null && !address.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredPostal.DATA, address).build());
        }

        //------------------------------------------------------ memo
        if (memo != null && !memo.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Note.NOTE, memo)
                    .build());
        }

        //------------------------------------------------------ Email
        if (emailID != null && !emailID.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Email.DATA, emailID)
                    .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
                    .build());
        }

        if (emailID1 != null && !emailID1.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 1)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Email.DATA, emailID1)
                    .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
                    .build());
        }

        if (fax != null && !fax.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 1)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, fax)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                            ContactsContract.CommonDataKinds.Phone.TYPE_FAX_WORK)
                    .build());
        }

        //------------------------------------------------------ Organization
        if (company != null && jobTitle != null && !company.equals("") && !jobTitle.equals("")) {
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
            Log.d("CHECK", "Fail" + e.getMessage());
        }
    }

    private static boolean saveBitmapToFile(Bitmap bitmap, String filePath) {
        try {
            File file = new File(filePath);
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.flush();
            fos.close();
            return true;
        } catch (Exception e) {
            Log.e("SaveImage", "Error saving image", e);
            return false;
        }
    }

    private static int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, Resources.getSystem().getDisplayMetrics());
    }


    public static boolean isDeviceFolded(Activity activity) {
        DisplayMetrics metrics = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getRealMetrics(metrics);

        int widthPx = metrics.widthPixels;
        int heightPx = metrics.heightPixels;

        Log.d("CHECK", "디스플레이 가로: " + widthPx);
        Log.d("CHECK", "디스플레이 세로: " + heightPx);

        if(widthPx > 1500) {
            return false;
        }else {
            return widthPx < heightPx;
        }

    }
}
