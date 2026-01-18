package mms5.onepagebook.com.onlyonesms.api;

import androidx.room.Update;

import mms5.onepagebook.com.onlyonesms.api.body.AppLogInBody;
import mms5.onepagebook.com.onlyonesms.api.body.CBMSendBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackCheckBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackDeleteBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallBackDenyBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallSaveBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallTypeGetBody;
import mms5.onepagebook.com.onlyonesms.api.body.CallTypeSetBody;
import mms5.onepagebook.com.onlyonesms.api.body.CardGetBody;
import mms5.onepagebook.com.onlyonesms.api.body.CardGetInsertBody;
import mms5.onepagebook.com.onlyonesms.api.body.CheckTaskBody;
import mms5.onepagebook.com.onlyonesms.api.body.GettingStatisticsBody;
import mms5.onepagebook.com.onlyonesms.api.body.GettingTaskBody;
import mms5.onepagebook.com.onlyonesms.api.body.LogoutBody;
import mms5.onepagebook.com.onlyonesms.api.body.ReportSendingResultBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingChangedNumberBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingStatusBody;
import mms5.onepagebook.com.onlyonesms.api.body.SendingStatusBodyEnd;
import mms5.onepagebook.com.onlyonesms.api.body.ServiceListBody;
import mms5.onepagebook.com.onlyonesms.api.body.ShortCardResult;
import mms5.onepagebook.com.onlyonesms.api.body.SignInBody;
import mms5.onepagebook.com.onlyonesms.api.body.SyncContactBody;
import mms5.onepagebook.com.onlyonesms.api.body.WebLoginBody;
import mms5.onepagebook.com.onlyonesms.api.body.WebLoginCheckBody;
import mms5.onepagebook.com.onlyonesms.api.response.AppVersionResult;
import mms5.onepagebook.com.onlyonesms.api.response.CallResult;
import mms5.onepagebook.com.onlyonesms.api.response.CallTypeResult;
import mms5.onepagebook.com.onlyonesms.api.response.CardResult;
import mms5.onepagebook.com.onlyonesms.api.response.DefaultResult;
import mms5.onepagebook.com.onlyonesms.api.response.LoginResult;
import mms5.onepagebook.com.onlyonesms.api.response.SampleMessageResult;
import mms5.onepagebook.com.onlyonesms.model.ServiceList;
import mms5.onepagebook.com.onlyonesms.model.Statistics;
import mms5.onepagebook.com.onlyonesms.model.Task;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.FieldMap;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Query;

public interface Client {

    String folder = "mms";

    @FormUrlEncoded
    @POST("/omm/app_login.php")
    Call<DefaultResult> signIn(@FieldMap SignInBody body);

    @FormUrlEncoded
    @POST("/omm/web_login_check.php")
    Call<LoginResult> webLoginCheck(@FieldMap WebLoginCheckBody body);

    @FormUrlEncoded
    @POST("/omm/app_user_business_card_get.php")
    Call<CardResult> getCard(@FieldMap CardGetBody body);

    @FormUrlEncoded
    @POST("/omm/app_log.php")
    Call<DefaultResult> setLog(@FieldMap AppLogInBody body);

    @Multipart
    @POST("/omm/app_user_business_card_get.php")
    Call<CardResult> getCardInsert(@Part("id") RequestBody id,
                                   @Part("useType") RequestBody useType,
                                   @Part("idx") RequestBody idx,
                                   @Part("comment") RequestBody comment,
                                   @Part MultipartBody.Part uploaded_file);


    @Multipart
    @POST("/omm/app_user_business_card_get.php")
    Call<CardResult> setEditCard(@Part("id") RequestBody id,
                                 @Part("useType") RequestBody useType,
                                 @Part("card_name") RequestBody card_name,
                                 @Part("card_seq") RequestBody card_seq,
                                 @Part("card_job") RequestBody card_job,
                                 @Part("card_org_name") RequestBody card_org_name,
                                 @Part("card_address") RequestBody card_address,
                                 @Part("card_phone1") RequestBody card_phone1,
                                 @Part("card_phone2") RequestBody card_phone2,
                                 @Part("card_mobile") RequestBody card_mobile,
                                 @Part("card_fax") RequestBody card_fax,
                                 @Part("card_email1") RequestBody card_email1,
                                 @Part("card_email2") RequestBody card_email2,
                                 @Part("card_memo") RequestBody card_memo);


    @Multipart
    @POST("/omm/app_user_business_card_get.php")
    Call<CardResult> deleteCard(@Part("id") RequestBody id,
                                @Part("card_seq") RequestBody card_seq);


    @POST("/omm/app_version.php")
    Call<AppVersionResult> getAppVersion();

    @FormUrlEncoded
    @POST("/omm/app_login_web.php")
    Call<DefaultResult> appWebLoginCheck(@FieldMap WebLoginBody body);

    @FormUrlEncoded
    @POST("/omm/logout.php")
    Call<DefaultResult> appLogout(@FieldMap LogoutBody body);


