package mms5.onepagebook.com.onlyonesms

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import mms5.onepagebook.com.onlyonesms.common.Constants
import mms5.onepagebook.com.onlyonesms.db.CallListConfigurationVo
import mms5.onepagebook.com.onlyonesms.db.SQLiteDBCallHelperDao
import mms5.onepagebook.com.onlyonesms.util.Utils

class SpamActivity : AppCompatActivity() {

    private val recyclerView: RecyclerView by lazy { findViewById(R.id.recycler_view) }
    private val emptyTv: TextView by lazy { findViewById(R.id.empty_tv) }
    private val gridLayoutManager: GridLayoutManager by lazy { GridLayoutManager(this, 1) }
    private var mRecyclerAdapter: RecyclerAdapter? = null


    private val mSQLiteDBHelperDao: SQLiteDBCallHelperDao by lazy { SQLiteDBCallHelperDao(this) }

    private val radioGroup: RadioGroup by lazy { findViewById(R.id.radio_group) }
    private val rb1: RadioButton by lazy { findViewById(R.id.rb_1) }
    private val rb2: RadioButton by lazy { findViewById(R.id.rb_2) }

    private var mArrayList: ArrayList<Any> = ArrayList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_spam_list)

        recyclerView.isNestedScrollingEnabled = false
        mRecyclerAdapter = RecyclerAdapter(mArrayList)
        recyclerView.adapter = mRecyclerAdapter

        recyclerView.setHasFixedSize(true)
        recyclerView.layoutManager = gridLayoutManager
        recyclerView.itemAnimator = DefaultItemAnimator()

        if (Utils.GetBooleanSharedCallPreference(this, Constants.PREF_SPAM)) {
            rb1.isChecked = true
        } else {
            rb2.isChecked = true
        }

        findViewById<View>(R.id.iv_home).setOnClickListener {
            finish()
        }

        findViewById<View>(R.id.iv_menu).setOnClickListener {
            val intent = Intent(this , SpamAddActivity::class.java )
            startActivity(intent)
        }

        radioGroup.setOnCheckedChangeListener { radioGroup, i ->
            if (i == R.id.rb_1) {
                Utils.PutSharedPreference(
                    this@SpamActivity,
                    Constants.PREF_SPAM,
                    true
                )
            } else if (i == R.id.rb_2) {
                Utils.PutSharedPreference(
                    this@SpamActivity,
                    Constants.PREF_SPAM,
                    false
                )
            }
        }

    }


    fun getData () {
        mArrayList.clear()
        mArrayList.addAll(mSQLiteDBHelperDao.getConfigurations())

        if(mArrayList.size > 0) {
            recyclerView.visibility = View.VISIBLE
            emptyTv.visibility =View.GONE
        } else {
            recyclerView.visibility = View.GONE
            emptyTv.visibility =View.VISIBLE
        }

        mRecyclerAdapter?.notifyDataSetChanged()
    }

    inner class RecyclerAdapter(arrayList: ArrayList<Any>) :
        RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        var mArrayList: ArrayList<Any>? = null

        val TYPE_LIST = 1

        init {
            mArrayList = arrayList
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            var view: View? = null
            when (viewType) {
                TYPE_LIST -> view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.contact_item_view, parent, false)
            }

            return ViewHolder(view!!, viewType)
        }

        @RequiresApi(Build.VERSION_CODES.M)
        override fun onBindViewHolder(viewHolder: RecyclerView.ViewHolder, position: Int) {

            val holder: ViewHolder = viewHolder as ViewHolder
            if (mArrayList != null) {
                when (getItemViewType(position)) {

                    TYPE_LIST -> {

                        var `object`: Any?
                        `object` = mArrayList!![position]

                        if (`object` is CallListConfigurationVo) {
                            holder.phoneTv?.text = `object`.number

                            holder.deleteImg?.setOnClickListener {
                                mSQLiteDBHelperDao.deleteConfiguration( `object`.seq)
                                getData()
                            }
                        }

                    }

                }
            }
        }

        override fun getItemViewType(position: Int): Int {
            return TYPE_LIST
        }

        override fun getItemCount(): Int {
            return mArrayList!!.size
        }

        fun getItem(position: Int): Any {
            return mArrayList!![position]
        }

        inner class ViewHolder internal constructor(view: View, viewType: Int) :
            RecyclerView.ViewHolder(view) {

            var phoneTv: TextView? = null
            var deleteImg: ImageView? = null

            init {
                when (viewType) {

                    TYPE_LIST -> {
                        phoneTv = itemView.findViewById(R.id.phone_tv)
                        deleteImg = itemView.findViewById(R.id.delete_img)
                    }
                }

            }
        }
    }

    override fun onResume() {
        super.onResume()
        getData()
    }

}