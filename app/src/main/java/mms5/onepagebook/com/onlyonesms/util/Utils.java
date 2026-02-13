package mms5.onepagebook.com.onlyonesms.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.preference.PreferenceManager;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

import mms5.onepagebook.com.onlyonesms.common.Constants;

public class Utils {
    public static String[] checkPermissions(Context context) {
        ArrayList<String> permissionToRequest = new ArrayList<>();

        if (checkNoPermission(context, Manifest.permission.SEND_SMS)) {
            permissionToRequest.add(Manifest.permission.SEND_SMS);
        }
        if (checkNoPermission(context, Manifest.permission.READ_SMS)) {
            permissionToRequest.add(Manifest.permission.READ_SMS);
        }

        if (checkNoPermission(context, Manifest.permission.READ_PHONE_STATE)) {
            permissionToRequest.add(Manifest.permission.READ_PHONE_STATE);
        }
        if (checkNoPermission(context, Manifest.permission.READ_CONTACTS)) {
            permissionToRequest.add(Manifest.permission.READ_CONTACTS);
        }
        if (checkNoPermission(context, Manifest.permission.WRITE_CONTACTS)) {
            permissionToRequest.add(Manifest.permission.WRITE_CONTACTS);
        }

        if (checkNoPermission(context, Manifest.permission.PROCESS_OUTGOING_CALLS)) {
            permissionToRequest.add(Manifest.permission.PROCESS_OUTGOING_CALLS);
        }

        if(Build.VERSION.SDK_INT >= 33) {
            if (checkNoPermission(context, Manifest.permission.READ_MEDIA_IMAGES)) {
                permissionToRequest.add(Manifest.permission.READ_MEDIA_IMAGES);

            }
            if (checkNoPermission(context, Manifest.permission.READ_MEDIA_VIDEO)) {
                permissionToRequest.add(Manifest.permission.READ_MEDIA_VIDEO);

            }
            if (checkNoPermission(context, Manifest.permission.POST_NOTIFICATIONS)) {
                permissionToRequest.add(Manifest.permission.POST_NOTIFICATIONS);

            }

        } else {
            if (checkNoPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
                permissionToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
            if (checkNoPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)) {
                permissionToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
        }

        if(Build.VERSION.SDK_INT >=28) {
            if (checkNoPermission(context, Manifest.permission.ANSWER_PHONE_CALLS)) {
                permissionToRequest.add(Manifest.permission.ANSWER_PHONE_CALLS);
            }
        }

        if (checkNoPermission(context, Manifest.permission.RECEIVE_MMS)) {
            permissionToRequest.add(Manifest.permission.RECEIVE_MMS);
        }

        if (checkNoPermission(context, Manifest.permission.CAMERA)) {
            permissionToRequest.add(Manifest.permission.CAMERA);
        }

        if (checkNoPermission(context, Manifest.permission.READ_CALL_LOG)) {
            permissionToRequest.add(Manifest.permission.READ_CALL_LOG);
        }
//
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
//            if (checkNoPermission(context, Manifest.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING)) {
//                permissionToRequest.add(Manifest.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING);
//            }
//        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (checkNoPermission(context, Manifest.permission.RECEIVE_SMS)) {
                permissionToRequest.add(Manifest.permission.RECEIVE_SMS);
            }
        }

        String[] permissionArray = new String[permissionToRequest.size()];
        for (int i = 0; i < permissionToRequest.size(); i++) {
            permissionArray[i] = permissionToRequest.get(i);
            Log("perm " + i + " " + permissionArray[i]);
        }