    @FormUrlEncoded
    @POST("/omm/app_login_id.php")
    Call<DefaultResult> signInWithoutPw(@FieldMap SignInBody body);


    //mem_token, id, pw 추가

    @FormUrlEncoded
    @POST("/" + folder + "/get_statistics.php")
    Call<Statistics> getStatistics(@FieldMap GettingStatisticsBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/check_task.php")
    Call<DefaultResult> checkTasks(@FieldMap CheckTaskBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/get_task.php")
    Call<Task> getTasks(@FieldMap GettingTaskBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/send_complete_num.php")
    Call<DefaultResult> reportSendingResult(@FieldMap ReportSendingResultBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/receive_status.php")
    Call<DefaultResult> sendSendingStatus(@FieldMap SendingStatusBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/service_list.php")
    Call<ServiceList> serviceList(@FieldMap ServiceListBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/receive_status_end.php")
    Call<DefaultResult> sendSendingStatusEnd(@FieldMap SendingStatusBodyEnd body);


    // mem_token만 추가
    @FormUrlEncoded

    @POST("/" + folder + "/get_callback_deny.php")
    Call<DefaultResult> getCallbackDeny(@FieldMap CallBackDenyBody body);

    @GET("/" + folder + "/get_callback.php")
    Call<SampleMessageResult> getSampleMessage(@Query("userid") String userId, @Query("mem_token") String token, @Query("phone_num") String phone_num);

    @FormUrlEncoded
    @POST("/" + folder + "/get_callback.php")
    Call<CallTypeResult> getCallType(@FieldMap CallTypeGetBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/get_callback.php")
    Call<CallTypeResult> setCallType(@FieldMap CallTypeSetBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/receive_sms.php")
    Call<DefaultResult> sendChangedNumber(@FieldMap SendingChangedNumberBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/send_callback.php")
    Call<DefaultResult> saveCBMLog(@FieldMap CBMSendBody body);

    @FormUrlEncoded
    @POST("/" + folder + "/set_callback.php")
    Call<DefaultResult> setSampleMessageSelect(@FieldMap CallSaveBody body);

    @Multipart
    @POST("/" + folder + "/set_callback.php")
    Call<CallResult> setSaveCallback(@Part("userid") RequestBody userid,
                                     @Part("msg_title") RequestBody msg_title,
                                     @Part("msg_content") RequestBody msg_content,
                                     @Part("mem_token") RequestBody token,
                                     @Part("phone_num") RequestBody phone_num,
                                     @Part MultipartBody.Part msg_img);

    @Multipart
    @POST("/" + folder + "/set_callback.php")
    Call<CallResult> setSaveCallbackNo(@Part("userid") RequestBody userid,
                                       @Part("msg_title") RequestBody msg_title,
                                       @Part("msg_content") RequestBody msg_content,
                                       @Part("mem_token") RequestBody token,
                                       @Part("phone_num") RequestBody phone_num);

    /*
    select_check_box = Y 고정
    check_box_type 전화1 문자 2
    check_box_val 선택 1 해지 0
     */
    @FormUrlEncoded
    @POST("/" + folder + "/set_callback.php")
    Call<DefaultResult> setCallBackCheck(@FieldMap CallBackCheckBody callBackCheckBody);

    /*
    update_msg = Y 고정
     */
    @Multipart
    @POST("/" + folder + "/set_callback.php")
    Call<CallResult> setCallEdit(@Part("update_msg") RequestBody update_msg,
                                 @Part("userid") RequestBody userid,
                                 @Part("callback_idx") RequestBody callback_idx,
                                 @Part("msg_title") RequestBody msg_title,
                                 @Part("msg_content") RequestBody msg_content,
                                 @Part("mem_token") RequestBody token,
                                 @Part("phone_num") RequestBody phone_num,
                                 @Part MultipartBody.Part msg_img);

    @Multipart
    @POST("/" + folder + "/set_callback.php")
    Call<CallResult> setCallEditNo(@Part("update_msg") RequestBody update_msg,
                                   @Part("userid") RequestBody userid,
                                   @Part("callback_idx") RequestBody callback_idx,
                                   @Part("msg_title") RequestBody msg_title,
                                   @Part("msg_content") RequestBody msg_content,
                                   @Part("mem_token") RequestBody token,
                                   @Part("phone_num") RequestBody phone_num);


    /*
    delete_msg = Y 고정
     */
    @FormUrlEncoded
    @POST("/" + folder + "/set_callback.php")
    Call<DefaultResult> setCallBackDelete(@FieldMap CallBackDeleteBody callBackDeleteBody);

    @FormUrlEncoded
    @POST("/" + folder + "/sync_address.php")
    Call<DefaultResult> syncContacts(@FieldMap SyncContactBody body);

    @GET("/" + folder + "/get_card_short.php")
    Call<ShortCardResult> getCardShort(@Query("userid") String userId, @Query("mem_token") String token);

}