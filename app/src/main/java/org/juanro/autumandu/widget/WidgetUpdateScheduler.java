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

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.BackoffPolicy;
import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;

import java.util.concurrent.TimeUnit;

/**
 * Schedules widget refreshes through WorkManager.
 */
public final class WidgetUpdateScheduler {
    static final String KEY_APPWIDGET_IDS = "appwidget_ids";

    private static final String WORK_NAME_REFRESH = "org.juanro.autumandu.widget.refresh";
    private static final String WORK_NAME_PERIODIC = "org.juanro.autumandu.widget.periodic";
    private static final String TAG_UPDATE = "car_widget_update";

    private WidgetUpdateScheduler() {
    }

    /**
     * Refreshes every active car widget.
     */
    public static void requestRefreshAll(@NonNull Context context) {
        Context appContext = context.getApplicationContext();
        int[] activeIds = AppWidgetManager.getInstance(appContext).getAppWidgetIds(
                new ComponentName(appContext, CarWidgetProvider.class));
        if (activeIds.length == 0) {
            return;
        }
        enqueueRefresh(appContext, null, ExistingWorkPolicy.REPLACE);
    }

    /**
     * Refreshes a single car widget.
     */
    public static void requestRefresh(@NonNull Context context, int appWidgetId) {
        requestRefresh(context, new int[]{appWidgetId});
    }

    /**
     * Refreshes the given car widgets.
     */
    public static void requestRefresh(@NonNull Context context, @NonNull int[] appWidgetIds) {
        if (appWidgetIds.length == 0) {
            requestRefreshAll(context);
            return;
        }
        enqueueRefresh(context, appWidgetIds, ExistingWorkPolicy.APPEND_OR_REPLACE);
    }

    private static void enqueueRefresh(@NonNull Context context, @Nullable int[] appWidgetIds,
                                       @NonNull ExistingWorkPolicy policy) {
        Context appContext = context.getApplicationContext();
        Data.Builder dataBuilder = new Data.Builder();
        if (appWidgetIds != null) {
            dataBuilder.putIntArray(KEY_APPWIDGET_IDS, appWidgetIds);
        }

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(WidgetUpdateWorker.class)
                .setInputData(dataBuilder.build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,
                        WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .addTag(TAG_UPDATE)
                .build();

        WorkManager.getInstance(appContext).enqueueUniqueWork(
                WORK_NAME_REFRESH, policy, request);
    }

    /**
     * Schedules a daily refresh as a safety net for reminders and dates.
     */
    public static void schedulePeriodicUpdate(@NonNull Context context) {
        Context appContext = context.getApplicationContext();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                WidgetUpdateWorker.class, 1, TimeUnit.DAYS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,
                        WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .addTag(TAG_UPDATE)
                .build();

        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                WORK_NAME_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request);
    }

    /**
     * Cancels the daily refresh once no widget remains active.
     */
    public static void cancelPeriodicUpdate(@NonNull Context context) {
        WorkManager.getInstance(context.getApplicationContext())
                .cancelUniqueWork(WORK_NAME_PERIODIC);
    }
}
