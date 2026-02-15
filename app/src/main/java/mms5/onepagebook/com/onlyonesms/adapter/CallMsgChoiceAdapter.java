package mms5.onepagebook.com.onlyonesms.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import mms5.onepagebook.com.onlyonesms.R;
import mms5.onepagebook.com.onlyonesms.db.entity.CallMsg;

/**
 * Created by jeonghopark on 2020/04/06.
 */
public abstract class CallMsgChoiceAdapter extends RecyclerView.Adapter<CallMsgChoiceAdapter.ViewHolder> {
    private Context mContext;
    private ArrayList<CallMsg> mItems;
    private ArrayList<Boolean> mChecks;
    private boolean mIsFromMsg;
    private long mRegDate;
    private int mSeletedPos = -1;

    public CallMsgChoiceAdapter(Context context, boolean mode, long regdate) {
        mContext = context;
        mItems = new ArrayList<>();
        mChecks = new ArrayList<>();
        mIsFromMsg = mode;
        mRegDate = regdate;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.cardview_callchoicemsg, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, @SuppressLint("RecyclerView") final int position) {
        final CallMsg item = mItems.get(position);

        holder.mTvDate.setText(getDate(item.regdate));
        holder.mTvCategory.setText(item.category);
        holder.mTvTitle.setText(item.title);

        if(item.contents.length() > 30) {
            if(mSeletedPos == position) {
                holder.mTvMessage.setText(item.contents);
            } else {
                holder.mTvMessage.setText(item.contents.substring(0, 30) + "...");
            }
        } else {
            holder.mTvMessage.setText(item.contents);
        }

        // 로컬 파일 경로가 있으면 이미지 표시
        if(item.imgpath != null && item.imgpath.length() > 0) {
            holder.mIvPhoto.setVisibility(View.VISIBLE);
            Glide.with(mContext)
                    .load(new File(item.imgpath))
                    .into(holder.mIvPhoto);
        } else {
            // 아직 다운로드 안 됨 - 숨김
            holder.mIvPhoto.setVisibility(View.GONE);
        }

        if(mChecks.get(position)) {
            holder.mLayoutItem.setBackgroundResource(R.color.color0);
        } else {
            holder.mLayoutItem.setBackgroundResource(R.color.white_two);
        }

        if(item.service_state.equals("2")) {
            holder.mLayoutUpdate.setVisibility(View.VISIBLE);
        }else {
            holder.mLayoutUpdate.setVisibility(View.GONE);
        }

        holder.mCardView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                onContents(position);
            }
        });

        holder.mLayoutUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                onUpdate(item);
            }
        });

  /*      holder.mLayoutDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                onDel(item);
            }
        });
*/
        holder.mLayoutSelect.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                onSelect(position, item.regdate);
            }
        });
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    public void check(int pos) {
        int size = mItems.size();
        for (int i = 0; i < size; i++) {
            mChecks.set(i, false);
        }

        mChecks.set(pos, true);
        notifyDataSetChanged();
    }

    @SuppressLint("NotifyDataSetChanged")
    public int add(List<CallMsg> arrayList) {
        mItems.clear();
        mChecks.clear();

        if (arrayList == null) return 0;

        int size = arrayList.size();

        CallMsg callCheck =null;

        for (int i = 0; i < size; i++) {
            mItems.add(arrayList.get(i));
            if(arrayList.get(i).regdate == mRegDate) {
                callCheck = arrayList.get(i);
            }
        }

        if(callCheck != null ) {
            mItems.remove(callCheck);
            mItems.add(0 , callCheck);
        }

        for (int i = 0; i < size; i++) {
            if(mItems.get(i).regdate == mRegDate) {
                mChecks.add(true);
            }else {
                mChecks.add(false);
            }
        }

        Handler handler = new Handler(Looper.getMainLooper());
        handler.post(new Runnable() {
            @Override
            public void run() {
                notifyDataSetChanged();
            }
        });


        return size;
    }

    public void removeAll() {
        mItems.clear();
    }

    public void remove(CallMsg item) {
        int size = mItems.size();
        for (int i = 0; i < size; i++) {
            if (mItems.get(i).regdate == item.regdate) {
                mItems.remove(i);
                break;
            }
        }

        notifyDataSetChanged();
    }

    public void updateImagePath(long seq, String imgpath) {
        for (int i = 0; i < mItems.size(); i++) {
            if (mItems.get(i).seq == seq) {
                mItems.get(i).imgpath = imgpath;
                final int pos = i;
                Handler handler = new Handler(Looper.getMainLooper());
                handler.post(() -> notifyItemChanged(pos));
                break;
            }
        }
    }

    public void selected(int pos) {
        if(mSeletedPos == -1) {
            mSeletedPos = pos;
        } else {
            mSeletedPos = -1;
        }

        notifyDataSetChanged();
    }

    private String getDate(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);

        StringBuffer sb = new StringBuffer();
        sb.append(cal.get(Calendar.YEAR)).append("-");

        int month = cal.get(Calendar.MONTH) + 1;
        if (month >= 10) sb.append(month).append("-");
        else sb.append("0").append(month).append("-");

        int day = cal.get(Calendar.DAY_OF_MONTH);
        if (day >= 10) sb.append(day).append(" ");
        else sb.append("0").append(day).append(" ");

        int hour = cal.get(Calendar.HOUR_OF_DAY);
        if (hour >= 10) sb.append(hour).append(":");
        else sb.append("0").append(hour).append(":");

        int min = cal.get(Calendar.MINUTE);
        if (min >= 10) sb.append(min).append(":");
        else sb.append("0").append(min).append(":");

        int mil = cal.get(Calendar.SECOND);
        if (mil >= 10) sb.append(mil);
        else sb.append("0").append(mil);

        return sb.toString();
    }

    public abstract void load();
    public abstract void onDel(CallMsg item);
    public abstract void onUpdate(CallMsg use);
    public abstract void onSelect(int pos, long regdate);
    public abstract void onContents(int pos);

    public class ViewHolder extends RecyclerView.ViewHolder {
        public CardView mCardView;
        public TextView mTvCategory;
        public TextView mTvTitle;
        public TextView mTvMessage;
        public TextView mTvDate;
        public ImageView mIvPhoto;
        public LinearLayout mLayoutUpdate;
        public LinearLayout mLayoutDelete;
        public LinearLayout mLayoutSelect;
        public LinearLayout mLayoutItem;
        public LinearLayout ll_delete;

        public ViewHolder(View itemView) {
            super(itemView);

            mCardView = itemView.findViewById(R.id.cv_base);
            mTvCategory = itemView.findViewById(R.id.tv_category);
            mTvTitle = itemView.findViewById(R.id.tv_title);
            mTvMessage = itemView.findViewById(R.id.tv_msg);
            mTvDate = itemView.findViewById(R.id.tv_date);
            mIvPhoto = itemView.findViewById(R.id.iv_photo);
            mLayoutUpdate = itemView.findViewById(R.id.ll_update);
            mLayoutDelete = itemView.findViewById(R.id.ll_delete);
            mLayoutSelect = itemView.findViewById(R.id.ll_select);
            mLayoutItem = itemView.findViewById(R.id.ll_item);
        }
    }


}

