package edu.hitsz.presentation.record;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;

import edu.hitsz.R;
import edu.hitsz.domain.record.Record;

/**
 * 自定义排行榜 BaseAdapter
 * 负责将 List<Record> 数据绑定到 item_record.xml 视图，并处理高亮与删除回调
 */
public class RecordAdapter extends BaseAdapter {

    private boolean cloud;

    public void setCloud(boolean cloud) {
        this.cloud = cloud;
    }

    private final Context context;
    private final List<Record> recordList;
    private final OnRecordDeleteListener deleteListener;

    /**
     * 删除记录的回调接口，用于由 Activity 或上层逻辑处理数据删除
     */
    public interface OnRecordDeleteListener {
        void onDelete(Record record, int position);
    }

    public RecordAdapter(Context context, List<Record> recordList, OnRecordDeleteListener deleteListener) {
        this.context = context;
        this.recordList = recordList;
        this.deleteListener = deleteListener;
    }

    @Override
    public int getCount() {
        return recordList != null ? recordList.size() : 0;
    }

    @Override
    public Object getItem(int position) {
        return recordList != null ? recordList.get(position) : null;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_record, parent, false);
            holder = new ViewHolder();
            holder.textRankIndex = convertView.findViewById(R.id.text_rank_index);
            holder.textRecordName = convertView.findViewById(R.id.text_record_name);
            holder.textRecordScore = convertView.findViewById(R.id.text_record_score);
            holder.textRecordTime = convertView.findViewById(R.id.text_record_time);
            holder.buttonDeleteRecord = convertView.findViewById(R.id.button_delete_record);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Record record = recordList.get(position);
        int rankIndex = position + 1;

        // 设置排名与对应文本
        holder.textRankIndex.setText(String.valueOf(rankIndex));
        holder.textRecordName.setText(record.getUsername());
        holder.textRecordScore.setText(String.valueOf(record.getScore()));
        holder.textRecordTime.setText(record.getTime());

        // 第一名高亮显示（琥珀金/亮黄色）
        if (position == 0) {
            holder.textRankIndex.setTextColor(Color.parseColor("#FFC45C"));
            holder.textRecordName.setTextColor(Color.parseColor("#FFC45C"));
        } else {
            holder.textRankIndex.setTextColor(Color.parseColor("#F5FAFF"));
            holder.textRecordName.setTextColor(Color.parseColor("#F5FAFF"));
        }

        holder.buttonDeleteRecord.setVisibility(cloud ? View.GONE : View.VISIBLE);
        // 绑定删除按钮点击事件
        holder.buttonDeleteRecord.setOnClickListener(v -> {
            if (!cloud && deleteListener != null) {
                deleteListener.onDelete(record, position);
            }
        });

        return convertView;
    }

    // ViewHolder 静态内部类，避免重复 findViewById 提高 ListView 列表滚动性能
    private static class ViewHolder {
        TextView textRankIndex;
        TextView textRecordName;
        TextView textRecordScore;
        TextView textRecordTime;
        TextView buttonDeleteRecord;
    }
}
