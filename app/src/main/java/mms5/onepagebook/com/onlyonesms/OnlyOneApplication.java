package mms5.onepagebook.com.onlyonesms;

import android.app.Application;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.crashlytics.FirebaseCrashlytics;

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

    public static ArrayList<AppCompatActivity> mActLst = new ArrayList<AppCompatActivity>();

    @Override
    public void onCreate() {
        super.onCreate();

        // Firebase Crashlytics 초기화
        FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(true);

        PushManager.createChannel(this);
        RealmManager.init(this);
    }

    public static void FinishAct() {
        try {
            int iCnt = mActLst.size();
            for (int i = iCnt - 1; i >= 0; i--) {
                AppCompatActivity act = mActLst.get(i);
                if (act != null)
                    act.finish();
            }
        } catch (Exception e) {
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
