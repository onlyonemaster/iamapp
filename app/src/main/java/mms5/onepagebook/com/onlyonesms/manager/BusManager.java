package mms5.onepagebook.com.onlyonesms.manager;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/**
 * Phase 5: Otto EventBus → LiveData 교체
 * 기존 BusManager API 호환성 유지
 */
public class BusManager {
    private static final BusManager instance = new BusManager();
    private final MutableLiveData<Object> eventLiveData = new MutableLiveData<>();

    private BusManager() {
        // No instances.
    }

    public static BusManager getInstance() {
        return instance;
    }

    /**
     * Phase 5: Otto의 post() 호환
     */
    public void post(Object event) {
        eventLiveData.postValue(event);
    }

    /**
     * Phase 5: Otto의 register() 호환 (no-op, observe 사용)
     */
    public void register(Object subscriber) {
        // LiveData는 observe로 등록하므로 여기서는 아무것도 하지 않음
    }

    /**
     * Phase 5: Otto의 unregister() 호환 (no-op, removeObserver 사용)
     */
    public void unregister(Object subscriber) {
        // LiveData는 자동으로 lifecycle 관리하므로 여기서는 아무것도 하지 않음
    }

    /**
     * Phase 5: LiveData 접근용
     */
    public LiveData<Object> getEventLiveData() {
        return eventLiveData;
    }
}
