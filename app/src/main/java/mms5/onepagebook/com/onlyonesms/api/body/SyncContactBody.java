package mms5.onepagebook.com.onlyonesms.api.body;

import java.util.HashMap;

public class SyncContactBody extends HashMap<String, String> {

  // 전체 동기화 (기존 방식)
  public SyncContactBody(String phoneNumber, String contacts, String memid, String token , String phone_num) {
    put("mem_id", memid);
    put("id", phoneNumber);
    put("address", contacts);
    put("mem_token", token);
    put("phone_num", phone_num);
    put("sync_type", "full"); // 전체 동기화
  }

  // 증분 동기화 (Phase 7: 주소록 증분 백업)
  public SyncContactBody(String phoneNumber, String memid, String token, String phone_num,
                         String addedContacts, String modifiedContacts, String deletedContacts) {
    put("mem_id", memid);
    put("id", phoneNumber);
    put("mem_token", token);
    put("phone_num", phone_num);
    put("sync_type", "incremental"); // 증분 동기화
    put("added", addedContacts);       // 추가된 연락처
    put("modified", modifiedContacts); // 수정된 연락처
    put("deleted", deletedContacts);   // 삭제된 연락처
  }
}