package mms5.onepagebook.com.onlyonesms;

import static mms5.onepagebook.com.onlyonesms.common.Constants.PREF_TUTORIAL;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.bumptech.glide.Glide;

import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class TutorialActivity extends AppCompatActivity {

    private ViewPager mViewPagerInfo;
    private LinearLayout mLinearInfoDot;

    private CustomPagerAdapter mCustomPagerAdapter = null;

    private int mInfoPosition = 0;

    public static int ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE= 5469;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tutorial);

        mViewPagerInfo = findViewById(R.id.view_pager_info);
        mLinearInfoDot = findViewById(R.id.linear_info_dot);


        mCustomPagerAdapter = new CustomPagerAdapter(this);
        mViewPagerInfo.setAdapter(mCustomPagerAdapter);
        mViewPagerInfo.setOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int i, float v, int i1) {

            }

            @Override
            public void onPageSelected(int i) {
                switch (i) {
                    case 0:
                    case 1:
                        mLinearInfoDot.setVisibility(View.VISIBLE);
                        break;

                    default: {
                        mLinearInfoDot.setVisibility(View.GONE);
                    }

                }
                infoDot(i);
            }

            @Override
            public void onPageScrollStateChanged(int i) {
            }
        });
    }

    class CustomPagerAdapter extends PagerAdapter {

        Context mContext;
        LayoutInflater mLayoutInflater;

        String[] mResources = {
//                "http://obmms.net/iam/img/210521_iamapp_sw1.png",
//                "http://obmms.net/iam/img/210521_iamapp_sw2.png",
                RetrofitManager.BASE_URL+"/iam/img/210521_iamapp_sw3.png"
        };

        public CustomPagerAdapter(Context context) {
            mContext = context;
            mLayoutInflater = (LayoutInflater) mContext.getSystemService(Context.LAYOUT_INFLATER_SERVICE);

            for (int i = 0; i < mResources.length; i++) {
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);

                layoutParams.leftMargin = 10;
                layoutParams.rightMargin = 10;

                ImageView imageView = new ImageView(TutorialActivity.this);
                imageView.setLayoutParams(layoutParams);

                if (i == 0)
                    imageView.setImageResource(R.drawable.dot_ad_select);
                else
                    imageView.setImageResource(R.drawable.dot_ad);

//                mLinearInfoDot.addView(imageView);
            }
        }

        @Override
        public int getCount() {
            return mResources.length;
        }

        @Override
        public boolean isViewFromObject(View view, Object object) {
            return view == ((RelativeLayout) object);
        }

        @Override
        public Object instantiateItem(ViewGroup container, int position) {
            View itemView = mLayoutInflater.inflate(R.layout.main_item_info, container, false);

            ImageView imageView = (ImageView) itemView.findViewById(R.id.image_info);
            TextView btnClose = (TextView) itemView.findViewById(R.id.close_text);

//            if (position == 0) {
//                btnClose.setVisibility(View.GONE);
//            } else if (position == mResources.length - 1) {
//                btnClose.setVisibility(View.VISIBLE);
//            } else {
//                btnClose.setVisibility(View.GONE);
//            }

            btnClose.setVisibility(View.VISIBLE);

            btnClose.setOnClickListener(new View.OnClickListener() {
                @RequiresApi(api = Build.VERSION_CODES.M)
                @Override
                public void onClick(View v) {
                    Utils.PutSharedPreference( mContext, PREF_TUTORIAL , true);
                    setResult(RESULT_OK);
                    finish();
                }
            });

            Glide.with(TutorialActivity.this).load(mResources[position]).into(imageView);

            container.addView(itemView);

            return itemView;
        }

        @Override
        public void destroyItem(ViewGroup container, int position, Object object) {
            container.removeView((RelativeLayout) object);
        }
    }

    private void infoDot(int nPosition) {
        if (mLinearInfoDot == null || mLinearInfoDot.getChildCount() < nPosition)
            return;

        ((ImageView) mLinearInfoDot.getChildAt(nPosition)).setImageResource(R.drawable.dot_ad_select);
        ((ImageView) mLinearInfoDot.getChildAt(mInfoPosition)).setImageResource(R.drawable.dot_ad);

        mInfoPosition = nPosition;
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == ACTION_MANAGE_OVERLAY_PERMISSION_REQUEST_CODE) {
            if (isSystemAlertGranted()) {

                setResult(RESULT_OK);
                finish();

            }
        }
    }

    public boolean isSystemAlertGranted() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

}
