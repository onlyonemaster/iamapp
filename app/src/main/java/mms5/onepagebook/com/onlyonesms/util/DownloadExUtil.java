package mms5.onepagebook.com.onlyonesms.util;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLConnection;

import mms5.onepagebook.com.onlyonesms.common.Constants;

/**
 * Created by jeonghopark on 2020/05/12.
 */
public abstract class DownloadExUtil extends AsyncTask<String, Integer, String> implements Constants {
    private Context mContext;
    private String mUrlStr;
    private String mFileName;

    public DownloadExUtil(Context context, String urlStr, String fileName) {
        mContext = context;
        mUrlStr = urlStr;
        mFileName = fileName;
    }

    @Override
    protected String doInBackground(String... params) {
        int count;
        String ret = "success";

        try {
            URL url = new URL(mUrlStr);
            URLConnection conn = url.openConnection();
            conn.connect();

            InputStream inputStream = new BufferedInputStream(url.openStream());
            OutputStream outputStream = null;
            File file = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

//                ContentValues addRowValue = new ContentValues();
//
//                ContentResolver resolver = mContext.getContentResolver();
//                addRowValue.put(MediaStore.MediaColumns.DISPLAY_NAME, mFileName);
//                addRowValue.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpg");
//                addRowValue.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + File.separator + DOWNLOAD_DIR);
//
//                outputStream = resolver.openOutputStream(resolver.insert(MediaStore.Files.getContentUri("external"), addRowValue));
//                String path = getRealPathFromURI(mContext, resolver.insert(MediaStore.Files.getContentUri("external"), addRowValue));
//                int idx = path.indexOf(".png");
//                ret = path.substring(0 , idx).trim()+".png";

                file = new File(mContext.getFilesDir() , mFileName);

            } else {
                file = new File(Environment.getExternalStorageDirectory().toString() + File.separator + DOWNLOAD_DIR, mFileName);
            }
            outputStream = new FileOutputStream(file);

            byte[] data = new byte[1024];

            while ((count = inputStream.read(data)) != -1) {
                outputStream.write(data, 0, count);
            }

            outputStream.flush();
            outputStream.close();
            inputStream.close();

            ret = file.getAbsolutePath();
            Intent mediaScanIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
            File f1 = new File("file://" + Environment.getExternalStorageDirectory().toString() + File.separator + DOWNLOAD_DIR);
            Uri contentUri = Uri.fromFile(f1);
            mediaScanIntent.setData(contentUri);
            mContext.sendBroadcast(mediaScanIntent);

        } catch (IOException e) {
            ret = "fail";
            fail(ret);
            Utils.Log("Downloader doInBackground() " + e.toString());
        }

        return ret;
    }

    @Override
    protected void onPreExecute() {
        super.onPreExecute();
    }

    @Override
    protected void onPostExecute(String s) {
        super.onPostExecute(s);
        callback(s);
    }

    @Override
    protected void onProgressUpdate(Integer... values) {
        super.onProgressUpdate(values);
    }

    @Override
    protected void onCancelled(String s) {
        super.onCancelled(s);
    }

    @Override
    protected void onCancelled() {
        super.onCancelled();
    }

    public abstract void callback(String result);

    public abstract void fail(String result);

    public String getRealPathFromURI(Context context, Uri contentUri) {
        Cursor cursor = null;
        try {
            String[] proj = { MediaStore.Images.Media.DATA };
            cursor = context.getContentResolver().query(contentUri,  proj, null, null, null);
            int column_index = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
            cursor.moveToFirst();
            return cursor.getString(column_index);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }
}

