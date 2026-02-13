package mms5.onepagebook.com.onlyonesms.manager;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

import androidx.annotation.RequiresApi;

import mms5.onepagebook.com.onlyonesms.R;

/**
 * 배터리 최적화 제외 요청 헬퍼 클래스
 * Android 6+ 에서 백그라운드 실행을 위해 배터리 최적화 제외 목록에 앱 추가 요청
 *
 * 2025-01-22 추가
 */
public class BatteryOptimizationHelper {

    /**
     * 배터리 최적화가 적용되어 있는지 확인
     */
    public static boolean isBatteryOptimizationEnabled(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                return !pm.isIgnoringBatteryOptimizations(context.getPackageName());
            }
        }
        return false;
    }

    /**
     * 배터리 최적화 제외 요청 Dialog 표시
     */
    public static void showBatteryOptimizationDialog(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return; // Android 6 미만은 배터리 최적화 미지원
        }

        if (!isBatteryOptimizationEnabled(context)) {
            return; // 이미 배터리 최적화 제외됨
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("백그라운드 문자 발송 안내 (선택사항)");
        builder.setMessage(
            "IAM 앱이 백그라운드에서 문자 발송 요청을 처리하려면 배터리 최적화 제외가 도움이 됩니다.\n\n" +
            "✓ 이 설정은 선택사항입니다\n" +
            "✓ PC에서 요청한 문자를 놓치지 않고 발송할 수 있습니다\n" +
            "✓ 배터리 사용량은 실제 문자 발송 시에만 증가합니다\n\n" +
            "배터리 최적화 제외를 원하지 않으면 '나중에'를 선택하세요.");

        builder.setPositiveButton("설정하기", (dialog, which) -> {
            requestIgnoreBatteryOptimizations(context);
        });

        builder.setNegativeButton("나중에", (dialog, which) -> {
            dialog.dismiss();
        });

        builder.setCancelable(true);
        builder.show();
    }

    /**
     * 배터리 최적화 제외 요청 Intent 실행
     */
    @RequiresApi(api = Build.VERSION_CODES.M)
    public static void requestIgnoreBatteryOptimizations(Context context) {
        Intent intent = new Intent();
        intent.setAction(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
        intent.setData(Uri.parse("package:" + context.getPackageName()));

        try {
            context.startActivity(intent);
        } catch (Exception e) {
            // 배터리 최적화 설정 화면으로 대체
            openBatteryOptimizationSettings(context);
        }
    }

    /**
     * 배터리 최적화 설정 화면 직접 열기 (대체 방법)
     */
    private static void openBatteryOptimizationSettings(Context context) {
        Intent intent = new Intent();

        if (Build.VERSION.SDK_INT >= 33) {
            // Android 13+ (API 33)
            intent.setAction("android.settings.APP_BATTERY_USAGE_SETTINGS");
        } else {
            // Android 6-12
            intent.setAction(Settings.ACTION_BATTERY_SAVER_SETTINGS);
        }

        try {
            context.startActivity(intent);
        } catch (Exception e) {
            // 기본 설정 앱으로 폴백
            intent = new Intent(Settings.ACTION_SETTINGS);
            context.startActivity(intent);
        }
    }

    /**
     * 앱 시작 시 배터리 최적화 체크 (한 번만 표시되도록)
     */
    public static void checkAndNotifyBatteryOptimization(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return; // Android 6 미만은 배터리 최적화 미지원
        }

        PreferenceManager prefManager = PreferenceManager.getInstance(context);

        // 이미 사용자가 거절했으면 다시 표시하지 않음 (1주일 주기로 재알림)
        long lastNotificationTime = prefManager.getLong("battery_optimization_notification_time", 0);
        long currentTime = System.currentTimeMillis();
        long oneWeekInMillis = 7 * 24 * 60 * 60 * 1000L;

        if (currentTime - lastNotificationTime > oneWeekInMillis && isBatteryOptimizationEnabled(context)) {
            showBatteryOptimizationDialog(context);
            prefManager.setLong("battery_optimization_notification_time", currentTime);
        }
    }
}
