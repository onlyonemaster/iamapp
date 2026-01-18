package mms5.onepagebook.com.onlyonesms;

import android.app.Application;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.crashlytics.FirebaseCrashlytics;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

import mms5.onepagebook.com.onlyonesms.manager.PushManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;

public class OnlyOneApplication extends Application {

    public static boolean googleStatus = true;

    public static boolean mainOpen = false;

    public static boolean mainCardInfo = false;

    public static boolean mainCardEdit = false;

    public static boolean mainCardShare = false;

    public static String mainCardSeq = "";

    public static boolean mainIam = false;

    public static String openSmsList = "";

    // Phase 2: 메모리 누수 방지 - WeakReference 사용
    public static ArrayList<WeakReference<AppCompatActivity>> mActLst = new ArrayList<>();

    @Override
    public void onCreate() {
        super.onCreate();

        // Firebase Crashlytics 초기화
        FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(true);

        PushManager.createChannel(this);
        RealmManager.init(this);
    }

    // Phase 2: WeakReference 사용으로 메모리 누수 방지
    public static void FinishAct() {
        try {
            for (WeakReference<AppCompatActivity> ref : mActLst) {
                AppCompatActivity act = ref.get();
                if (act != null && !act.isFinishing()) {
                    act.finish();
                }
            }
            mActLst.clear();
        } catch (Exception e) {
            Log.e("OnlyOneApplication", "FinishAct error", e);
        }
    }


    public static String getBaseUrl() {
        if(googleStatus) {
            return "https://www.kiam.kr";
        } else {
            return "https://nm.kiam.kr";
        }
    }

    public static String getBaseJoinUrl() {
        if(googleStatus) {
            return "https://www.kiam.kr/join.php";
        } else {
            return "https://www.obmms.net/join.php";
        }
    }


}
