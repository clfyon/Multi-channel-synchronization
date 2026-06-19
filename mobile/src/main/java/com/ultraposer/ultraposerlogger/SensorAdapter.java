package com.ultraposer.ultraposerlogger;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class SensorAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final List<Object> items;
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ITEM = 1;
    private static final String TAG = "SensorAdapter";

    public SensorAdapter(List<Object> items) {
        this.items = items;
    }

    @Override
    public int getItemViewType(int position) {
        if (items.get(position) instanceof String) {
            return TYPE_HEADER;
        } else {
            return TYPE_ITEM;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_sensor, parent, false);
            return new ItemViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder.getItemViewType() == TYPE_HEADER) {
            HeaderViewHolder headerViewHolder = (HeaderViewHolder) holder;
            String headerTitle = (String) items.get(position);
            headerViewHolder.headerTitle.setText(headerTitle);
        } else {
            ItemViewHolder itemViewHolder = (ItemViewHolder) holder;
            SensorItem sensorItem = (SensorItem) items.get(position);
            itemViewHolder.title.setText(sensorItem.getTitle());
            itemViewHolder.description.setText(sensorItem.getDescription());

            Log.i(TAG, sensorItem.getTitle() + String.valueOf(sensorItem.isChecked()) + String.valueOf(sensorItem.isClickable()));
            itemViewHolder.switchControl.setOnCheckedChangeListener(null);
            itemViewHolder.switchControl.setChecked(sensorItem.isChecked());
            itemViewHolder.switchControl.setEnabled(sensorItem.isClickable());

            // Set a listener for the switch to update the state in the data model
            itemViewHolder.switchControl.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    Log.i(TAG, "onCheckedChanged");
                    sensorItem.setChecked(isChecked);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView headerTitle;

        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            headerTitle = itemView.findViewById(R.id.headerTitle);
        }
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        TextView title;
        TextView description;
        Switch switchControl;
        ImageView icon;
        Button viewBtn;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.title);
            description = itemView.findViewById(R.id.description);
            switchControl = itemView.findViewById(R.id.switchControl);
            viewBtn = itemView.findViewById(R.id.viewBtn);
        }
    }

    // Method to get the state of a switch
    public boolean getSwitchState(int position) {
        SensorItem item = (SensorItem) items.get(position);
        return item.isChecked();
    }

    // Method to set the state of a switch
    public void setSwitchState(int position, boolean isChecked) {
        SensorItem item = (SensorItem) items.get(position);
        item.setChecked(isChecked);
        notifyItemChanged(position);
    }

    // Method to set the clickability of a specific switch
    public void setSwitchClickable(int position, boolean clickable) {
        SensorItem item = (SensorItem) items.get(position);
        item.setClickable(clickable);
        notifyItemChanged(position);
    }

    // Method to check the clickability of a specific switch
    public boolean isSwitchClickable(int position) {
        SensorItem item = (SensorItem) items.get(position);
        return item.isClickable();
    }
}