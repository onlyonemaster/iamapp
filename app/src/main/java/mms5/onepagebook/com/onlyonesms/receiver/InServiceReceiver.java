package mms5.onepagebook.com.onlyonesms.receiver;

import static android.content.Context.WINDOW_SERVICE;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.text.HtmlCompat;

import com.bumptech.glide.Glide;

import mms5.call.CallUtils;
import mms5.onepagebook.com.onlyonesms.DoorActivity;
import mms5.onepagebook.com.onlyonesms.OnlyOneApplication;
import mms5.onepagebook.com.onlyonesms.R;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.db.CallListConfigurationVo;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBCallHelperDao;
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBHelperDao;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class InServiceReceiver extends BroadcastReceiver implements Constants {
    private static boolean mIsRinging = false;
    private static String mPhoneNumberIn;
    private static String mPhoneNumberOut;

    private boolean show = false;

    @Override
    public void onReceive(Context context, Intent intent) {


        String action = intent.getAction();
        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);


        if (action.equals(Intent.ACTION_NEW_OUTGOING_CALL)) {
            mPhoneNumberOut = intent.getExtras().getString(Intent.EXTRA_PHONE_NUMBER);
        } else if (action.equals("android.intent.action.PHONE_STATE")) {
            if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
                if(mPhoneNumberIn == null && intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) != null) {
                    mPhoneNumberIn = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
                    if(!show) {

                        if ( Utils.GetBooleanSharedCallPreference(context, Constants.PREF_SPAM) ) {
                            SQLiteDBCallHelperDao sQLiteDBHelperDao = new SQLiteDBCallHelperDao(context);
                            CallListConfigurationVo data = sQLiteDBHelperDao.getConfiguration(mPhoneNumberIn);

                            if(data == null) {
                                settingWindowManager(context ,mPhoneNumberIn );
                            }else {
                                CallUtils ad = new CallUtils();
                                ad.endCall(context);
                            }
                        }


                    }
                }

                if (mPhoneNumberIn != null) mIsRinging = true;
            } else if (TelephonyManager.EXTRA_STATE_IDLE.equals(state)) {
                if (mIsRinging) {
                    mIsRinging = false;

                }
            }
        }
    }


    private void settingWindowManager(Context context , String phone ) {

        show = true;
        LayoutInflater mInflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View mView = mInflater.inflate(R.layout.window_manager_spam, null);

        int layout_parms;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            layout_parms = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }
        else {
            layout_parms = WindowManager.LayoutParams.TYPE_PHONE;
        }
        WindowManager.LayoutParams  mParams= new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layout_parms,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);


        AppCompatTextView title = mView.findViewById(R.id.tv_text);
        AppCompatImageView close = mView.findViewById(R.id.ic_close);
        AppCompatTextView spam = mView.findViewById(R.id.tv_spam);

        WindowManager mManager = (WindowManager) context.getSystemService(WINDOW_SERVICE);
        spam.setText(HtmlCompat.fromHtml(context.getString(R.string.spam_comment), HtmlCompat.FROM_HTML_MODE_LEGACY));
        title.setText(phone);
        close.setOnClickListener(v -> {
            show = false;
            mPhoneNumberIn = null;
            mManager.removeView(mView);

        });
        spam.setOnClickListener(v -> {
            SQLiteDBCallHelperDao sQLiteDBHelperDao = new SQLiteDBCallHelperDao(context);
            sQLiteDBHelperDao.addConfiguration(new CallListConfigurationVo(phone , phone));
            show = false;
            mPhoneNumberIn = null;
            mManager.removeView(mView);
            CallUtils ad = new CallUtils();
            ad.endCall(context);
        });

        Handler handler = new Handler();
        handler.postDelayed(() -> {
            if(show) {
                mManager.removeView(mView);
            }
        },5000);

        mManager.addView(mView, mParams);
    }


}
