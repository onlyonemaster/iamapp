package mms5.onepagebook.com.onlyonesms.service;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.util.Log;


import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;

import java.util.ArrayList;
import java.util.Calendar;

import mms5.onepagebook.com.onlyonesms.api.Client;
import mms5.onepagebook.com.onlyonesms.api.body.SyncContactBody;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.manager.PreferenceManager;
import mms5.onepagebook.com.onlyonesms.manager.RetrofitManager;
import mms5.onepagebook.com.onlyonesms.util.Utils;

public class SyncContactsService extends JobIntentService {
    private static final int JOB_ID = 87;
    private static final long MIN_ELAPSED_TIME = 8L * 60L * 60L * 1000L;
    private static final long DELAY = 300L * 60L * 1000L;

    private ArrayList<Long> mContactId = new ArrayList<>();
    private WorkingThread mWorker;
    private static boolean isJobAlreadyRunning = false;

    public static void enqueue(Context context) {
        enqueueWork(context, SyncContactsService.class, JOB_ID, new Intent());
    }

    public static boolean getRunning() {
        return isJobAlreadyRunning;
    }


    @Override
    public boolean onStopCurrentWork() {
        if (mWorker != null) {
            try {
                mWorker.stopWorking();
                mWorker = null;
            } catch (Exception ignored) {
            }
        }
        return true;
    }

    @Override
    protected void onHandleWork(@NonNull Intent intent) {
        if (mWorker != null) {
            try {
                mWorker.stopWorking();
                mWorker = null;
            } catch (Exception ignored) {
            }
        }
        isJobAlreadyRunning = true;
        mWorker = new WorkingThread();
        mWorker.start();
    }

    private void registerSyncContactsService() {
        SyncContactsService.enqueue(getApplicationContext());
    }

    class WorkingThread extends Thread {
        private boolean mIsRunning;

        WorkingThread() {
            mIsRunning = true;
        }

        void stopWorking() {
            mIsRunning = false;
        }

        @Override
        public void run() {
            if (mIsRunning) {
                long contactsUpdatedAt = PreferenceManager.getInstance(getApplicationContext()).getContactsUpdatedAt();
                long elapsedTime = Calendar.getInstance().getTimeInMillis() - contactsUpdatedAt;
                if ((contactsUpdatedAt == 0 || MIN_ELAPSED_TIME <= elapsedTime)) {
                    syncContacts();
                }

                try {
                    Thread.sleep(DELAY);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }

                if (mIsRunning) {
                    registerSyncContactsService();
                }
            }
        }

        // Phase 7: 주소록 증분 백업
        private void syncContacts() {
            PreferenceManager preferenceManager = PreferenceManager.getInstance(getApplicationContext());
            long lastSyncTime = preferenceManager.getContactsUpdatedAt();

            try {
                String phoneNumber = Utils.getPhoneNumber(getApplicationContext());
                String id = Utils.GetStringSharedPreference(getApplicationContext(), "ID");

                DefaultResult response;

                // 첫 동기화 또는 24시간 이상 경과 시 전체 동기화
                if (lastSyncTime == 0 || (System.currentTimeMillis() - lastSyncTime) > 24L * 60L * 60L * 1000L) {
                    Log.d("SyncContact", "전체 동기화 시작");
                    String contactsByGroup = getPhoneNumsbyGroups();

                    response = RetrofitManager.retrofit(getApplicationContext())
                            .create(Client.class)
                            .syncContacts(new SyncContactBody(phoneNumber, contactsByGroup, id, preferenceManager.getServerToken(), phoneNumber))
                            .execute()
                            .body();
                } else {
                    // 증분 동기화 (변경된 연락처만)
                    Log.d("SyncContact", "증분 동기화 시작 - 마지막 동기화: " + lastSyncTime);
                    String addedContacts = getAddedOrModifiedContacts(lastSyncTime);
                    String modifiedContacts = getAddedOrModifiedContacts(lastSyncTime); // 수정도 동일 로직
                    String deletedContacts = getDeletedContacts(lastSyncTime);

                    // 변경사항이 없으면 동기화 생략
                    if (addedContacts.equals("[]") && deletedContacts.equals("[]")) {
                        Log.d("SyncContact", "변경사항 없음 - 동기화 생략");
                        preferenceManager.setContactsUpdatedAt(System.currentTimeMillis());
                        return;
                    }

                    response = RetrofitManager.retrofit(getApplicationContext())
                            .create(Client.class)
                            .syncContacts(new SyncContactBody(phoneNumber, id, preferenceManager.getServerToken(), phoneNumber,
                                    addedContacts, modifiedContacts, deletedContacts))
                            .execute()
                            .body();
                }

                if (response != null) {
                    if (DefaultResult.RESULT_0.equals(response.result)) {
                        preferenceManager.setContactsUpdatedAt(System.currentTimeMillis());
                        Log.d("SyncContact", "동기화 성공");
                    } else {
                        Log.e("SyncContact", "동기화 실패: " + response.result);
                    }
                }
            } catch (Exception e) {
                Log.e("SyncContact", "동기화 오류", e);
            }
        }

