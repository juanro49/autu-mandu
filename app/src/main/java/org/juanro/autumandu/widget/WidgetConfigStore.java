/*
 * Copyright 2026 Juanro49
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

package org.juanro.autumandu.widget;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Persists the car selected for each widget instance.
 */
public final class WidgetConfigStore {
    public static final String PREFS_NAME = "widget_prefs";
    public static final long USE_DEFAULT_CAR = 0L;

    private static final String KEY_PREFIX = "car_id_";

    private final SharedPreferences preferences;

    public WidgetConfigStore(@NonNull Context context) {
        this(context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE));
    }

    WidgetConfigStore(@NonNull SharedPreferences preferences) {
        this.preferences = preferences;
    }

    /**
     * Saves the selected car id. Use {@link #USE_DEFAULT_CAR} to follow the app default car.
     */
    public void saveCarId(int appWidgetId, long carId) {
        if (carId < USE_DEFAULT_CAR) {
            throw new IllegalArgumentException("carId must be >= 0");
        }
        preferences.edit().putLong(keyFor(appWidgetId), carId).apply();
    }

    public long getCarId(int appWidgetId) {
        return preferences.getLong(keyFor(appWidgetId), USE_DEFAULT_CAR);
    }

    public boolean hasCarId(int appWidgetId) {
        return preferences.contains(keyFor(appWidgetId));
    }

    public void removeCarId(int appWidgetId) {
        preferences.edit().remove(keyFor(appWidgetId)).apply();
    }

    public void removeCarIds(@NonNull int[] appWidgetIds) {
        if (appWidgetIds.length == 0) {
            return;
        }
        SharedPreferences.Editor editor = preferences.edit();
        for (int appWidgetId : appWidgetIds) {
            editor.remove(keyFor(appWidgetId));
        }
        editor.apply();
    }

    /**
     * Removes stored configurations for widgets that no longer exist.
     */
    public void cleanupOrphans(@NonNull int[] activeWidgetIds) {
        Set<Integer> activeIds = new HashSet<>(activeWidgetIds.length);
        for (int appWidgetId : activeWidgetIds) {
            activeIds.add(appWidgetId);
        }

        Map<String, ?> entries = preferences.getAll();
        if (entries == null || entries.isEmpty()) {
            return;
        }

        SharedPreferences.Editor editor = null;
        for (String key : entries.keySet()) {
            if (key == null || !key.startsWith(KEY_PREFIX)) {
                continue;
            }
            int appWidgetId;
            try {
                appWidgetId = Integer.parseInt(key.substring(KEY_PREFIX.length()));
            } catch (NumberFormatException e) {
                continue;
            }
            if (!activeIds.contains(appWidgetId)) {
                if (editor == null) {
                    editor = preferences.edit();
                }
                editor.remove(key);
            }
        }
        if (editor != null) {
            editor.apply();
        }
    }

    private static String keyFor(int appWidgetId) {
        return KEY_PREFIX + appWidgetId;
    }
}
