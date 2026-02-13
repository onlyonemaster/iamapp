package mms5.onepagebook.com.onlyonesms.manager;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;

import io.realm.Realm;
import io.realm.RealmConfiguration;
import io.realm.RealmResults;
import mms5.onepagebook.com.onlyonesms.MainActivity;
import mms5.onepagebook.com.onlyonesms.model.LogData;
import mms5.onepagebook.com.onlyonesms.model.MessageLogData;
import mms5.onepagebook.com.onlyonesms.model.ReceiverInfo;
import mms5.onepagebook.com.onlyonesms.model.Reservation;
import mms5.onepagebook.com.onlyonesms.model.Task;

public class RealmManager {
    private static final String TAG = "RealmManager";

    public static void init(Context context) {
        /*File filesDir = context.getFilesDir();
        Log.d("RealmManager", filesDir.getAbsolutePath());*/
        Realm.init(context);
        RealmConfiguration config = new RealmConfiguration.Builder()
                .name("onlyonesms.realm")
                .schemaVersion(1)
                // 마이그레이션 추가 (데이터 보존)
                .migration((realm, oldVersion, newVersion) -> {
                    Log.d(TAG, "Migrating from " + oldVersion + " to " + newVersion);
                    // 향후 스키마 변경 시 여기에 마이그레이션 로직 추가
                })
                // UI Thread 쓰기 금지 (ANR 방지)
                .allowWritesOnUiThread(false)
                .build();
        Realm.setDefaultConfiguration(config);
    }

    public static void writeMessageLog(final String log) {
        Realm realm = null;
        try {
            realm = Realm.getDefaultInstance();
            realm.executeTransactionAsync(new Realm.Transaction() {
                @Override
                public void execute(Realm realm) {
                    MessageLogData messageLogData = realm.createObject(MessageLogData.class);
                    messageLogData.setLog(log);
                    messageLogData.setTime(Calendar.getInstance().getTimeInMillis());
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "writeMessageLog error", e);
        } finally {
            if (realm != null && !realm.isClosed()) {
                realm.close();
            }
        }
    }

    public static String loadMessageLogs(Realm realm) {
        String logs = "";
        RealmResults<MessageLogData> result = realm.where(MessageLogData.class).findAll();
        for (int i = 0; i < result.size(); i++) {
            if(logs.isEmpty()) {
                logs = result.get(i).getFormattedTime() + "    " + result.get(i).getLog() ;
            }else {
                String log = result.get(i).getFormattedTime() + "    " + result.get(i).getLog() ;
                logs = logs + "\n\n"+ log;
            }
        }
        return logs;
    }

    public static void deleteMessageLogs(Realm realm) {
        try {
            realm.executeTransaction(new Realm.Transaction() {
                @Override
                public void execute(Realm realm) {
                    realm.delete(MessageLogData.class);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "deleteMessageLogs error", e);
            throw e;
        }
    }

    public static void writeLog(final String log) {
        if (MainActivity.HAS_TO_SHOW_LOGS) {
            Log.e("Pumpkin", log);
            Realm realm = null;
            try {
                realm = Realm.getDefaultInstance();
                realm.executeTransactionAsync(new Realm.Transaction() {
                    @Override
                    public void execute(Realm realm) {
                        LogData logData = realm.createObject(LogData.class);
                        logData.setLog(log);
                        logData.setTime(Calendar.getInstance().getTimeInMillis());
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "writeLog error", e);
            } finally {
                if (realm != null && !realm.isClosed()) {
                    realm.close();
                }
            }
        }
    }

    public static ArrayList<String> loadLogs(Realm realm) {
        ArrayList<String> logs = new ArrayList<>();
        RealmResults<LogData> result = realm.where(LogData.class).findAll();
        for (int i = 0; i < result.size(); i++) {
            String log = result.get(i).getFormattedTime() + "    " + result.get(i).getLog() + "\n\n";
            logs.add(log);
        }
        return logs;
    }

    public static void deleteLogs(Realm realm) {
        try {
            realm.executeTransaction(new Realm.Transaction() {
                @Override
                public void execute(Realm realm) {
                    realm.delete(LogData.class);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "deleteLogs error", e);
            throw e;
        }
    }

    public static void addReservations(Realm realm, Task task) {
        String reqId = task.reqid;
        int closeTime = task.closeTime();
        ArrayList<ReceiverInfo> receiverInfoList = task.getReceiverInfoList();

        // 트랜잭션을 반복문 밖으로 이동 (성능 개선)
        realm.beginTransaction();
        try {
            for (int i = 0; i < receiverInfoList.size(); i++) {
                ReceiverInfo receiverInfo = receiverInfoList.get(i);
                String title = task.formattedTitle(receiverInfo.rep);
                String body = task.formattedBody(receiverInfo.rep, receiverInfo.bnc);
                String resultBody = task.formattedEmailBody(receiverInfo.rep1, body);
                long delay = task.calculateDelayInMilli(i + 1);

                Reservation reservation = new Reservation();
                reservation.setIdx(task.getIdx());
                reservation.setReqid(reqId);
                reservation.setDelay(delay);
                reservation.setExpiredTime(closeTime);
                reservation.setPhoneNumber(receiverInfo.num);
                reservation.setTitle(title);
                reservation.setBody(resultBody);
                reservation.setSent(false);

                realm.copyToRealm(reservation);
            }
            realm.commitTransaction();
        } catch (Exception e) {
            if (realm.isInTransaction()) {
                realm.cancelTransaction();
            }
            Log.e(TAG, "addReservations error", e);
            throw e;
        }
    }

    public static RealmResults<Reservation> loadReservations(Realm realm) {
        return realm.where(Reservation.class).findAll();
    }

    public static void updateReservationState(Realm realm, Reservation reservation, boolean sent) {
        realm.beginTransaction();
        try {
            reservation.setSent(sent);
            realm.commitTransaction();
        } catch (Exception e) {
            if (realm.isInTransaction()) {
                realm.cancelTransaction();
            }
            Log.e(TAG, "updateReservationState error", e);
            throw e;
        }
    }

    public static RealmResults<Reservation> loadNotSentReservations(Realm realm) {
        return realm.where(Reservation.class).equalTo("isSent", false).findAll();
    }

    public static RealmResults<Reservation> loadNotSentReservations(Realm realm, String reqId) {
        return realm.where(Reservation.class)
                .equalTo("reqid", reqId)
                .equalTo("isSent", false)
                .findAll();
    }

    public static void deleteReservations(Realm realm) {
        realm.beginTransaction();
        try {
            realm.where(Reservation.class).findAll().deleteAllFromRealm();
            realm.commitTransaction();
        } catch (Exception e) {
            if (realm.isInTransaction()) {
                realm.cancelTransaction();
            }
            Log.e(TAG, "deleteReservations error", e);
            throw e;
        }
    }
}