        private String getPhoneNumsbyGroups() {
            StringBuilder contacts = new StringBuilder("[");
            mContactId.clear();
            Uri uri = ContactsContract.Groups.CONTENT_URI;
            final String[] GROUP_PROJECTION = new String[]{ContactsContract.Groups._ID, ContactsContract.Groups.TITLE};
            Cursor c = getContentResolver().query(uri, GROUP_PROJECTION, null, null, ContactsContract.Groups.TITLE);
            if (c != null) {
                while (c.moveToNext()) {

                    String id = c.getString(c.getColumnIndex(ContactsContract.Groups._ID));
                    String gTitle = (c.getString(c.getColumnIndex(ContactsContract.Groups.TITLE)));

                    if (gTitle.contains("Group:")) {
                        gTitle = gTitle.substring(gTitle.indexOf("Group:") + 6).trim();
                    } else if (gTitle.contains("Favorite_")) {
                        gTitle = "Favorites";
                    } else if (gTitle.contains("Starred in Android") || gTitle.contains("My Contacts")) {
                        //continue;
                        gTitle = "MyContacts";
                    }
                    contacts.append(getContactsByGroupId(gTitle, id));
                }

                c.close();
                contacts.append("{\"NO_GROUP\":" + getNoGroupContacts() + "}");

                contacts.append("]");
            }
            return contacts.toString();
        }


        private String getContactsByGroupId(String groupName, String groupId) {
            StringBuilder contacts = new StringBuilder();
            String[] cProjection = {
                    ContactsContract.Contacts.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.GroupMembership.CONTACT_ID
            };
            Cursor gc = getContentResolver().query(
                    ContactsContract.Data.CONTENT_URI,
                    cProjection,
                    ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID + "= ?" + " AND " +
                            ContactsContract.CommonDataKinds.GroupMembership.MIMETYPE + "='" +
                            ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE + "'",
                    new String[]{groupId}, null);
            if (gc != null && gc.moveToFirst()) {
                contacts.append("{\"" + groupName + "\":[");
                do {
                    String name = gc.getString(gc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                    long contactId = gc.getLong(gc.getColumnIndex(ContactsContract.CommonDataKinds.GroupMembership.CONTACT_ID));
                    mContactId.add(contactId);
                    Cursor cc = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                            ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=" + contactId,
                            null,
                            null);
                    if (cc != null) {
                        if (cc.moveToFirst()) {
                            String phoneNumber = "";
                            do {
                                phoneNumber = cc.getString(cc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER));
                                //MLog.i(groupName, name,  phoneNumber);
                                contacts.append("{\"" + name + "\":\"" + phoneNumber + "\"},");
                            } while (cc.moveToNext());

                        }
                        cc.close();
                    }
                } while (gc.moveToNext());
                gc.close();
                contacts.setLength(contacts.length() - 1);
                contacts.append("]},");
            }

            return contacts.toString();
        }

