/*
 * Copyright (C) 2016 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.gestures;

import android.app.settings.SettingsEnums;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.UserManager;
import android.provider.Settings;

import androidx.annotation.NonNull;

import com.android.internal.R;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;

import java.util.ArrayList;
import java.util.List;

/** Common code for double tap power settings shared between controllers. */
final class DoubleTapPowerSettingsUtils {

    /** Configuration value indicating double tap power button gesture is disabled. */
    static final int DOUBLE_TAP_POWER_DISABLED_MODE = 0;
    /** Configuration value indicating double tap power button gesture should launch camera. */
    static final int DOUBLE_TAP_POWER_LAUNCH_CAMERA_MODE = 1;
    /**
     * Configuration value indicating double tap power button gesture should launch one of many
     * target actions.
     */
    static final int DOUBLE_TAP_POWER_MULTI_TARGET_MODE = 2;

    /** Setting storing whether the double tap power button gesture is enabled. */
    private static final String DOUBLE_TAP_POWER_BUTTON_GESTURE_ENABLED =
            Settings.Secure.DOUBLE_TAP_POWER_BUTTON_GESTURE_ENABLED;

    static final Uri DOUBLE_TAP_POWER_BUTTON_GESTURE_ENABLED_URI =
            Settings.Secure.getUriFor(DOUBLE_TAP_POWER_BUTTON_GESTURE_ENABLED);

    /** Setting storing the target action of the double tap power button gesture. */
    private static final String DOUBLE_TAP_POWER_BUTTON_GESTURE_TARGET_ACTION =
            Settings.Secure.DOUBLE_TAP_POWER_BUTTON_GESTURE;

    static final Uri DOUBLE_TAP_POWER_BUTTON_GESTURE_TARGET_ACTION_URI =
            Settings.Secure.getUriFor(DOUBLE_TAP_POWER_BUTTON_GESTURE_TARGET_ACTION);

    private static final int DOUBLE_TAP_POWER_BUTTON_CAMERA_LAUNCH_VALUE = 0;
    private static final int DOUBLE_TAP_POWER_BUTTON_WALLET_LAUNCH_VALUE = 1;
    private static final int DOUBLE_TAP_POWER_BUTTON_APP_LIST_LAUNCH_VALUE = 2;

    /** Maximum number of apps shown by the app list action. */
    static final int DOUBLE_TAP_POWER_APP_LIST_MAX_APPS = 12;

    static final Uri DOUBLE_TAP_POWER_APP_LIST_URI =
            Settings.Secure.getUriFor(Settings.Secure.DOUBLE_TAP_POWER_APP_LIST);

    static final int ON = 1;
    static final int OFF = 0;

    /**
     * @return true if double tap power button gesture is available.
     */
    public static boolean isMultiTargetDoubleTapPowerButtonGestureAvailable(
            @NonNull Context context) {
        return context.getResources()
                .getInteger(
                        R.integer.config_doubleTapPowerGestureMode)
                == DOUBLE_TAP_POWER_MULTI_TARGET_MODE;
    }

    /**
     * Gets double tap power button gesture enable or disable flag from Settings provider.
     *
     * @param context App context
     * @return true if double tap on the power button gesture is currently enabled.
     */
    public static boolean isDoubleTapPowerButtonGestureEnabled(@NonNull Context context) {
        return Settings.Secure.getInt(
                context.getContentResolver(), DOUBLE_TAP_POWER_BUTTON_GESTURE_ENABLED, ON)
                == ON;
    }

    /**
     * Sets double tap power button gesture enable or disable flag to Settings provider.
     *
     * @param context App context
     * @param enable  enable or disable double tap power button gesture.
     * @return {@code true} if the setting is updated.
     */
    public static boolean setDoubleTapPowerButtonGestureEnabled(
            @NonNull Context context, boolean enable) {
        getMetricsFeatureProvider().action(
                context, SettingsEnums.ACTION_DOUBLE_TAP_POWER_ENABLED, enable);
        return Settings.Secure.putInt(
                context.getContentResolver(),
                DOUBLE_TAP_POWER_BUTTON_GESTURE_ENABLED,
                enable ? ON : OFF);
    }

