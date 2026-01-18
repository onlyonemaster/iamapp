package mms5.onepagebook.com.onlyonesms;

import android.content.ContentProviderOperation;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;

import mms5.onepagebook.com.onlyonesms.api.ApiCallback;
import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.response.CardResult;
import mms5.onepagebook.com.onlyonesms.camera.KYCCamera;
import mms5.onepagebook.com.onlyonesms.dialog.CardDialog;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

public class CardInfoActivity extends AppCompatActivity {

    private PreferenceManager mPrefManager;

    private TextView recemra_text;
    private TextView save_text;
    private TextView iam_text;

    private TextView iam_text_home;

    private String mImageUrl = null;

    private String mCardSeq = null;
    private boolean mIsOpen = false;
    private ImageView mImageView;
    private Bitmap bm;

    TextRecognizer recognizer;
    InputImage image;

    private String comment = "";

    private CardResult cardResult;


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera_insert);
        mPrefManager = PreferenceManager.getInstance(getApplicationContext());

        mImageUrl = getIntent().getStringExtra("URL");
        mIsOpen = getIntent().getBooleanExtra("OPEN" , false);
        mCardSeq = getIntent().getStringExtra("CARD_SWQ");
        cardResult = (CardResult)getIntent().getSerializableExtra("data");

        recemra_text = findViewById(R.id.recemra_text);
        save_text = findViewById(R.id.save_text);
        iam_text = findViewById(R.id.iam_text);
        iam_text_home = findViewById(R.id.iam_text_home);
        mImageView= findViewById(R.id.pic_image);

        recognizer = TextRecognition.getClient(new KoreanTextRecognizerOptions.Builder().build());

        if(!mIsOpen) {
            save_text.setVisibility(View.GONE);
        } else {
            save_text.setVisibility(View.GONE);
        }

        recemra_text.setOnClickListener(view -> {
            if (!CardUploadActivity.isOpend) {
                KYCCamera.create(CardInfoActivity.this).openCamera(KYCCamera.TYPE_PANCARD_FRONT);
//                    Intent intent = new Intent(CardInfoActivity.this, CameraActivity.class);
//                    startActivity(intent);
            }
            finish();
        });

        save_text.setOnClickListener(view -> uploadImage(mPrefManager.getUseId() , "1", mImageUrl , comment));

        iam_text.setOnClickListener(view -> {
            OnlyOneApplication.mainCardInfo = true;
            finish();
        });
        iam_text_home.setOnClickListener(view -> {
            if(mCardSeq != null) {
//                OnlyOneApplication.mainCardEdit = true;
//                OnlyOneApplication.mainCardSeq = mCardSeq;
//                finish();

                if(cardResult != null) {
                    editCardDialog(cardResult,false);
                }

            }else {
                Toast.makeText(this , getString(R.string.camera_test15), Toast.LENGTH_SHORT).show();
            }

        });

        try {
            if(!mIsOpen) {
                setImage();
            } else {
                Glide.with(this).load(mImageUrl).into(mImageView);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    private void uploadImage(String uesrid, String userType , String filePath , String comment){

        File file = new File(filePath);
        RequestBody requestFile = RequestBody.create(MediaType.parse("multipart/form-data"), file);
        MultipartBody.Part body = MultipartBody.Part.createFormData("photo", file.getName(), requestFile);

        RequestBody idRequest = RequestBody.create(MediaType.parse("text/plain"), uesrid);
        RequestBody typeRequest = RequestBody.create(MediaType.parse("text/plain"), userType);
        RequestBody idxRequest = RequestBody.create(MediaType.parse("text/plain"), "1");
        RequestBody textComment = RequestBody.create(MediaType.parse("text/plain"), comment);

        RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                .getCardInsert(idRequest , typeRequest , idxRequest , textComment,  body)
                .enqueue(new ApiCallback<CardResult>() {

                    @Override
                    public void onSuccess(CardResult response) {
                        mCardSeq = response.seq;
                        save_text.setVisibility(View.GONE);
                        cardResult = response;
                        editCardDialog(response,true);
                    }

                    @Override
                    public void onFail(int error, String msg) {
                    }

                    @Override
                    public void onTokenError() {

                    }
                });
    }


    private void setImage() {

        try {
            FileInputStream fis=new FileInputStream(mImageUrl);
            bm = BitmapFactory.decodeStream(fis);
            mImageView.setImageBitmap(BitmapFactory.decodeFile(mImageUrl));
        } catch (Exception e) {
        }

        image = InputImage.fromBitmap(bm, 0);

        Task<Text> result =
                recognizer.process(image)
                        .addOnSuccessListener(visionText -> {
                            comment = visionText.getText();
                        })
                        .addOnFailureListener(
                                e -> {});
    }

    private void editCardDialog(CardResult cardResult , boolean first) {
        CardDialog cardDialog = new CardDialog(CardInfoActivity.this , cardResult , false , cardResult.comment);
        cardDialog.setCanceledOnTouchOutside(false);
        cardDialog.setCancelable(false);
        cardDialog.setDialogListener(item -> {

            RequestBody idRequest = RequestBody.create(MediaType.parse("text/plain"), mPrefManager.getUseId());
            RequestBody typeRequest = RequestBody.create(MediaType.parse("text/plain"), "4");
            RequestBody name = RequestBody.create(MediaType.parse("text/plain"), item.name);
            RequestBody job = RequestBody.create(MediaType.parse("text/plain"), item.job);
            RequestBody seq = RequestBody.create(MediaType.parse("text/plain"), cardResult.seq);
            RequestBody orgName = RequestBody.create(MediaType.parse("text/plain"), item.org_name);
            RequestBody address = RequestBody.create(MediaType.parse("text/plain"), item.address);
            RequestBody phone1 = RequestBody.create(MediaType.parse("text/plain"), item.phone1);
            RequestBody phone2 = RequestBody.create(MediaType.parse("text/plain"), item.phone2);
            RequestBody mobile = RequestBody.create(MediaType.parse("text/plain"), item.mobile);
            RequestBody fax = RequestBody.create(MediaType.parse("text/plain"), item.fax);
            RequestBody email1 = RequestBody.create(MediaType.parse("text/plain"), item.email1);
            RequestBody email2 = RequestBody.create(MediaType.parse("text/plain"), item.email2);
            RequestBody memo = RequestBody.create(MediaType.parse("text/plain"), item.memo);

            RetrofitManager.retrofit(getApplicationContext()).create(Client.class)
                    .setEditCard(idRequest , typeRequest  , name, seq, job , orgName , address , phone1 , phone2 , mobile , fax , email1 , email2 , memo)
                    .enqueue(new ApiCallback<CardResult>() {

                        @Override
                        public void onSuccess(CardResult response) {
                            if(first ) {
                                Toast.makeText(CardInfoActivity.this , getString(R.string.camera_test13), Toast.LENGTH_SHORT).show();
                            }else {
                                Toast.makeText(CardInfoActivity.this , getString(R.string.camera_test17), Toast.LENGTH_SHORT).show();
                            }
                            mCardSeq = response.seq;
                            save_text.setVisibility(View.GONE);
                            saveCard(response);
                        }

                        @Override
                        public void onFail(int error, String msg) {
                            Log.d("CHECK", "Fail"+ msg);
                        }

                        @Override
                        public void onTokenError() {

                        }
                    });

            cardDialog.dismiss();
        });

        cardDialog.show();
    }

    private void saveCard(CardResult cardResult) {

        String DisplayName = cardResult.name;
        String MobileNumber = cardResult.mobile;
        String HomeNumber = cardResult.phone1;
        String WorkNumber = cardResult.phone2;
        String address = cardResult.address;
        String memo = cardResult.memo;
        String emailID = cardResult.email1;
        String emailID1 = cardResult.email2;
        String company = cardResult.org_name;
        String jobTitle = cardResult.job;
        String fax = cardResult.fax;


        ArrayList<ContentProviderOperation> ops = new ArrayList<>();

        ops.add(ContentProviderOperation.newInsert(
                        ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build());

        //------------------------------------------------------ Names
        if (DisplayName != null && !DisplayName.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(
                            ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(
                            ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                            DisplayName).build());
        }

        //------------------------------------------------------ Mobile Number
        if (MobileNumber != null && !MobileNumber.isEmpty()) {
            ops.add(ContentProviderOperation.
                    newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, MobileNumber)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                            ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    .build());
        }

        //------------------------------------------------------ Home Numbers
        if (HomeNumber != null && !HomeNumber.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, HomeNumber)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                            ContactsContract.CommonDataKinds.Phone.TYPE_HOME)
                    .build());
        }

        //------------------------------------------------------ Work Numbers
        if (WorkNumber != null && !WorkNumber.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, WorkNumber)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                            ContactsContract.CommonDataKinds.Phone.TYPE_WORK)
                    .build());
        }

        //------------------------------------------------------ address
        if (address != null && !address.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredPostal.DATA, address).build());
        }

        //------------------------------------------------------ memo
        if (memo != null && !memo.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Note.NOTE, memo)
                    .build());
        }

        //------------------------------------------------------ Email
        if (emailID != null && !emailID.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Email.DATA, emailID)
                    .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
                    .build());
        }

        if (emailID1 != null && !emailID1.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 1)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Email.DATA, emailID1)
                    .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
                    .build());
        }

        if (fax != null && !fax.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 1)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, fax)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                            ContactsContract.CommonDataKinds.Phone.TYPE_FAX_WORK)
                    .build());
        }

        //------------------------------------------------------ Organization
        if (company != null && jobTitle != null && !company.equals("") && !jobTitle.equals("")) {
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Organization.COMPANY, company)
                    .withValue(ContactsContract.CommonDataKinds.Organization.TYPE, ContactsContract.CommonDataKinds.Organization.TYPE_WORK)
                    .withValue(ContactsContract.CommonDataKinds.Organization.TITLE, jobTitle)
                    .withValue(ContactsContract.CommonDataKinds.Organization.TYPE, ContactsContract.CommonDataKinds.Organization.TYPE_WORK)
                    .build());
        }

        // Asking the Contact provider to create a new contact
        try {
            getContentResolver().applyBatch(ContactsContract.AUTHORITY, ops);
        } catch (Exception e) {
            e.printStackTrace();
            Log.d("CHECK", "Fail" + e.getMessage());
        }
    }

    public void updateContact (String contactId, String newNumber) {

        //ASSERT: @contactId alreay has a work phone number
        ArrayList<ContentProviderOperation> ops = new ArrayList<>();
        String selectPhone = ContactsContract.Data.CONTACT_ID + "=? AND " + ContactsContract.Contacts.Data.MIMETYPE + "='"  +
                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE + "'" + " AND " + ContactsContract.CommonDataKinds.Phone.TYPE + "=?";
        String[] phoneArgs = new String[]{contactId, String.valueOf(ContactsContract.CommonDataKinds.Phone.TYPE_WORK)};


        ops.add(ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                .withSelection(selectPhone, phoneArgs)
                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, newNumber)
                .build());
        try {
            getContentResolver().applyBatch(ContactsContract.AUTHORITY, ops);
        } catch (Exception e) {
            e.printStackTrace();
            Log.d("CHECK", "Fail" + e.getMessage());
        }


    }

}
