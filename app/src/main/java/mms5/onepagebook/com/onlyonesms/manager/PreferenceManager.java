package mms5.onepagebook.com.onlyonesms.manager;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import mms5.onepagebook.com.onlyonesms.MainActivity;

public class PreferenceManager {
    private static final String KEY_USER_ID = "com.onlyonesms.PreferenceManager.user_id";
    private static final String KEY_USER_PASS = "com.onlyonesms.PreferenceManager.user_password";
    private static final String KEY_USER_JSON = "com.onlyonesms.PreferenceManager.user_json";
    private static final String KEY_AGREE_WITH_POLICY = "com.onlyonesms.PreferenceManager.agree_with_policy";
    private static final String KEY_APP_VERSION = "com.onlyonesms.PreferenceManager.app_version";
    private static final String KEY_CONTACTS_UPDATED_AT = "com.onlyonesms.PreferenceManager.contacts_updated_at";
    private static final String KEY_CHANGED_NUMBER = "com.onlyonesms.PreferenceManager.changed_number";
    private static final String KEY_TOKEN = "com.onlyonesms.PreferenceManager.token";
    private static final String KEY_TOKEN_SERVER = "com.onlyonesms.PreferenceManager.token.server";
    private static final String KEY_IS_TASK_RUNNING = "com.onlyonesms.PreferenceManager.is_task_running";
    private static final String KEY_SHOW_MAKEING_DEFAULT = "com.onlyonesms.PreferenceManager.show_making_default";
    private static final String KEY_LAST_REMOVED_TIME = "com.onlyonesms.PreferenceManager.last_removed_time";
    private static final String KEY_BASE_URL = "com.onlyonesms.PreferenceManager.baseurl";
    private static final String KEY_CALLBACK_MSG_USE = "com.onlyonesms.PreferenceManager.cbmsguse";
    private static final String KEY_WEB_LOGIN_TOKEN = "com.onlyonesms.PreferenceManager.webtoken";
    private static final String KEY_WEB_LOGIN_CHECK = "com.onlyonesms.PreferenceManager.weblogincheck";
    private static final String KEY_USER_SITE_IAM = "com.onlyonesms.PreferenceManager.site_iam";
    private static final String KEY_USER_CARD_LINK = "com.onlyonesms.PreferenceManager.card_link";
    private static final String KEY_TOPIC = "com.onlyonesms.PreferenceManager.topic";

    private static final String KEY_TOPICS = "com.onlyonesms.PreferenceManager.topics";

    // Phase 10: 위치 기능 관련 설정
    private static final String KEY_LOCATION_FEATURE_ENABLED = "com.onlyonesms.PreferenceManager.location_feature_enabled";
    private static final String KEY_HAS_SEEN_LOCATION_DIALOG = "com.onlyonesms.PreferenceManager.has_seen_location_dialog";
    private static final String KEY_DEV_MODE = "com.onlyonesms.PreferenceManager.dev_mode";

    private static SharedPreferences pref;
    // Phase 3: 민감한 데이터용 암호화된 SharedPreferences
    private static SharedPreferences encryptedPref;
    private static PreferenceManager instance;

    public static PreferenceManager getInstance(Context context) {
        if (instance == null) {
            synchronized (PreferenceManager.class) {
                if (pref == null) {
                    pref = android.preference.PreferenceManager.getDefaultSharedPreferences(context);
                }

                if (encryptedPref == null) {
                    encryptedPref = createEncryptedPrefs(context);
                }

                instance = new PreferenceManager();
            }
        }

        return instance;
    }

    // Phase 3: EncryptedSharedPreferences 생성
    private static SharedPreferences createEncryptedPrefs(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            return EncryptedSharedPreferences.create(
                    context,
                    "encrypted_prefs",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            Log.e("PreferenceManager", "암호화된 SharedPreferences 생성 실패", e);
            // Fallback to normal SharedPreferences
            return context.getSharedPreferences("encrypted_prefs_fallback", Context.MODE_PRIVATE);
        }
    }