    /**
     * @param context App context
     * @return true if double tap on the power button gesture for camera launch is currently
     * enabled.
     */
    public static boolean isDoubleTapPowerButtonGestureForCameraLaunchEnabled(
            @NonNull Context context) {
        return getDoubleTapPowerButtonGestureTargetAction(context)
                == DOUBLE_TAP_POWER_BUTTON_CAMERA_LAUNCH_VALUE;
    }

    /**
     * Sets double tap power button gesture behavior to launch the camera.
     *
     * @param context App context
     * @return {@code true} if the setting is updated.
     */
    public static boolean setDoubleTapPowerButtonForCameraLaunch(@NonNull Context context) {
        getMetricsFeatureProvider().action(
                context, SettingsEnums.ACTION_DOUBLE_TAP_POWER_BUTTON_BEHAVIOR,
                DOUBLE_TAP_POWER_BUTTON_CAMERA_LAUNCH_VALUE);
        return Settings.Secure.putInt(
                context.getContentResolver(),
                DOUBLE_TAP_POWER_BUTTON_GESTURE_TARGET_ACTION,
                DOUBLE_TAP_POWER_BUTTON_CAMERA_LAUNCH_VALUE);
    }

    /**
     * Sets double tap power button gesture behavior to launch the wallet.
     *
     * @param context App context
     * @return {@code true} if the setting is updated.
     */
    public static boolean setDoubleTapPowerButtonForWalletLaunch(@NonNull Context context) {
        getMetricsFeatureProvider().action(
                context, SettingsEnums.ACTION_DOUBLE_TAP_POWER_BUTTON_BEHAVIOR,
                DOUBLE_TAP_POWER_BUTTON_WALLET_LAUNCH_VALUE);
        return Settings.Secure.putInt(
                context.getContentResolver(),
                DOUBLE_TAP_POWER_BUTTON_GESTURE_TARGET_ACTION,
                DOUBLE_TAP_POWER_BUTTON_WALLET_LAUNCH_VALUE);
    }

    private static int getDoubleTapPowerButtonGestureTargetAction(@NonNull Context context) {
        return Settings.Secure.getInt(
                context.getContentResolver(),
                DOUBLE_TAP_POWER_BUTTON_GESTURE_TARGET_ACTION,
                context.getResources()
                        .getInteger(
                                com.android.internal.R.integer
                                        .config_doubleTapPowerGestureMultiTargetDefaultAction));
    }

    /** @return true if the wallet launch action is selected. */
    public static boolean isDoubleTapPowerButtonGestureForWalletLaunchEnabled(
            @NonNull Context context) {
        return getDoubleTapPowerButtonGestureTargetAction(context)
                == DOUBLE_TAP_POWER_BUTTON_WALLET_LAUNCH_VALUE;
    }

    /** @return true if the app list launch action is selected. */
    public static boolean isDoubleTapPowerButtonGestureForAppListLaunchEnabled(
            @NonNull Context context) {
        return getDoubleTapPowerButtonGestureTargetAction(context)
                == DOUBLE_TAP_POWER_BUTTON_APP_LIST_LAUNCH_VALUE;
    }

    /** Sets double tap power button gesture behavior to launch the app list. */
    public static boolean setDoubleTapPowerButtonForAppListLaunch(@NonNull Context context) {
        getMetricsFeatureProvider().action(
                context, SettingsEnums.ACTION_DOUBLE_TAP_POWER_BUTTON_BEHAVIOR,
                DOUBLE_TAP_POWER_BUTTON_APP_LIST_LAUNCH_VALUE);
        return Settings.Secure.putInt(
                context.getContentResolver(),
                DOUBLE_TAP_POWER_BUTTON_GESTURE_TARGET_ACTION,
                DOUBLE_TAP_POWER_BUTTON_APP_LIST_LAUNCH_VALUE);
    }

