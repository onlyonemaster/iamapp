package mms5.onepagebook.com.onlyonesms;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.hardware.Camera;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;

import static mms5.onepagebook.com.onlyonesms.common.Constants.DOWNLOAD_DIR;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class CardUploadActivity extends AppCompatActivity implements SurfaceHolder.Callback {

    private PreferenceManager mPrefManager;
    public static boolean isOpend = false;

    private SurfaceView mSurfaceView;
    private SurfaceHolder mSurfaceHolder;

    private Camera mCamera;
    private Camera.PictureCallback mPictureCallback = new Camera.PictureCallback() {

        @Override
        public void onPictureTaken(byte[] data, Camera camera) {

            try {
                String filename = System.currentTimeMillis() + ".jpg";

                File tempFile;
                if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tempFile =  new File(getFilesDir(), filename);
                } else {
                    tempFile =  new File(Environment.getExternalStorageDirectory().toString() + File.separator + DOWNLOAD_DIR, filename);
                }

                FileOutputStream fos = new FileOutputStream(tempFile);
                fos.write(data);

                fos.flush();
                fos.close();

                Uri localUri = Uri.fromFile(tempFile);
                Intent localIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE,localUri);
                sendBroadcast(localIntent);


                FileInputStream fis=new FileInputStream(tempFile.getAbsolutePath());
                Bitmap bitmap= BitmapFactory.decodeStream(fis);
                ExifInterface exif = new ExifInterface(tempFile.getAbsolutePath());
                int ori = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_UNDEFINED);
                int digree=0;
                switch (ori) {
                    case ExifInterface.ORIENTATION_ROTATE_180:
                        digree = 180;
                        break;
                    case ExifInterface.ORIENTATION_ROTATE_270:
                        digree = 270;
                        break;
                    default:
                        digree = 90;
                        break;
                }


                Matrix matrix=new Matrix();
                matrix.setRotate(digree);

                FileOutputStream fos2 = new FileOutputStream(tempFile.getAbsolutePath());
                bitmap= Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),matrix,true);
                bitmap.compress(Bitmap.CompressFormat.JPEG , 90 , fos2);
                fos2.flush();
                fos2.close();

                Intent intent = new Intent(CardUploadActivity.this, CardInfoActivity.class);
                intent.putExtra("URL",tempFile.getAbsolutePath());
                intent.putExtra("OPEN" , false);
                intent.addFlags (Intent.FLAG_ACTIVITY_NO_ANIMATION);
                startActivity(intent);
                finish();
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mPrefManager = PreferenceManager.getInstance(getApplicationContext());
        setContentView(R.layout.activity_democamera);

        File directory = new File(Environment.getExternalStorageDirectory() , DOWNLOAD_DIR);
        try {
            if (!directory.exists()) {
                directory.mkdirs();
            }

        }catch (Exception e) {
        }

        mSurfaceView = (SurfaceView) findViewById(R.id.camera_surfaceview);
        mSurfaceView.setFocusable(true);
        mSurfaceHolder = mSurfaceView.getHolder();
        mSurfaceHolder.setType(SurfaceHolder.SURFACE_TYPE_PUSH_BUFFERS);
        mSurfaceHolder.setKeepScreenOn(true);
        mSurfaceHolder.setFixedSize(mSurfaceView.getWidth(), mSurfaceView.getHeight());
        mSurfaceHolder.addCallback(this);

    }

    @Override
    protected void onStart() {
        super.onStart();
        isOpend = true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        isOpend = false;
    }




    public void takePicture(View view) {
        Camera.Parameters parameters = mCamera.getParameters();
        parameters.setPictureFormat(ImageFormat.JPEG);
        List<Camera.Size> sizes=parameters.getSupportedPreviewSizes();
        Camera.Size previewsize=getOptimalPreviewSize(sizes,mSurfaceView.getWidth(),mSurfaceView.getHeight());
        parameters.setPreviewSize(previewsize.width,previewsize.height);
        parameters.setFocusMode(Camera.Parameters.FOCUS_MODE_AUTO);
        mCamera.autoFocus(new Camera.AutoFocusCallback() {
            @Override
            public void onAutoFocus(boolean success, Camera camera) {
                if (success) {
                    mCamera.takePicture(null, null, mPictureCallback);
                }
            }
        });
    }
    private Camera.Size getOptimalPreviewSize(List<Camera.Size> sizes, int w, int h) {
        final double ASPECT_TOLERANCE = 0.1;
        double targetRatio=(double)h / w;

        if (sizes == null) return null;

        Camera.Size optimalSize = null;
        double minDiff = Double.MAX_VALUE;

        int targetHeight = h;

        for (Camera.Size size : sizes) {
            double ratio = (double) size.width / size.height;
            if (Math.abs(ratio - targetRatio) > ASPECT_TOLERANCE) continue;
            if (Math.abs(size.height - targetHeight) < minDiff) {
                optimalSize = size;
                minDiff = Math.abs(size.height - targetHeight);
            }
        }

        if (optimalSize == null) {
            minDiff = Double.MAX_VALUE;
            for (Camera.Size size : sizes) {
                if (Math.abs(size.height - targetHeight) < minDiff) {
                    optimalSize = size;
                    minDiff = Math.abs(size.height - targetHeight);
                }
            }
        }
        return optimalSize;
    }
    private void getCamera() {
        if (mCamera == null) {
            try {
                mCamera = Camera.open();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder surfaceHolder) {

    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder surfaceHolder, int i, int i1, int i2) {
        mCamera.stopPreview();
        setStartPreview(surfaceHolder);
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder surfaceHolder) {

    }

    @Override
    protected void onResume() {
        super.onResume();
        getCamera();
        if (mSurfaceHolder != null) {
            setStartPreview(mSurfaceHolder);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        releaseCamera();
    }

    private void setStartPreview(SurfaceHolder surfaceHolder) {
        try {
            mCamera.setPreviewDisplay(surfaceHolder);
            mCamera.setDisplayOrientation(90);//将系统camera预览角度进行调整
            mCamera.startPreview();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void releaseCamera() {
        if (mCamera != null) {
            mCamera.setPreviewCallback(null);
            mCamera.stopPreview();
            mCamera.release();
            mCamera = null;
        }
    }

    private final Bitmap resize(String path) {
        int exifDegree = -111;

        try {
            ExifInterface exif = new ExifInterface(path);
            int exifOrientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,  ExifInterface.ORIENTATION_NORMAL);
            exifDegree = exifOrientationToDegrees(exifOrientation);
        } catch (Exception var9) {
        }

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        Bitmap bp = null;
        int orignalHeight = opts.outHeight;
        int orignalWidth = opts.outWidth;

        int resizeScale = 1;

        opts.inSampleSize = resizeScale;
        opts.inJustDecodeBounds = false;

        int bmSize = orignalWidth / resizeScale * (orignalHeight / resizeScale) * 4;
        if (Runtime.getRuntime().freeMemory() > (long) bmSize) {
            bp = BitmapFactory.decodeFile(path, opts);

            if (exifDegree != -111) {
                bp = rotate(bp, (float)exifDegree);
            }
            return bp;
        } else {
            return null;
        }
    }

    public final int exifOrientationToDegrees(int exifOrientation) {
        if (exifOrientation == ExifInterface.ORIENTATION_ROTATE_90) {
            return 90;
        } else if (exifOrientation == ExifInterface.ORIENTATION_ROTATE_180) {
            return 180;
        } else {
            return exifOrientation ==  ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
        }
    }

    private final Bitmap rotate(Bitmap src, float degree) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degree);
        return Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), matrix, true);
    }



}
