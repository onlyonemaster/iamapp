package mms5.onepagebook.com.onlyonesms.service

import android.net.Uri
import android.os.Build
import android.telecom.Call
import android.telecom.CallRedirectionService
import android.telecom.CallScreeningService
import android.telecom.PhoneAccountHandle
import android.util.Log
import androidx.annotation.RequiresApi


@RequiresApi(Build.VERSION_CODES.Q)
class MyCallRedirectionService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        Log.d("CHECK", "여기안타냐??ㅡㅡ${callDetails.callCapabilities}")
    }
}