package mms5.onepagebook.com.onlyonesms

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatEditText
import androidx.appcompat.widget.AppCompatTextView
import mms5.onepagebook.com.onlyonesms.db.CallListConfigurationVo
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBCallHelperDao

class SpamAddActivity : AppCompatActivity() {

    private val btnGo: AppCompatTextView by lazy { findViewById(R.id.btn_go) }
    private val number: AppCompatEditText by lazy { findViewById(R.id.ev_number) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_spam_add)


        findViewById<View>(R.id.iv_home).setOnClickListener {
            finish()
        }

        btnGo.setOnClickListener {
            if(number.length() <=0) {
                Toast.makeText(this , "전화번호를 입력해주세요." , Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val sQLiteDBHelperDao = SQLiteDBCallHelperDao(this)
            val data = sQLiteDBHelperDao.getConfiguration(number.text.toString())

            if(data == null) {
                sQLiteDBHelperDao.addConfiguration(CallListConfigurationVo(number.text.toString(), number.text.toString()))
                Toast.makeText(this , "등록되었습니다." , Toast.LENGTH_SHORT).show()
                finish()
            }else {
                Toast.makeText(this , "이미 등록된 전화번호입니다." , Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

        }
    }
}