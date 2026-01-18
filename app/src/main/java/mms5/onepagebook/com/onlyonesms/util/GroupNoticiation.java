package mms5.onepagebook.com.onlyonesms.util;

import android.content.Context;
import android.os.Build;

import androidx.annotation.RequiresApi;
import androidx.core.app.NotificationCompat;

import mms5.onepagebook.com.onlyonesms.R;

public class GroupNoticiation {

    public GroupNoticiation() {
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    public NotificationCompat.Builder groupNoticiation(Context context, String channelId) {

        return new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(context.getString(R.string.app_name))
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setGroup("ONlY_ONE_SMS")
                .setGroupSummary(true);

    }

    public NotificationCompat.Builder groupNoticiation(Context context) {

        return new NotificationCompat.Builder(context)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(context.getString(R.string.app_name))
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setGroup("ONlY_ONE_SMS")
                .setGroupSummary(true);

    }
}
