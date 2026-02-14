package mms5.onepagebook.com.onlyonesms.manager;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.franmontiel.persistentcookiejar.PersistentCookieJar;
import com.franmontiel.persistentcookiejar.cache.SetCookieCache;
import com.franmontiel.persistentcookiejar.persistence.SharedPrefsCookiePersistor;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import mms5.onepagebook.com.onlyonesms.MainActivity;
import mms5.onepagebook.com.onlyonesms.OnlyOneApplication;
import mms5.onepagebook.com.onlyonesms.util.Utils;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.converter.scalars.ScalarsConverterFactory;

public class RetrofitManager {

    public static final String BASE_URL = OnlyOneApplication.getBaseUrl();
    // public static final String BASE_URL = "http://192.168.99.155";
    public static final String URL_SIGN_UP = OnlyOneApplication.getBaseJoinUrl();
    public static final String BASE_URL2 = OnlyOneApplication.getBaseUrl();

    // Thread Safety: volatile 키워드 추가
    private static volatile Retrofit retrofit = null;
    private static volatile OkHttpClient client = null;
    private static volatile PersistentCookieJar cookieJar = null;

    // 동기화를 위한 락 객체
    private static final Object lock = new Object();

    public static Retrofit retrofit(Context context) {
        // Double-checked locking 패턴
        if (retrofit == null) {
            synchronized (lock) {
                if (retrofit == null) {
                    OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
            httpClient.cookieJar(cookieJar(context));
            httpClient.connectTimeout(120, TimeUnit.SECONDS);
            httpClient.readTimeout(120, TimeUnit.SECONDS);
            httpClient.writeTimeout(120, TimeUnit.SECONDS);
            httpClient.addInterceptor(new NetworkCheckInterceptor(context));
            PreferenceManager  prefManager = PreferenceManager.getInstance(context);
//            String bUrl = "https://nm.kiam.kr";
            String bUrl;
            try {
                if(prefManager.getSiteIam() !=null && !prefManager.getSiteIam().isEmpty()) {
                    if(prefManager.getSiteIam().equals("kiam")) {
                        bUrl = "https://www.kiam.kr";
                    }else {
                        bUrl = "https://" + prefManager.getSiteIam() + ".kiam.kr";
                    }
                }else {
                    bUrl = PreferenceManager.getInstance(context).getBaseUrl();
                }
            }catch (Exception e) {
                bUrl = PreferenceManager.getInstance(context).getBaseUrl();
            }

            if (MainActivity.HAS_TO_SHOW_LOGS) {
                HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
                logging.setLevel(HttpLoggingInterceptor.Level.BODY);
                httpClient.addInterceptor(logging);
            }

                    client = httpClient.build();
                    retrofit = new Retrofit.Builder()
                            .baseUrl(bUrl)
                            .client(client)
                            .addConverterFactory(ScalarsConverterFactory.create())
                            .addConverterFactory(GsonConverterFactory.create(GsonManager.getGson()))
                            .build();
                }
            }
        }
        return retrofit;
    }


    public static Retrofit retrofitCall(Context context) {
        OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
        httpClient.cookieJar(cookieJar(context));
        httpClient.connectTimeout(120, TimeUnit.SECONDS);
        httpClient.readTimeout(120, TimeUnit.SECONDS);
        httpClient.writeTimeout(120, TimeUnit.SECONDS);
        httpClient.addInterceptor(new NetworkCheckInterceptor(context));
        PreferenceManager  prefManager = PreferenceManager.getInstance(context);
//        String bUrl = "https://nm.kiam.kr";
        String bUrl;
        try {
            // 개발 모드가 활성화되면 최우선으로 개발 서버에 연결
            if (prefManager.isDevMode()) {
                bUrl = "https://dev.kiam.kr";
            } else if(prefManager.getSiteIam() !=null && !prefManager.getSiteIam().isEmpty()) {
                if(prefManager.getSiteIam().equals("kiam")) {
                    bUrl = "https://www.kiam.kr";
                }else {
                    bUrl = "https://" + prefManager.getSiteIam() + ".kiam.kr";
                }
            }else {
                bUrl = PreferenceManager.getInstance(context).getBaseUrl();
            }
        }catch (Exception e) {
            bUrl = PreferenceManager.getInstance(context).getBaseUrl();
        }

        if (MainActivity.HAS_TO_SHOW_LOGS) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BODY);
            httpClient.addInterceptor(logging);
        }

        client = httpClient.build();
        retrofit = new Retrofit.Builder()
                .baseUrl(bUrl)
                .client(client)
                .addConverterFactory(ScalarsConverterFactory.create())
                .addConverterFactory(GsonConverterFactory.create(GsonManager.getGson()))
                .build();
        return retrofit;
    }

    public static void cleanRetrofit() {
        retrofit = null;
    }

    private static PersistentCookieJar cookieJar(Context context) {
        // Double-checked locking 패턴
        if (cookieJar == null) {
            synchronized (lock) {
                if (cookieJar == null) {
                    cookieJar = new PersistentCookieJar(new SetCookieCache(), new SharedPrefsCookiePersistor(context));
                }
            }
        }
        return cookieJar;
    }

    public static void clearCookie() {
        if (cookieJar != null) {
            cookieJar.clearSession();
            cookieJar.clear();
        }
    }

    public static class NetworkCheckInterceptor implements Interceptor {
        private Context context;

        public NetworkCheckInterceptor(Context context) {
            this.context = context;
        }

        @Override
        public Response intercept(@NonNull Chain chain) throws IOException {
            if (Utils.isNetworkStateFine(context)) {
                return chain.proceed(chain.request());
            } else {
                throw new NoConnectivityException();
            }
        }
    }

    public static class NoConnectivityException extends IOException {
        @Override
        public String getMessage() {
            return "No network available, please check your WiFi or Data connection";
        }
    }
}