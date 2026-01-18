package mms5.onepagebook.com.onlyonesms.camera

import android.app.Activity
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

object FoldStatus {

    suspend fun isFolded(activity: Activity): Boolean {
        val windowInfoTracker = WindowInfoTracker.getOrCreate(activity)
        val layoutInfo = withContext(Dispatchers.IO) {
            windowInfoTracker.windowLayoutInfo(activity).firstOrNull()
        }

        // 상태를 체크
        layoutInfo?.displayFeatures?.forEach { feature ->
            if (feature is FoldingFeature) {
                // 폴드 상태의 정확한 비교
                return@forEach when (feature.state) {
                    FoldingFeature.State.HALF_OPENED -> {
                        // 상태가 HALF_OPENED일 때 폴드 상태로 판단
                        return@isFolded true
                    }
                    else -> {
                        // 그 외 상태는 펼쳐진 상태로 처리
                        return@isFolded false
                    }
                }
            }
        }
        return false // 상태를 체크한 결과가 없다면 펼쳐진 상태로 처리
    }
}