        return permissionArray;
    }

    public static String[] checkPermissionsCallback(Context context) {
        ArrayList<String> permissionToRequest = new ArrayList<>();

        if (checkNoPermission(context, Manifest.permission.SEND_SMS)) {
            permissionToRequest.add(Manifest.permission.SEND_SMS);
        }
        if (checkNoPermission(context, Manifest.permission.READ_SMS)) {
            permissionToRequest.add(Manifest.permission.READ_SMS);
        }

        // PROCESS_OUTGOING_CALLS: Android 10+에서 Deprecated, Google Play 정책 위반
        // if (checkNoPermission(context, Manifest.permission.PROCESS_OUTGOING_CALLS)) {
        //     permissionToRequest.add(Manifest.permission.PROCESS_OUTGOING_CALLS);
        // }

        if(Build.VERSION.SDK_INT >= 33) {
            if (checkNoPermission(context, Manifest.permission.READ_MEDIA_IMAGES)) {
                permissionToRequest.add(Manifest.permission.READ_MEDIA_IMAGES);

            }
            if (checkNoPermission(context, Manifest.permission.READ_MEDIA_VIDEO)) {
                permissionToRequest.add(Manifest.permission.READ_MEDIA_VIDEO);

            }
            if (checkNoPermission(context, Manifest.permission.POST_NOTIFICATIONS)) {
                permissionToRequest.add(Manifest.permission.POST_NOTIFICATIONS);

            }

        } else {
            if (checkNoPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
                permissionToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
            if (checkNoPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)) {
                permissionToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
        }

        if(Build.VERSION.SDK_INT >=28) {
            if (checkNoPermission(context, Manifest.permission.ANSWER_PHONE_CALLS)) {
                permissionToRequest.add(Manifest.permission.ANSWER_PHONE_CALLS);
            }
        }

        if (checkNoPermission(context, Manifest.permission.RECEIVE_MMS)) {
            permissionToRequest.add(Manifest.permission.RECEIVE_MMS);
        }

        // READ_CALL_LOG: Google Play 정책 - 통화 차단 앱만 사용 가능
        // if (checkNoPermission(context, Manifest.permission.READ_CALL_LOG)) {
        //     permissionToRequest.add(Manifest.permission.READ_CALL_LOG);
        // }

//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
//            if (checkNoPermission(context, Manifest.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING)) {
//                permissionToRequest.add(Manifest.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING);
//            }
//        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (checkNoPermission(context, Manifest.permission.RECEIVE_SMS)) {
                permissionToRequest.add(Manifest.permission.RECEIVE_SMS);
            }
        }

        String[] permissionArray = new String[permissionToRequest.size()];
        for (int i = 0; i < permissionToRequest.size(); i++) {
            permissionArray[i] = permissionToRequest.get(i);
            Log("perm " + i + " " + permissionArray[i]);
        }

        return permissionArray;
    }


    public static String[] checkPermissionsCamera(Context context) {
        ArrayList<String> permissionToRequest = new ArrayList<>();

        if (checkNoPermission(context, Manifest.permission.CAMERA)) {
            permissionToRequest.add(Manifest.permission.CAMERA);
        }


        String[] permissionArray = new String[permissionToRequest.size()];
        for (int i = 0; i < permissionToRequest.size(); i++) {
            permissionArray[i] = permissionToRequest.get(i);
            Log("perm " + i + " " + permissionArray[i]);
        }

        return permissionArray;
    }

    public static String[] checkPermissionsLogin(Context context) {
        ArrayList<String> permissionToRequest = new ArrayList<>();

        // 2026-02-12: 앱 설치 시에는 연락처 권한만 요청 (분산 권한 요청 방식)
        // 전화번호 권한(READ_PHONE_STATE, READ_PHONE_NUMBERS)은 로그인 시 요청
        // 알림 권한(POST_NOTIFICATIONS)은 필요 시 런타임 요청
        if (checkNoPermission(context, Manifest.permission.READ_CONTACTS)) {
            permissionToRequest.add(Manifest.permission.READ_CONTACTS);
        }
        if (checkNoPermission(context, Manifest.permission.WRITE_CONTACTS)) {
            permissionToRequest.add(Manifest.permission.WRITE_CONTACTS);
        }

        String[] permissionArray = new String[permissionToRequest.size()];
        for (int i = 0; i < permissionToRequest.size(); i++) {
            permissionArray[i] = permissionToRequest.get(i);
            Log("perm " + i + " " + permissionArray[i]);
        }

        return permissionArray;
    }


    public static String[] checkPermission(Context context) {
        ArrayList<String> permissionToRequest = new ArrayList<>();

        if (checkNoPermission(context, Manifest.permission.READ_PHONE_STATE)) {
            permissionToRequest.add(Manifest.permission.READ_PHONE_STATE);
        }

        String[] permissionArray = new String[permissionToRequest.size()];
        for (int i = 0; i < permissionToRequest.size(); i++) {
            permissionArray[i] = permissionToRequest.get(i);
            Log("perm " + i + " " + permissionArray[i]);
        }

        return permissionArray;
    }

    /**
     * 전화번호 권한 체크 (로그인 및 동기화 시 사용)
     * 2026-02-12: 분산 권한 요청 방식 - 로그인 시점에 전화번호 권한 요청
     */
    public static String[] checkPhonePermissions(Context context) {
        ArrayList<String> permissionToRequest = new ArrayList<>();

        if (checkNoPermission(context, Manifest.permission.READ_PHONE_STATE)) {
            permissionToRequest.add(Manifest.permission.READ_PHONE_STATE);
        }

        // Android 13+ 전화번호 읽기 권한
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkNoPermission(context, Manifest.permission.READ_PHONE_NUMBERS)) {
                permissionToRequest.add(Manifest.permission.READ_PHONE_NUMBERS);
            }
        }

        String[] permissionArray = new String[permissionToRequest.size()];
        for (int i = 0; i < permissionToRequest.size(); i++) {
            permissionArray[i] = permissionToRequest.get(i);
            Log("phone_perm " + i + " " + permissionArray[i]);
        }

        return permissionArray;
    }

    /**
     * 전화번호 권한이 있는지 체크
     */
    public static boolean hasPhonePermissions(Context context) {
        boolean hasPhoneState = ActivityCompat.checkSelfPermission(context,
            Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            boolean hasPhoneNumbers = ActivityCompat.checkSelfPermission(context,
                Manifest.permission.READ_PHONE_NUMBERS) == PackageManager.PERMISSION_GRANTED;
            return hasPhoneState && hasPhoneNumbers;
        }

        return hasPhoneState;
    }

    public static boolean checkNoPermission(Context context, String permission) {
        int permissionState = ActivityCompat.checkSelfPermission(context, permission);
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !(permissionState == PackageManager.PERMISSION_GRANTED);
    }

  public static boolean isNetworkStateFine(Context context) {
    if (context == null) {
      return true;
    }
    ConnectivityManager manager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

    // Android 6.0 (API 23) 이상에서는 NetworkCapabilities 사용 (deprecated API 대체)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      android.net.Network network = manager.getActiveNetwork();
      if (network == null) {
        return false;
      }

      android.net.NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
      return capabilities != null && (
              capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
              capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) ||
              capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
      );
    } else {
      // Android 6.0 미만 (레거시 지원)
      NetworkInfo networkInfo = manager.getActiveNetworkInfo();
      return networkInfo != null && networkInfo.isConnected();
    }
  }

    @SuppressLint("HardwareIds")
    public static String getPhoneNumber(Context context) {
        try {
            TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);

            // Android 13 (API 33) 이상에서는 READ_PHONE_NUMBERS 권한 필요
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ActivityCompat.checkSelfPermission(context,
                        Manifest.permission.READ_PHONE_NUMBERS) != PackageManager.PERMISSION_GRANTED) {
                    return "";
                }
            } else {
                // Android 13 미만에서는 READ_PHONE_STATE 권한 사용
                if (ActivityCompat.checkSelfPermission(context,
                        Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                    return "";
                }
            }

            String phoneNumber = telephonyManager == null || TextUtils.isEmpty(telephonyManager.getLine1Number()) ?
                    "" :
                    telephonyManager.getLine1Number();
            if (phoneNumber.startsWith("+82")) {
                phoneNumber = "0" + phoneNumber.substring(3);
            }

            phoneNumber = phoneNumber.replace("-", "");
            phoneNumber = phoneNumber.replace(" ", "");
            return phoneNumber;
        }catch (Exception e) {
            Log.e("Utils", "Error getting phone number", e);
            return "";
        }

    }

    public static boolean hasUsim(Context context) {
        TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        int simState = telephonyManager != null ? telephonyManager.getSimState() : TelephonyManager.SIM_STATE_UNKNOWN;
        return simState != TelephonyManager.SIM_STATE_ABSENT && simState != TelephonyManager.SIM_STATE_UNKNOWN;
    }

    public static String getTelecom(Context context) {
        TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        if (ActivityCompat.checkSelfPermission(context,
                Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return "";
        }

        if (telephonyManager != null) {
            return telephonyManager.getNetworkOperatorName();
        } else {
            return "";
        }
    }

    public static String getDeviceModel() {
        return Build.MODEL + "_" + Build.DEVICE;
    }

    public static String getAppVersion(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return "";
        }
    }

    public static boolean IsEmpty(String data) {
        if (data == null) return true;
        String d = data.trim();
        if (d.length() == 0) return true;

        return false;
    }

    public static void Log(String msg) {
        if (Constants.LOG_VISIBLE) {
            android.util.Log.d("IAM_DEBUG", msg);
        }
    }

    public static String GetStringSharedPreference(Context context, String key) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getString(key, "");
    }

    public static void PutSharedPreference(Context context, String key, String value) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        SharedPreferences.Editor editor = prefs.edit();

        editor.putString(key, value);
        editor.commit();
    }

    public static int GetIntSharedPreference(Context context, String key) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getInt(key, -1);
    }
    public static int GetIntSharedPreferenceNew(Context context, String key) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getInt(key, 4);
    }

    public static int GetIntSharedPreferenceTel(Context context, String key) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getInt(key, 0);
    }

    public static void PutSharedPreference(Context context, String key, int value) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        SharedPreferences.Editor editor = prefs.edit();

        editor.putInt(key, value);
        editor.commit();
    }

    public static boolean GetBooleanSharedPreference(Context context, String key) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getBoolean(key, false);
    }
    public static boolean GetBooleanSharedNewPreference(Context context, String key) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getBoolean(key, false);
    }
    public static boolean GetBooleanSharedCallPreference(Context context, String key) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getBoolean(key, true);
    }

    public static void PutSharedPreference(Context context, String key, boolean value) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        SharedPreferences.Editor editor = prefs.edit();

        editor.putBoolean(key, value);
        editor.commit();
    }

  public static Long GetLongSharedPreference(Context context, String key) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    return prefs.getLong(key, 0);
  }

  public static void PutSharedPreference(Context context, String key, long value) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    SharedPreferences.Editor editor = prefs.edit();

    editor.putLong(key, value);
    editor.commit();
  }

  public static boolean Is010PhoneNumber(String str) {
        // return true;
        if(str == null) return false;
        String val = str.trim();
        if(val.length() == 0) return false;
        if (val.substring(0, 3).equals("010")) return true;
        return false;
    }

    public static String getDateStr() {
        long now = System.currentTimeMillis();
        Date date = new Date(now);
        SimpleDateFormat sdfNow = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        return sdfNow.format(date);
    }

    public static void removeBadge(Context context) {
        int badgeCount = 0;
        Intent intent = new Intent("android.intent.action.BADGE_COUNT_UPDATE");
        intent.putExtra("badge_count", badgeCount);

        intent.putExtra("badge_count_package_name", ((Activity) context).getComponentName().getPackageName());
        intent.putExtra("badge_count_class_name", ((Activity) context).getComponentName().getClassName());
//    //앱의  패키지 명
//    intent.putExtra("badge_count_package_name","mms5.onepagebook.com.onlyonesms");
//    // AndroidManifest.xml에 정의된 메인 activity 명
//    intent.putExtra("badge_count_class_name", "mms5.onepagebook.com.onlyonesms.LogInActivity");
        context.sendBroadcast(intent);

        NotificationManager notificationManager = (NotificationManager) context.getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.cancelAll();
    }

    /**
     * 권한 설명 다이얼로그 표시 (Google Play 정책 준수)
     * 권한 요청 전에 사용자에게 왜 그 권한이 필요한지 설명합니다.
     *
     * @param activity Activity 컨텍스트
     * @param permissions 요청할 권한 배열
     * @param onAllowCallback 사용자가 "권한 허용" 버튼을 누른 경우 실행될 콜백
     */
    public static void showPermissionRationaleDialog(
            final Activity activity,
            final String[] permissions,
            final Runnable onAllowCallback) {

        if (permissions == null || permissions.length == 0) {
            if (onAllowCallback != null) {
                onAllowCallback.run();
            }
            return;
        }

        // 권한 그룹 분류
        boolean needsSms = false;
        boolean needsStorage = false;
        boolean needsNotification = false;
        boolean needsPhone = false;
        boolean needsCamera = false;

        for (String permission : permissions) {
            if (permission.contains("SMS") || permission.contains("MMS")) {
                needsSms = true;
            } else if (permission.contains("STORAGE") || permission.contains("MEDIA")) {
                needsStorage = true;
            } else if (permission.contains("NOTIFICATION")) {
                needsNotification = true;
            } else if (permission.contains("PHONE") || permission.contains("CALL")) {
                needsPhone = true;
            } else if (permission.contains("CAMERA")) {
                needsCamera = true;
            }
        }

        // 설명 메시지 구성
        StringBuilder message = new StringBuilder();
        message.append("IAM 앱의 핵심 기능을 사용하기 위해\n다음 권한이 필요합니다:\n\n");

        if (needsSms) {
            message.append("📱 문자 메시지\n");
            message.append("   • PC-폰 문자 발송\n");
            message.append("   • 발송 내역 관리\n\n");
        }
        if (needsStorage) {
            message.append("📂 저장소/미디어\n");
            message.append("   • MMS 이미지/동영상 첨부\n");
            message.append("   • 명함 이미지 업로드\n\n");
        }
        if (needsNotification) {
            message.append("🔔 알림\n");
            message.append("   • 문자 발송 요청 알림\n");
            message.append("   • 예약 문자 상태 알림\n\n");
        }
        if (needsPhone) {
            message.append("📞 전화 상태\n");
            message.append("   • 전화번호 자동 인식\n");
            message.append("   • 사용자 인증\n\n");
        }
        if (needsCamera) {
            message.append("📷 카메라\n");
            message.append("   • 명함 촬영 및 인식\n");
            message.append("   • 프로필 사진 촬영\n\n");
        }

        message.append("※ 이 권한들은 앱의 핵심 기능을 위해 필요하며,\n   다른 용도로 사용되지 않습니다.");

        // 다이얼로그 표시
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(activity);
        builder.setTitle("권한 요청 안내");
        builder.setMessage(message.toString());
        builder.setPositiveButton("권한 허용", new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface dialog, int which) {
                dialog.dismiss();
                if (onAllowCallback != null) {
                    onAllowCallback.run();
                }
            }
        });
        builder.setNegativeButton("나중에", new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface dialog, int which) {
                dialog.dismiss();
            }
        });
        builder.setCancelable(false);
        builder.show();
    }
}
