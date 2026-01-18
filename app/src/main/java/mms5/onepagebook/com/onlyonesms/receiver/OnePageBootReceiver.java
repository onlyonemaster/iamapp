package mms5.onepagebook.com.onlyonesms.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import mms5.onepagebook.com.onlyonesms.service.CheckTaskService;
import mms5.onepagebook.com.onlyonesms.service.SMSDetectService;
import mms5.onepagebook.com.onlyonesms.service.SyncContactsService;

public class OnePageBootReceiver extends BroadcastReceiver {
    Context context;
    @Override
    public void onReceive(Context context, Intent intent) {
        String act = intent.getAction();
        this.context = context;
        if (Intent.ACTION_BOOT_COMPLETED.equals(act) ||
                Intent.ACTION_POWER_CONNECTED.equals(act)) {
            CheckTaskService.enqueue(context);
            SyncContactsService.enqueue(context);
            startSMSDetectService();
        }
    }

    // 기본앱제거, forground service로 구현 by pck
    private void startSMSDetectService() {
        Intent serviceIntent = new Intent(context, SMSDetectService.class);
//        startService(serviceIntent);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent);
        } else {
            context.startService(serviceIntent);
        }
    }
}