    /** @return selected app components for the app list action, in display order. */
    @NonNull
    public static List<ComponentName> getDoubleTapPowerAppList(@NonNull Context context) {
        List<ComponentName> components = new ArrayList<>();
        String stored = Settings.Secure.getString(
                context.getContentResolver(), Settings.Secure.DOUBLE_TAP_POWER_APP_LIST);
        if (stored == null || stored.isEmpty()) {
            return components;
        }
        for (String flattened : stored.split(",")) {
            ComponentName component = ComponentName.unflattenFromString(flattened.trim());
            if (component != null && !components.contains(component)) {
                components.add(component);
            }
        }
        List<ComponentName> installed = removeUninstalled(context, components);
        if (installed.size() > DOUBLE_TAP_POWER_APP_LIST_MAX_APPS) {
            installed = new ArrayList<>(
                    installed.subList(0, DOUBLE_TAP_POWER_APP_LIST_MAX_APPS));
        }
        if (!flatten(installed).equals(stored)) {
            // Drop uninstalled apps from the stored list as well.
            putDoubleTapPowerAppList(context, installed);
        }
        return installed;
    }

    private static List<ComponentName> removeUninstalled(
            @NonNull Context context, @NonNull List<ComponentName> components) {
        // Before first unlock, installed apps can look missing; do not prune then.
        UserManager userManager = context.getSystemService(UserManager.class);
        if (userManager == null || !userManager.isUserUnlocked()) {
            return new ArrayList<>(components);
        }
        PackageManager packageManager = context.getPackageManager();
        List<ComponentName> installed = new ArrayList<>();
        for (ComponentName component : components) {
            try {
                // Keep disabled apps; only uninstalled ones are dropped.
                packageManager.getActivityInfo(
                        component, PackageManager.MATCH_DISABLED_COMPONENTS);
                installed.add(component);
            } catch (PackageManager.NameNotFoundException e) {
                // Uninstalled since it was selected.
            }
        }
        return installed;
    }

    private static String flatten(@NonNull List<ComponentName> components) {
        StringBuilder stored = new StringBuilder();
        for (ComponentName component : components) {
            if (stored.length() > 0) {
                stored.append(',');
            }
            stored.append(component.flattenToString());
        }
        return stored.toString();
    }

    private static boolean putDoubleTapPowerAppList(
            @NonNull Context context, @NonNull List<ComponentName> components) {
        return Settings.Secure.putString(
                context.getContentResolver(),
                Settings.Secure.DOUBLE_TAP_POWER_APP_LIST,
                flatten(components));
    }

    /** Stores selected app components for the app list action, in display order. */
    public static boolean setDoubleTapPowerAppList(
            @NonNull Context context, @NonNull List<ComponentName> components) {
        List<ComponentName> selected = new ArrayList<>();
        for (ComponentName component : removeUninstalled(context, components)) {
            if (!selected.contains(component)
                    && selected.size() < DOUBLE_TAP_POWER_APP_LIST_MAX_APPS) {
                selected.add(component);
            }
        }
        return putDoubleTapPowerAppList(context, selected);
    }

    /**
     * Registers observer for settings state.
     *
     * @param observer Settings Content Observer
     */
    public static void registerObserver(
            @NonNull Context context, @NonNull ContentObserver observer) {
        final ContentResolver resolver = context.getContentResolver();
        resolver.registerContentObserver(
                DOUBLE_TAP_POWER_BUTTON_GESTURE_ENABLED_URI, true, observer);
        resolver.registerContentObserver(
                DOUBLE_TAP_POWER_BUTTON_GESTURE_TARGET_ACTION_URI, true, observer);
    }

    /** Unregisters observer. */
    public static void unregisterObserver(
            @NonNull Context context, @NonNull ContentObserver observer) {
        final ContentResolver resolver = context.getContentResolver();
        resolver.unregisterContentObserver(observer);
    }

    private static MetricsFeatureProvider getMetricsFeatureProvider() {
        return FeatureFactory.getFeatureFactory().getMetricsFeatureProvider();
    }
}