        private String getNoGroupContacts() {
            Uri uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;
            String[] projection = new String[]{
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
            };

            String[] selectionArgs = new String[]{};
            String sortOrder = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC";
            Cursor c = getContentResolver().query(uri, projection, null, selectionArgs, sortOrder);
            StringBuilder contacts = new StringBuilder("[");
            if (c != null) {
                if (c.moveToFirst()) {
                    do {
                        long contactID = c.getLong(0);
                        String number = c.getString(1).replace("-", "").replace("+82", "0").replace(" ", "");
                        String name = c.getString(2);
                        if (mContactId.contains(contactID)) {
                            continue;
                        }
                        contacts.append("{\"" + name + "\":\"" + number + "\"},");

                    } while (c.moveToNext());
                    contacts.setLength(contacts.length() - 1);
                }
                c.close();
            }
            contacts.append("]");
            return contacts.toString();
        }

        // Phase 7: 증분 백업 - 추가/수정된 연락처 조회
        private String getAddedOrModifiedContacts(long lastSyncTime) {
            StringBuilder contacts = new StringBuilder("[");
            Uri uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;
            String[] projection = new String[]{
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.CONTACT_LAST_UPDATED_TIMESTAMP
            };

            // 마지막 동기화 이후 변경된 연락처만 조회
            String selection = ContactsContract.CommonDataKinds.Phone.CONTACT_LAST_UPDATED_TIMESTAMP + " > ?";
            String[] selectionArgs = new String[]{String.valueOf(lastSyncTime)};
            String sortOrder = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC";

            Cursor cursor = null;
            try {
                cursor = getContentResolver().query(uri, projection, selection, selectionArgs, sortOrder);
                if (cursor != null && cursor.moveToFirst()) {
                    do {
                        long contactId = cursor.getLong(0);
                        String number = cursor.getString(1);
                        String name = cursor.getString(2);

                        if (number != null) {
                            number = number.replace("-", "").replace("+82", "0").replace(" ", "");
                            contacts.append("{\"id\":\"").append(contactId)
                                    .append("\",\"name\":\"").append(name)
                                    .append("\",\"number\":\"").append(number)
                                    .append("\"},");
                        }
                    } while (cursor.moveToNext());

                    if (contacts.length() > 1 && contacts.charAt(contacts.length() - 1) == ',') {
                        contacts.setLength(contacts.length() - 1);
                    }
                }
            } catch (Exception e) {
                Log.e("SyncContact", "추가/수정 연락처 조회 오류", e);
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }

            contacts.append("]");
            Log.d("SyncContact", "추가/수정된 연락처 수: " + (contacts.toString().split("\\{").length - 1));
            return contacts.toString();
        }

        // Phase 7: 증분 백업 - 삭제된 연락처 조회
        private String getDeletedContacts(long lastSyncTime) {
            StringBuilder deletedContacts = new StringBuilder("[");
            Uri uri = ContactsContract.DeletedContacts.CONTENT_URI;
            String[] projection = new String[]{
                    ContactsContract.DeletedContacts.CONTACT_ID,
                    ContactsContract.DeletedContacts.CONTACT_DELETED_TIMESTAMP
            };

            // 마지막 동기화 이후 삭제된 연락처만 조회
            String selection = ContactsContract.DeletedContacts.CONTACT_DELETED_TIMESTAMP + " > ?";
            String[] selectionArgs = new String[]{String.valueOf(lastSyncTime)};

            Cursor cursor = null;
            try {
                cursor = getContentResolver().query(uri, projection, selection, selectionArgs, null);
                if (cursor != null && cursor.moveToFirst()) {
                    do {
                        long contactId = cursor.getLong(0);
                        deletedContacts.append("{\"id\":\"").append(contactId).append("\"},");
                    } while (cursor.moveToNext());

                    if (deletedContacts.length() > 1 && deletedContacts.charAt(deletedContacts.length() - 1) == ',') {
                        deletedContacts.setLength(deletedContacts.length() - 1);
                    }
                }
            } catch (Exception e) {
                Log.e("SyncContact", "삭제된 연락처 조회 오류", e);
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }

            deletedContacts.append("]");
            Log.d("SyncContact", "삭제된 연락처 수: " + (deletedContacts.toString().split("\\{").length - 1));
            return deletedContacts.toString();
        }
    }
}
