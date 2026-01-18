package mms5.onepagebook.com.onlyonesms;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

import io.realm.Realm;
import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.AppLogInBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RealmManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class LogActivity extends AppCompatActivity {
    private TextView mTextLogs;
    private View mBtnDelete;
    private View mAnalysisLayout;
    private View mLogLayout;
    private TextView mTextStatus;
    private TextView mLogDesc5;
    private String mLogs;
    private View mBtnAnalysis;

    private TextView log_text1;
    private String mMessageLogs;
    private PreferenceManager mPrefManager;


    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Edge-to-Edge 지원을 위해 statusBarColor 설정 제거 (Android 15+ deprecated)
        mPrefManager = PreferenceManager.getInstance(getApplicationContext());

        setContentView(R.layout.activity_log);

        mTextLogs = findViewById(R.id.text_logs);
        mBtnDelete = findViewById(R.id.btn_delete);
        mAnalysisLayout = findViewById(R.id.analysis_layout);
        mLogLayout = findViewById(R.id.log_layout);
        mBtnAnalysis = findViewById(R.id.btn_analysis);
        mLogDesc5 = findViewById(R.id.log_desc5);
        log_text1 = findViewById(R.id.log_text1);
        log_text1.setText(Html.fromHtml(getString(R.string.log_desc3)));
        mLogDesc5.setText(Html.fromHtml(getString(R.string.log_desc5)));
        mBtnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                new DeleteTask().execute();
            }
        });

        mBtnAnalysis.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://pf.kakao.com/_jVafC/chat"));
                startActivity(intent);
//                mLogLayout.setVisibility(View.GONE);
//                mAnalysisLayout.setVisibility(View.VISIBLE);
            }
        });
        mTextStatus = findViewById(R.id.log_status);
        mTextStatus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAgree();
            }
        });

        if (MainActivity.HAS_TO_SHOW_LOGS) {
            mTextStatus.setText(getString(R.string.log_on));
        } else {
            mTextStatus.setText(getString(R.string.log_off));
        }

        new LoadTask().execute();
        new LoadMessageTask().execute();


        findViewById(R.id.btn_send_to_mail).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                /*mTextLogs.setText(mLogs);
                mTextLogs.setHeight(1000);*/
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.setData(Uri.parse("mailto:"));
                intent.setType("text/plain");
                intent.putExtra(Intent.EXTRA_SUBJECT, "[onlyonesms] Logs");
                // String data = mTextLogs.getText().toString();
                intent.putExtra(Intent.EXTRA_TEXT, mLogs);
                try {
                    startActivity(Intent.createChooser(intent, "Send email using..."));
                } catch (android.content.ActivityNotFoundException ex) {
                    Toast.makeText(LogActivity.this, "There are no email clients installed.", Toast.LENGTH_SHORT).show();
                }
            }
        });
        findViewById(R.id.btn_send_to_app_check).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if(mMessageLogs.isEmpty()) {
                    Toast.makeText(getApplicationContext(), "전송할 로그가 없습니다.", Toast.LENGTH_SHORT).show();
                }else {
                    final String phoneNumber = Utils.getPhoneNumber(LogActivity.this);
                    RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                            .setLog(new AppLogInBody(mPrefManager.getUseId(), mMessageLogs, phoneNumber))
                            .enqueue(new ApiCallback<DefaultResult>() {
                                @Override
                                public void onSuccess(DefaultResult response) {
                                    Toast.makeText(getApplicationContext(), "로그 전송이 완료되었습니다.", Toast.LENGTH_SHORT).show();
                                    new RemoveMessageTask().execute();
                                }

                                @Override
                                public void onFail(int error, String msg) {
                                    Toast.makeText(getApplicationContext(), "로그 전송이 완료이 실패되었습니다.", Toast.LENGTH_SHORT).show();
                                }

                                @Override
                                public void onTokenError() {
                                }
                            });
                }

            }
        });

        findViewById(R.id.iv_title).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LogActivity.this, HomeActivity.class));
                finishAffinity();
            }
        });

        // showAgree();
    }

    private class LoadTask extends AsyncTask<Void, Void, String> {
        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mBtnDelete.setVisibility(View.GONE);
        }

        @Override
        protected String doInBackground(Void... voids) {
            ArrayList<String> temp = RealmManager.loadLogs(Realm.getDefaultInstance());
            String logs = "";
            if (temp.size() > 0) {
                logs = temp.toString();
                logs = logs.replace(",", "");
            }
            return logs;
        }

        @Override
        protected void onPostExecute(String logs) {
            super.onPostExecute(logs);
            /*if(logs != "") {
                mTextLogs.setText(logs);
            }*/
            mLogs = logs;
            mBtnDelete.setVisibility(View.VISIBLE);
        }
    }

    private class LoadMessageTask extends AsyncTask<Void, Void, String> {
        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mBtnDelete.setVisibility(View.GONE);
        }

        @Override
        protected String doInBackground(Void... voids) {
            String temp = RealmManager.loadMessageLogs(Realm.getDefaultInstance());
            return temp;
        }

        @Override
        protected void onPostExecute(String logs) {
            super.onPostExecute(logs);
            /*if(logs != "") {
                mTextLogs.setText(logs);
            }*/
            mMessageLogs = logs;
        }
    }

    private class RemoveMessageTask extends AsyncTask<Void, Void, String> {
        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mBtnDelete.setVisibility(View.GONE);
        }

        @Override
        protected String doInBackground(Void... voids) {
            return "";
        }

        @Override
        protected void onPostExecute(String logs) {
            super.onPostExecute(logs);
            /*if(logs != "") {
                mTextLogs.setText(logs);
            }*/
            mMessageLogs = "";
            RealmManager.deleteMessageLogs(Realm.getDefaultInstance());
        }
    }


    private class DeleteTask extends AsyncTask<Void, Void, Void> {
        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mBtnDelete.setEnabled(false);
        }

        @Override
        protected Void doInBackground(Void... voids) {
            RealmManager.deleteLogs(Realm.getDefaultInstance());
            return null;
        }

        @Override
        protected void onPostExecute(Void logs) {
            super.onPostExecute(logs);
            // mTextLogs.setText("");
            mBtnDelete.setEnabled(true);
        }
    }

    private void showAgree() {
        AlertDialog.Builder ab = new AlertDialog.Builder(this);
        ab.setTitle(getString(R.string.log_title));
        ab.setMessage(getString(R.string.log_guide));
        MainActivity.HAS_TO_SHOW_LOGS = true;
        /*ab.setPositiveButton(getString(R.string.log_on), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                MainActivity.HAS_TO_SHOW_LOGS = true;
                mTextStatus.setText(getString(R.string.log_on));
            }
        });
        ab.setNegativeButton(getString(R.string.log_off), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                MainActivity.HAS_TO_SHOW_LOGS = false;
                mTextStatus.setText(getString(R.string.log_off));
            }
        });*/
        ab.show();
    }
}
