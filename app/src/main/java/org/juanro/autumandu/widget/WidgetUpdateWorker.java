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
import android.os.Bundle;
import android.util.Log;
import android.widget.RemoteViews;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Loads widget data off the main thread and updates the RemoteViews.
 */
public class WidgetUpdateWorker extends Worker {
    private static final String TAG = "WidgetUpdateWorker";

    public WidgetUpdateWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        int[] activeIds = appWidgetManager.getAppWidgetIds(
                new ComponentName(context, CarWidgetProvider.class));
        Set<Integer> targetIds = resolveTargetIds(
                getInputData().getIntArray(WidgetUpdateScheduler.KEY_APPWIDGET_IDS), activeIds);
        if (targetIds.isEmpty()) {
            return Result.success();
        }

        try {
            WidgetSnapshotBuilder snapshotBuilder = new WidgetSnapshotBuilder(context);
            WidgetRenderer renderer = new WidgetRenderer(context);
            WidgetConfigStore configStore = new WidgetConfigStore(context);

            for (int appWidgetId : targetIds) {
                long configuredCarId = configStore.getCarId(appWidgetId);
                WidgetSnapshot snapshot = snapshotBuilder.build(configuredCarId);
                Bundle options = appWidgetManager.getAppWidgetOptions(appWidgetId);
                RemoteViews remoteViews = renderer.render(appWidgetId, snapshot, options);
                appWidgetManager.updateAppWidget(appWidgetId, remoteViews);
            }
            return Result.success();
        } catch (RuntimeException e) {
            Log.e(TAG, "Error updating car widgets; will retry", e);
            return Result.retry();
        }
    }

    private static Set<Integer> resolveTargetIds(int[] requestedIds, int[] activeIds) {
        Set<Integer> active = new LinkedHashSet<>();
        for (int appWidgetId : activeIds) {
            active.add(appWidgetId);
        }

        if (requestedIds == null || requestedIds.length == 0) {
            return active;
        }

        Set<Integer> requestedAndActive = new LinkedHashSet<>();
        for (int appWidgetId : requestedIds) {
            if (active.contains(appWidgetId)) {
                requestedAndActive.add(appWidgetId);
            }
        }
        return requestedAndActive;
    }
}
