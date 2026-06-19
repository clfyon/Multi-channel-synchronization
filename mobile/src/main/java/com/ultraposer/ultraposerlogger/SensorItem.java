package com.ultraposer.ultraposerlogger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SensorItem {
    private String title;
    private String description;
    private int isChecked = 0;
    private int isClickable = 1;
    private HashMap<String, Object> configs;

    public SensorItem(String title, String description) {
        this.title = title;
        this.description = description;
//        this.isChecked = isChecked;
//        this.isClickable = isClickable;
        this.configs = new HashMap<>();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isChecked() {
        return isChecked == 1;
    }

    public void setChecked(boolean checked) {
        this.isChecked = checked ? 1 : 0;
    }

    public boolean isClickable() {
        return isClickable == 1;
    }

    public void setClickable(boolean clickable) {
        this.isClickable = clickable ? 1 : 0;
    }

    public Map<String, Object> getConfigs() {
        return configs;
    }

    public void setConfigs(String key, Object value) {
        this.configs.put(key, value);
    }
}
