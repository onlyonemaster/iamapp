package mms5.onepagebook.com.onlyonesms.adapter;


import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

import java.util.ArrayList;

import mms5.onepagebook.com.onlyonesms.base.BaseFragment;

public class ViewPagerAdapter extends FragmentPagerAdapter {
    private ArrayList<BaseFragment> mFragments;

    public ViewPagerAdapter(FragmentManager fragmentManager, ArrayList<BaseFragment> fragments) {
        super(fragmentManager);
        mFragments = fragments;
    }

    @Override
    public Fragment getItem(int position) {
        return mFragments.get(position);
    }

    @Override
    public int getCount() {
        return mFragments.size();
    }
}