    public void setUserId(String id) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_USER_ID, id);
        editor.apply();
    }

    // Phase 3: 비밀번호 암호화 저장
    public void setUserPass(String pass) {
        SharedPreferences.Editor editor = encryptedPref.edit();
        editor.putString(KEY_USER_PASS, pass);
        editor.apply();
    }

    public String getUseId() {
        return pref.getString(KEY_USER_ID, "");
    }

    // Phase 3: 비밀번호 암호화 조회
    public String getUserPass() {
        return encryptedPref.getString(KEY_USER_PASS, "");
    }

    public void setUserJson(String userJson) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_USER_JSON, userJson);
        editor.apply();
    }

    public void setSiteIam(String site) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_USER_SITE_IAM, site);
        editor.apply();
    }
    public void setCardLink(String cardLink) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_USER_CARD_LINK, cardLink);
        editor.apply();
    }

    public String getUseJson() {
        return pref.getString(KEY_USER_JSON, "");
    }
    // Phase 3: 웹로그인 토큰 암호화
    public String getKeyWebLoginToken() {return encryptedPref.getString(KEY_WEB_LOGIN_TOKEN, "");}
    public void setKeyWebLoginToken(String token) {
        SharedPreferences.Editor editor = encryptedPref.edit();
        editor.putString(KEY_WEB_LOGIN_TOKEN, token);
        editor.apply();
    }
    public int getKeyWebLoginCheck() {return pref.getInt(KEY_WEB_LOGIN_CHECK, -1);}
    public void setKeyWebLoginCheck(int check) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putInt(KEY_WEB_LOGIN_CHECK, check);
        editor.apply();
    }
    public boolean getAgreeWithPolicy() {
        return pref.getBoolean(KEY_AGREE_WITH_POLICY, false);
    }

    public void setAgreeWithPolicy(boolean agree) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putBoolean(KEY_AGREE_WITH_POLICY, agree);
        editor.apply();
    }

    public String getVersion() {
        return pref.getString(KEY_APP_VERSION, "");
    }

    public void setVersion(String version) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_APP_VERSION, version);
        editor.apply();
    }

    public long getContactsUpdatedAt() {
        return pref.getLong(KEY_CONTACTS_UPDATED_AT, 0);
    }

    public void setContactsUpdatedAt(long timeInMillis) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putLong(KEY_CONTACTS_UPDATED_AT, timeInMillis);
        editor.apply();
    }

    public void setTopics(List<String> topic) {
        JSONArray jsonArray = new JSONArray(topic);

        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_TOPICS, jsonArray.toString());
        editor.apply();
    }

    public void setTopic(String topic) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_TOPIC, topic);
        editor.apply();
    }
    public String  getTopic() {return pref.getString(KEY_TOPIC, "");}


    public List<String> getTopics() {
        String json = pref.getString(KEY_TOPICS, null);
        List<String> list = new ArrayList<>();

        if (json != null) {
            try {
                JSONArray jsonArray = new JSONArray(json);
                for (int i = 0; i < jsonArray.length(); i++) {
                    list.add(jsonArray.getString(i));
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return list;
    }
    public boolean getChangedNumber() {
        return pref.getBoolean(KEY_CHANGED_NUMBER, false);
    }

    public void setChangedNumber(boolean changed) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putBoolean(KEY_CHANGED_NUMBER, changed);
        editor.apply();
    }

    public void clear(String from , Context context) {
        setUserId("");
        setUserJson("");
        setToken("");
        setUserPass("");
        setSiteIam("");
        setServerToken("");
        setCardLink("");
        setChangedNumber(false);
        setIsTaskRunning(false);
        setKeyWebLoginToken("");
        setTopic("");
        RetrofitManager.retrofitCall(context);
    }

    // Phase 3: 토큰 암호화
    public String getToken() {
        return encryptedPref.getString(KEY_TOKEN, "");
    }

    public void setToken(String token) {
        SharedPreferences.Editor editor = encryptedPref.edit();
        editor.putString(KEY_TOKEN, token);
        editor.apply();
    }

    public void setServerToken(String token) {
        SharedPreferences.Editor editor = encryptedPref.edit();
        editor.putString(KEY_TOKEN_SERVER, token);
        editor.apply();
    }

    public String getServerToken() {
        return encryptedPref.getString(KEY_TOKEN_SERVER, "");
    }

    public String getSiteIam() {
        return pref.getString(KEY_USER_SITE_IAM, "");
    }
    public String getCardLink() {
        return pref.getString(KEY_USER_CARD_LINK, "");
    }

    


    public boolean getIsTaskRunning() {
        return pref.getBoolean(KEY_IS_TASK_RUNNING, false);
    }

    public void setIsTaskRunning(boolean isRunning) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putBoolean(KEY_IS_TASK_RUNNING, isRunning);
        editor.apply();
    }

    public boolean getIsUseCBMsg() {
        return pref.getBoolean(KEY_CALLBACK_MSG_USE, false);
    }

    public void setIsUseCBMsg(boolean isRunning) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putBoolean(KEY_CALLBACK_MSG_USE, isRunning);
        editor.apply();
    }

    public void setShowMakingDefault(boolean yes) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putBoolean(KEY_SHOW_MAKEING_DEFAULT, yes);
        editor.apply();
    }

    public boolean getShowMaingDefault() {
        return pref.getBoolean(KEY_SHOW_MAKEING_DEFAULT, false);
    }

    public long getLastRemovedTime() {
        return pref.getLong(KEY_LAST_REMOVED_TIME, 0);
    }

    public void setLastRemovedTime(long time) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putLong(KEY_LAST_REMOVED_TIME, time);
        editor.apply();
    }

    public String getBaseUrl() {
        return pref.getString(KEY_BASE_URL, RetrofitManager.BASE_URL);
    }

    public void setBaseUrl(String baseUrl) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_BASE_URL, baseUrl);
        editor.apply();
    }

    // Phase 10: 위치 기능 설정 getter/setter
    public boolean isLocationFeatureEnabled() {
        return pref.getBoolean(KEY_LOCATION_FEATURE_ENABLED, false);
    }

    public void setLocationFeatureEnabled(boolean enabled) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putBoolean(KEY_LOCATION_FEATURE_ENABLED, enabled);
        editor.apply();
    }

    public boolean hasSeenLocationPermissionDialog() {
        return pref.getBoolean(KEY_HAS_SEEN_LOCATION_DIALOG, false);
    }

    public void setHasSeenLocationPermissionDialog(boolean seen) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putBoolean(KEY_HAS_SEEN_LOCATION_DIALOG, seen);
        editor.apply();
    }

    // ===== 2025-01-22 추가: 배터리 최적화 관련 메서드 =====
    /**
     * long 타입 값 저장
     */
    public void setLong(String key, long value) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putLong(key, value);
        editor.apply();
    }

    /**
     * long 타입 값 조회
     */
    public long getLong(String key, long defaultValue) {
        return pref.getLong(key, defaultValue);
    }

    /**
     * 개발 모드 여부 조회
     * @return 개발 모드 활성화 여부 (기본값: false)
     */
    public boolean isDevMode() {
        return pref.getBoolean(KEY_DEV_MODE, false);
    }

    /**
     * 개발 모드 설정
     * @param isDevMode 개발 모드 활성화 여부
     */
    public void setDevMode(boolean isDevMode) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putBoolean(KEY_DEV_MODE, isDevMode);
        editor.apply();
    }
}
