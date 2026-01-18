package mms5.onepagebook.com.onlyonesms.dialog;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;

import mms5.onepagebook.com.onlyonesms.R;
import mms5.onepagebook.com.onlyonesms.api.response.CardResult;

public class CardDialog extends Dialog {

    private Context mContext;
    private CardResult mCardResult;

    private Boolean mReset;

    private CustomDialogListener customDialogListener = null;

    private DialogInterface.OnClickListener mNegaitiveListener;

    private String mComment = "";

    public interface CustomDialogListener {
        void onSaveEdit(CardResult cardResult);
    }

    public void setDialogListener(CustomDialogListener customDialogListener) {
        this.customDialogListener = customDialogListener;
    }


    public CardDialog(Context context, CardResult cardResult , boolean reset  ) {
        super(context);
        mContext = context;
        mCardResult = cardResult;
        mReset = reset;
    }

    public CardDialog(Context context, CardResult cardResult , boolean reset , String comment  ) {
        super(context);
        mContext = context;
        mCardResult = cardResult;
        mReset = reset;
        mComment = comment;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.card_dialog);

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


        Button buttonOk = findViewById(R.id.ok_btn);
        Button cancelBtn = findViewById(R.id.cancel_btn);
        Button textBtn = findViewById(R.id.text_btn);
        ImageView closeImg = findViewById(R.id.close_img);

        EditText nameEdit = findViewById(R.id.name_edit);
        EditText jobEdit = findViewById(R.id.job_edit);
        EditText orgNameEdit = findViewById(R.id.org_name_edit);
        EditText addressEdit = findViewById(R.id.address_edit);
        EditText phone1Edit = findViewById(R.id.phone1_edit);
        EditText phone2Edit = findViewById(R.id.phone2_edit);
        EditText mobileEdit = findViewById(R.id.mobile_edit);
        EditText faxEdit = findViewById(R.id.fax_edit);
        EditText email1Edit = findViewById(R.id.email1_edit);
        EditText email2Edit = findViewById(R.id.email2_edit);
        EditText memoEdit = findViewById(R.id.memo_edit);

        if (mCardResult != null) {
            nameEdit.setText(mCardResult.name);
            jobEdit.setText(mCardResult.job);
            orgNameEdit.setText(mCardResult.org_name);
            addressEdit.setText(mCardResult.address);
            phone1Edit.setText(mCardResult.phone1);
            phone2Edit.setText(mCardResult.phone2);
            mobileEdit.setText(mCardResult.mobile);
            faxEdit.setText(mCardResult.fax);
            email1Edit.setText(mCardResult.email1);
            email2Edit.setText(mCardResult.email2);
            memoEdit.setText(mCardResult.memo);
        }


        buttonOk.setOnClickListener(v -> {
            CardResult cardResult = new CardResult();
            cardResult.name = nameEdit.getText().toString();
            cardResult.job = jobEdit.getText().toString();
            cardResult.org_name = orgNameEdit.getText().toString();
            cardResult.address = addressEdit.getText().toString();
            cardResult.phone1 = phone1Edit.getText().toString();
            cardResult.phone2 = phone2Edit.getText().toString();
            cardResult.mobile = mobileEdit.getText().toString();
            cardResult.fax = faxEdit.getText().toString();
            cardResult.email1 = email1Edit.getText().toString();
            cardResult.email2 = email2Edit.getText().toString();
            cardResult.memo = memoEdit.getText().toString();
            customDialogListener.onSaveEdit(cardResult);
            dismiss();
        });
        closeImg.setOnClickListener(v -> {
            dismiss();
        });

        if(mReset) {
            cancelBtn.setText("삭제");
            cancelBtn.setOnClickListener(v -> {
                if (mNegaitiveListener != null)
                    mNegaitiveListener.onClick(CardDialog.this, v.getId());
                dismiss();
            });
        }else {
            cancelBtn.setText("취소");
            cancelBtn.setOnClickListener(v -> dismiss());
        }

        textBtn.setOnClickListener(v -> {
            String message = "";
            if(mComment.isEmpty()) {
                message = mContext.getString(R.string.camera_test21);
            }else {
                message = mComment;
            }
            AlertDialog.Builder ab = new AlertDialog.Builder(mContext);
            ab.setCancelable(false);
            ab.setMessage(message);
            ab.setTitle(mContext.getString(R.string.camera_test22));
            ab.setPositiveButton(mContext.getString(R.string.confirm), (dialog, which) -> {
                dialog.dismiss();
            });

            AlertDialog alert = ab.create();

            if (!alert.isShowing()) {
                alert.show();
            }

        });



    }

    public void setPositiveButton( DialogInterface.OnClickListener listener) {
        mNegaitiveListener = listener;
    }
}