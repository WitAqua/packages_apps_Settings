/*
 * SPDX-FileCopyrightText: WitAqua
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.gestures;

import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.ContentObserver;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.IconDrawableFactory;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.core.lifecycle.LifecycleObserver;
import com.android.settingslib.core.lifecycle.events.OnStart;
import com.android.settingslib.core.lifecycle.events.OnStop;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DoubleTapPowerAppListAppsPreferenceController extends BasePreferenceController
        implements LifecycleObserver, OnStart, OnStop {

    @Nullable private Preference mPreference;
    private final ContentObserver mSettingsObserver =
            new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange, @Nullable Uri uri) {
                    if (mPreference == null || uri == null) {
                        return;
                    }
                    if (uri.equals(
                                    DoubleTapPowerSettingsUtils
                                            .DOUBLE_TAP_POWER_BUTTON_GESTURE_ENABLED_URI)
                            || uri.equals(
                                    DoubleTapPowerSettingsUtils
                                            .DOUBLE_TAP_POWER_BUTTON_GESTURE_TARGET_ACTION_URI)) {
                        mPreference.setEnabled(isAppListActionEnabled());
                    } else if (uri.equals(DoubleTapPowerSettingsUtils.DOUBLE_TAP_POWER_APP_LIST_URI)) {
                        updateState(mPreference);
                    }
                }
            };

    public DoubleTapPowerAppListAppsPreferenceController(
            @NonNull Context context, @NonNull String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        if (!DoubleTapPowerSettingsUtils
                .isMultiTargetDoubleTapPowerButtonGestureAvailable(mContext)) {
            return UNSUPPORTED_ON_DEVICE;
        }
        return isAppListActionEnabled() ? AVAILABLE : DISABLED_DEPENDENT_SETTING;
    }

    @Override
    public void displayPreference(@NonNull PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
    }

    @Override
    public void updateState(@NonNull Preference preference) {
        super.updateState(preference);
        preference.setEnabled(isAppListActionEnabled());
        preference.setSummary(getSummary());
    }

    // Only editable while the app list action is selected.
    private boolean isAppListActionEnabled() {
        return DoubleTapPowerSettingsUtils.isDoubleTapPowerButtonGestureEnabled(mContext)
                && DoubleTapPowerSettingsUtils
                        .isDoubleTapPowerButtonGestureForAppListLaunchEnabled(mContext);
    }

    @Override
    @NonNull
    public CharSequence getSummary() {
        List<ComponentName> selected = DoubleTapPowerSettingsUtils.getDoubleTapPowerAppList(mContext);
        if (selected.isEmpty()) {
            return mContext.getText(R.string.double_tap_power_app_list_apps_summary_none);
        }
        if (selected.size() > 4) {
            return mContext.getString(
                    R.string.double_tap_power_app_list_apps_summary_count, selected.size());
        }
        PackageManager packageManager = mContext.getPackageManager();
        List<String> labels = new ArrayList<>();
        for (ComponentName component : selected) {
            try {
                labels.add(packageManager.getActivityInfo(component, 0)
                        .loadLabel(packageManager).toString());
            } catch (PackageManager.NameNotFoundException e) {
                // Skip apps that are no longer installed.
            }
        }
        if (labels.isEmpty()) {
            return mContext.getText(R.string.double_tap_power_app_list_apps_summary_none);
        }
        return String.join(", ", labels);
    }

    @Override
    public boolean handlePreferenceTreeClick(@NonNull Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey()) || !isAppListActionEnabled()) {
            return false;
        }
        showAppPicker(preference.getContext());
        return true;
    }

    @Override
    public void onStart() {
        DoubleTapPowerSettingsUtils.registerObserver(mContext, mSettingsObserver);
        mContext.getContentResolver().registerContentObserver(
                DoubleTapPowerSettingsUtils.DOUBLE_TAP_POWER_APP_LIST_URI,
                false, mSettingsObserver);
    }

    @Override
    public void onStop() {
        DoubleTapPowerSettingsUtils.unregisterObserver(mContext, mSettingsObserver);
    }

    private void showAppPicker(@NonNull Context context) {
        List<AppEntry> apps = loadLaunchableApps(context);
        List<ComponentName> selected =
                new ArrayList<>(DoubleTapPowerSettingsUtils.getDoubleTapPowerAppList(context));
        AppPickerAdapter adapter = new AppPickerAdapter(context, apps, selected);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(context, 8), 0, 0);
        // Keep list rows from drawing outside their bounds.
        content.setClipChildren(true);
        content.setClipToPadding(true);
        EditText search = new EditText(context);
        search.setHint(R.string.double_tap_power_app_list_search_hint);
        search.setSingleLine(true);
        search.setMinHeight(dp(context, 56));
        // Opaque header so rows never show through it.
        search.setBackgroundColor(resolveDialogSurfaceColor(context));
        search.setElevation(dp(context, 2));
        int padding = dp(context, 16);
        search.setPadding(padding, dp(context, 12), padding, dp(context, 12));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchParams.setMargins(dp(context, 20), 0, dp(context, 20), dp(context, 12));
        content.addView(search, searchParams);
        ListView listView = new ListView(context);
        listView.setDivider(null);
        listView.setDividerHeight(0);
        listView.setClipToPadding(true);
        listView.setClipChildren(true);
        listView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        listView.setAdapter(adapter);
        // Fit within the dialog so the list is not squeezed and overdrawn.
        int listHeight = Math.min(dp(context, 420),
                (int) (context.getResources().getDisplayMetrics().heightPixels * 0.45f));
        content.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, listHeight));

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.setFilter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        new AlertDialog.Builder(context)
                .setTitle(R.string.double_tap_power_app_list_apps_title)
                .setView(content)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    DoubleTapPowerSettingsUtils.setDoubleTapPowerAppList(context, selected);
                    if (mPreference != null) {
                        updateState(mPreference);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static int resolveDialogSurfaceColor(@NonNull Context context) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(
                android.R.attr.colorBackgroundFloating, value, true)) {
            if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return value.data;
            }
        }
        boolean night = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        return night ? Color.BLACK : Color.WHITE;
    }

    private static List<AppEntry> loadLaunchableApps(@NonNull Context context) {
        LauncherApps launcherApps = context.getSystemService(LauncherApps.class);
        Map<ComponentName, AppEntry> byComponent = new LinkedHashMap<>();
        if (launcherApps != null) {
            IconDrawableFactory iconFactory = IconDrawableFactory.newInstance(context);
            for (LauncherActivityInfo info :
                    launcherApps.getActivityList(null, Process.myUserHandle())) {
                ComponentName component = info.getComponentName();
                byComponent.putIfAbsent(component, new AppEntry(
                        component, info.getLabel().toString(),
                        iconFactory.getBadgedIcon(info.getApplicationInfo())));
            }
        }
        List<AppEntry> apps = new ArrayList<>(byComponent.values());
        Collator collator = Collator.getInstance(Locale.getDefault());
        apps.sort(Comparator.comparing(app -> app.label, collator));
        return apps;
    }

    private static int dp(@NonNull Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density);
    }

    private static final class AppEntry {
        final ComponentName component;
        final String label;
        final Drawable icon;

        AppEntry(ComponentName component, String label, Drawable icon) {
            this.component = component;
            this.label = label;
            this.icon = icon;
        }
    }

    private static final class AppPickerAdapter extends BaseAdapter {
        private final Context mContext;
        private final List<AppEntry> mAllApps;
        private final List<ComponentName> mSelected;
        private List<AppEntry> mApps;

        AppPickerAdapter(Context context, List<AppEntry> apps, List<ComponentName> selected) {
            mContext = context;
            mAllApps = apps;
            mApps = apps;
            mSelected = selected;
        }

        void setFilter(String query) {
            String normalized = query.trim().toLowerCase(Locale.getDefault());
            if (normalized.isEmpty()) {
                mApps = mAllApps;
            } else {
                mApps = new ArrayList<>();
                for (AppEntry app : mAllApps) {
                    if (app.label.toLowerCase(Locale.getDefault()).contains(normalized)) {
                        mApps.add(app);
                    }
                }
            }
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return mApps.size();
        }

        @Override
        public AppEntry getItem(int position) {
            return mApps.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            AppEntry app = getItem(position);
            LinearLayout row;
            ImageView icon;
            TextView label;
            CheckBox checkBox;
            if (convertView instanceof LinearLayout) {
                row = (LinearLayout) convertView;
                icon = (ImageView) row.getChildAt(0);
                label = (TextView) row.getChildAt(1);
                checkBox = (CheckBox) row.getChildAt(2);
            } else {
                row = new LinearLayout(mContext);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                int padding = dp(mContext, 16);
                row.setPadding(padding, dp(mContext, 8), padding, dp(mContext, 8));

                icon = new ImageView(mContext);
                row.addView(icon,
                        new LinearLayout.LayoutParams(dp(mContext, 40), dp(mContext, 40)));

                label = new TextView(mContext);
                label.setTextSize(16);
                label.setPadding(dp(mContext, 16), 0, 0, 0);
                row.addView(label, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                checkBox = new CheckBox(mContext);
                checkBox.setClickable(false);
                checkBox.setFocusable(false);
                row.addView(checkBox);
            }
            icon.setImageDrawable(app.icon);
            label.setText(app.label);
            checkBox.setChecked(mSelected.contains(app.component));
            row.setOnClickListener(v -> {
                if (mSelected.contains(app.component)) {
                    mSelected.remove(app.component);
                    checkBox.setChecked(false);
                } else if (mSelected.size()
                        >= DoubleTapPowerSettingsUtils.DOUBLE_TAP_POWER_APP_LIST_MAX_APPS) {
                    Toast.makeText(
                                    mContext,
                                    mContext.getString(
                                            R.string.double_tap_power_app_list_max_apps,
                                            DoubleTapPowerSettingsUtils
                                                    .DOUBLE_TAP_POWER_APP_LIST_MAX_APPS),
                                    Toast.LENGTH_SHORT)
                            .show();
                } else {
                    mSelected.add(app.component);
                    checkBox.setChecked(true);
                }
            });
            return row;
        }
    }
}
