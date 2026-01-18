package mms5.onepagebook.com.onlyonesms.crop

import android.net.Uri
import com.lyrebirdstudio.croppylib.main.CropRequest

object CropUtils {

    //    fun cropImage(context: Context, activity: AppCompatActivity , imageUri: Uri):
//            ActivityResultLauncher<CropImageContractOptions> {
//        val cropImage = activity.registerForActivityResult(CropImageContract()) { result ->
//            if (result.isSuccessful) {
//                // Use the returned uri.
//                val uriContent = result.uriContent
//                val uriFilePath = result.getUriFilePath(context) // optional usage
//            } else {
//                // An error occurred.
//                val exception = result.error
//            }
//
//        }
//
//        return cropImage
//    }
//
    fun setOption(uri: Uri): CropRequest {
        return CropRequest.Auto(sourceUri = uri, requestCode = 101 )
    }
}