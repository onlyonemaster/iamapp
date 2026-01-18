package mms5.onepagebook.com.onlyonesms.base;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import mms5.onepagebook.com.onlyonesms.OnlyOneApplication;
import mms5.onepagebook.com.onlyonesms.common.Constants;

public abstract class BaseFragment extends Fragment implements Constants {
    public Context mContext;
    public OnlyOneApplication mApplication;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mContext = getContext();
        mApplication = (OnlyOneApplication) getActivity().getApplication();
    }


}
