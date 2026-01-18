package mms5.onepagebook.com.onlyonesms;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.bumptech.glide.Glide;

public class EmergencyPopupActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        // 옵션 설정
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            );
        }

        setContentView(R.layout.sms_layout); // 기존 View 재사용

        ConstraintLayout popupContainer = findViewById(R.id.popup_container);

// 최대 너비 600dp로 제한
        int maxWidthPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 360, getResources().getDisplayMetrics());

        ViewGroup.LayoutParams layoutParams = popupContainer.getLayoutParams();
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        layoutParams.width = Math.min(screenWidth - 100, maxWidthPx); // 100 = 50dp * 2
        popupContainer.setLayoutParams(layoutParams);

        // 진동
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(1000, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(2000);
            }
        }

        // WakeLock
        PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = powerManager.newWakeLock(
                PowerManager.FULL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE,
                "yourApp:AlertWakeLock"
        );
        wakeLock.acquire(3000);

        // UI 세팅
        AppCompatImageView ivProfile = findViewById(R.id.iv_profile);
        AppCompatImageView ivClose = findViewById(R.id.iv_close);
        AppCompatImageView clImage = findViewById(R.id.cl_image);
        AppCompatTextView clTitle = findViewById(R.id.cl_title);
        AppCompatTextView clContent = findViewById(R.id.cl_content);
        AppCompatTextView tvList = findViewById(R.id.tv_list);

        Intent intent = getIntent();
        String title = intent.getStringExtra("title");
        String message = intent.getStringExtra("message");
        String icon = intent.getStringExtra("icon");
        String imageLink = intent.getStringExtra("imageLink");
        String listUrl = intent.getStringExtra("listUrl");

        clTitle.setText(title);
        clContent.setText(message);

        Glide.with(this).load(icon).circleCrop().into(ivProfile);
        Glide.with(this).load(imageLink).into(clImage);

        ivClose.setOnClickListener(v -> finish());

        tvList.setOnClickListener(v -> {
            OnlyOneApplication.openSmsList = listUrl;
            Intent doorIntent = new Intent(this, DoorActivity.class);
            doorIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(doorIntent);
            finish();
        });
    }


}