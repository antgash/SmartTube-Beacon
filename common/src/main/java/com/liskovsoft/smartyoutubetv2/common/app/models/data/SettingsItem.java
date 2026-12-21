package com.liskovsoft.smartyoutubetv2.common.app.models.data;

public class SettingsItem {
    public final String title;
    public final Runnable onClick;
    public int imageResId;
    /** beacon: which section this is, for the settings page list (group, icon, preview). */
    public String beaconKey;

    public SettingsItem(String title, Runnable onClick) {
        this(title, onClick, -1);
    }

    public SettingsItem(String title, Runnable onClick, int imageResId) {
        this.title = title;
        this.onClick = onClick;
        this.imageResId = imageResId;
    }

    /** beacon: tags the item for the settings page list. */
    public SettingsItem beacon(String key) {
        this.beaconKey = key;
        return this;
    }
}
