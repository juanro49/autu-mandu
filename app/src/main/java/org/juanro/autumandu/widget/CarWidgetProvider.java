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
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;

/**
 * AppWidgetProvider for the car summary widget.
 */
public class CarWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(@NonNull Context context, @NonNull AppWidgetManager appWidgetManager,
                         @NonNull int[] appWidgetIds) {
        WidgetUpdateScheduler.schedulePeriodicUpdate(context);
        WidgetUpdateScheduler.requestRefresh(context, appWidgetIds);
    }

    @Override
    public void onAppWidgetOptionsChanged(@NonNull Context context,
                                          @NonNull AppWidgetManager appWidgetManager,
                                          int appWidgetId, @NonNull Bundle newOptions) {
        WidgetUpdateScheduler.requestRefresh(context, appWidgetId);
    }

    @Override
    public void onDeleted(@NonNull Context context, @NonNull int[] appWidgetIds) {
        WidgetConfigStore configStore = new WidgetConfigStore(context);
        configStore.removeCarIds(appWidgetIds);
        int[] remaining = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(new ComponentName(context, CarWidgetProvider.class));
        configStore.cleanupOrphans(remaining);
    }

    @Override
    public void onEnabled(@NonNull Context context) {
        WidgetUpdateScheduler.schedulePeriodicUpdate(context);
    }

    @Override
    public void onDisabled(@NonNull Context context) {
        WidgetUpdateScheduler.cancelPeriodicUpdate(context);
    }
}
