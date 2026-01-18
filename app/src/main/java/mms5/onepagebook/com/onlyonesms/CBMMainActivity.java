package mms5.onepagebook.com.onlyonesms;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager.widget.ViewPager;

import java.util.ArrayList;

import mms5.onepagebook.com.onlyonesms.adapter.ViewPagerAdapter;
import mms5.onepagebook.com.onlyonesms.base.BaseFragment;
import mms5.onepagebook.com.onlyonesms.common.Constants;
import mms5.onepagebook.com.onlyonesms.common.ZoomOutPageTransformer;
import mms5.onepagebook.com.onlyonesms.fragment.CBMTab1Fragment;
import mms5.onepagebook.com.onlyonesms.fragment.CBMTab2Fragment;
import mms5.onepagebook.com.onlyonesms.fragment.CBMTab3Fragment;

public class CBMMainActivity extends AppCompatActivity implements Constants, View.OnClickListener {
    private Context mContext;

    private ArrayList<BaseFragment> mFragments;
    private TextView[] mTvTab;
    private View[] mVTab;

    private int mMainTab;

    private ViewPager mViewPager;
    private ViewPagerAdapter mViewPagerAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cbm_main);

        mContext = getApplicationContext();

        findViewById(R.id.rl_main_tab_1).setOnClickListener(this);
        findViewById(R.id.rl_main_tab_2).setOnClickListener(this);
        findViewById(R.id.rl_main_tab_3).setOnClickListener(this);

        mMainTab = NOTHING;

        mTvTab = new TextView[3];
        mTvTab[0] = findViewById(R.id.tv_main_tab_1);
        mTvTab[1] = findViewById(R.id.tv_main_tab_2);
        mTvTab[2] = findViewById(R.id.tv_main_tab_3);

        mVTab = new View[3];
        mVTab[0] = findViewById(R.id.v_main_tab_1);
        mVTab[1] = findViewById(R.id.v_main_tab_2);
        mVTab[2] = findViewById(R.id.v_main_tab_3);

        setMainTab(0);
        initView();
    }

    @Override
    public void onClick(View view) {
        int vid = view.getId();

        if (vid == R.id.rl_main_tab_1) {
            mViewPager.setCurrentItem(0);
        } else if (vid == R.id.rl_main_tab_2) {
            mViewPager.setCurrentItem(1);
        } else if (vid == R.id.rl_main_tab_3) {
            mViewPager.setCurrentItem(2);
        }
    }

    private void initView() {
        if (mFragments == null) {
            mFragments = new ArrayList<>();
            mFragments.add(CBMTab1Fragment.create());
            mFragments.add(CBMTab2Fragment.create());
            mFragments.add(CBMTab3Fragment.create());
        }

        if (mViewPager == null) {
            mViewPager = findViewById(R.id.view_pager);
        }

        mViewPager.setPageTransformer(true, new ZoomOutPageTransformer());
        if (mViewPagerAdapter == null) {
            mViewPagerAdapter = new ViewPagerAdapter(getSupportFragmentManager(), mFragments);
        }

        mViewPager.setAdapter(mViewPagerAdapter);
        mViewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {}

            @Override
            public void onPageSelected(int position) {
                setMainTab(position);
            }

            @Override
            public void onPageScrollStateChanged(int state) {

            }
        });
    }

    private void setMainTab(int tab) {
        if (mMainTab == tab) return;

        if (mMainTab == 0) {
            mVTab[0].setVisibility(View.GONE);
        } else if (mMainTab == 1) {
            mVTab[1].setVisibility(View.GONE);
        } else if (mMainTab == 2) {
            mVTab[2].setVisibility(View.GONE);
        }

        if (tab == 0) {
            mVTab[0].setVisibility(View.VISIBLE);
            mVTab[0].setBackgroundColor(Color.rgb(0x29, 0x65, 0xA7));
        } else if (tab == 1) {
            mVTab[1].setVisibility(View.VISIBLE);
            mVTab[1].setBackgroundColor(Color.rgb(0x29, 0x65, 0xA7));
        } else if (tab == 2) {
            mVTab[2].setVisibility(View.VISIBLE);
            mVTab[2].setBackgroundColor(Color.rgb(0x29, 0x65, 0xA7));
        }

        mMainTab = tab;
    }
}
