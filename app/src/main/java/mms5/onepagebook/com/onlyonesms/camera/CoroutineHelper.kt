package mms5.onepagebook.com.onlyonesms.camera

import android.app.Activity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object CoroutineHelper {
    fun checkFoldState(activity: Activity, callback: (Boolean) -> Unit) {
        // 코루틴을 사용하여 비동기적으로 폴드 상태 확인
        CoroutineScope(Dispatchers.Main).launch {
            val isFolded = FoldStatus.isFolded(activity)
            callback(isFolded) // 결과를 콜백으로 반환
        }
    }
}