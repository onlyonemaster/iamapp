package mms5.onepagebook.com.onlyonesms.dialog;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import mms5.onepagebook.com.onlyonesms.R;

public class CommonDialog extends Dialog {

    private Context mContext;

    private DialogInterface.OnClickListener mPositiveListener;

    public CommonDialog(Context context) {
        super(context);
        mContext = context;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.common_dialog);

        DisplayMetrics dm = mContext.getResources().getDisplayMetrics();
        int width = dm.widthPixels;
        int height = dm.heightPixels;

        int orientation = getContext().getResources().getConfiguration().orientation;
        if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            int nHeight = 0;
            nHeight = height / 3;
            getWindow().setLayout(nHeight * 3, ViewGroup.LayoutParams.WRAP_CONTENT);
        } else {
            getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }


        Button buttonOk = (Button) findViewById(R.id.ok_btn);

        buttonOk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mPositiveListener != null)
                    mPositiveListener.onClick(CommonDialog.this, v.getId());
                dismiss();
            }
        });


    }

    public void setPositiveButton( DialogInterface.OnClickListener listener) {
        mPositiveListener = listener;
    }


}