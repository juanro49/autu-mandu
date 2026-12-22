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

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;

import org.juanro.autumandu.Preferences;
import org.juanro.autumandu.R;
import org.juanro.autumandu.gui.DataDetailActivity;
import org.juanro.autumandu.gui.MainActivity;
import org.juanro.autumandu.gui.fragment.AbstractDataDetailFragment;
import org.juanro.autumandu.gui.fragment.DataDetailOtherFragment;
import org.juanro.autumandu.gui.fragment.DataFragment;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds RemoteViews for the car widgets and wires their quick actions.
 */
public final class WidgetRenderer {
    enum LayoutVariant {
        COMPACT,
        WIDE
    }

    static final int ACTION_OPEN_CAR = 0;
    static final int ACTION_OPEN_APP = 1;
    static final int ACTION_ADD_REFUELING = 2;
    static final int ACTION_ADD_EXPENSE = 3;
    static final int ACTION_CONFIGURE = 4;
    static final int ACTIONS_PER_WIDGET = 5;

    private static final float COMPACT_WIDTH_DP = 110f;
    private static final float COMPACT_HEIGHT_DP = 110f;
    private static final float WIDE_WIDTH_DP = 250f;
    private static final float WIDE_HEIGHT_DP = 110f;

    private static final int WIDE_MIN_WIDTH_DP = 250;
    private static final int WIDE_MIN_HEIGHT_DP = 110;

    private final Context context;
    private final Context localizedContext;
    private final WidgetFormatter formatter;

    public WidgetRenderer(@NonNull Context context) {
        this.context = context.getApplicationContext();
        Preferences preferences = new Preferences(this.context);
        this.localizedContext = createLocalizedContext(this.context, preferences.getLanguage());
        this.formatter = new WidgetFormatter(preferences);
    }

    @SuppressLint("AppBundleLocaleChanges")
    @NonNull
    private static Context createLocalizedContext(@NonNull Context baseContext,
                                                   @Nullable String languageTag) {
        if (languageTag == null || languageTag.trim().isEmpty()) {
            return baseContext;
        }
        Locale locale = Locale.forLanguageTag(languageTag.replace('_', '-'));
        if (locale.getLanguage().isEmpty()) {
            return baseContext;
        }
        Configuration configuration =
                new Configuration(baseContext.getResources().getConfiguration());
        configuration.setLocale(locale);
        return baseContext.createConfigurationContext(configuration);
    }

    /**
     * Builds the widget view for the current API level and widget size.
     */
    @NonNull
    public RemoteViews render(int appWidgetId, @NonNull WidgetSnapshot snapshot,
                              @Nullable Bundle options) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return buildSizeAwareRemoteViews(appWidgetId, snapshot);
        }
        LayoutVariant variant = chooseVariant(options);
        return buildRemoteViews(appWidgetId, snapshot, layoutFor(variant));
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private RemoteViews buildSizeAwareRemoteViews(int appWidgetId, WidgetSnapshot snapshot) {
        Map<SizeF, RemoteViews> sizeMapping = new LinkedHashMap<>();
        sizeMapping.put(new SizeF(COMPACT_WIDTH_DP, COMPACT_HEIGHT_DP),
                buildRemoteViews(appWidgetId, snapshot, R.layout.widget_car_compact));
        sizeMapping.put(new SizeF(WIDE_WIDTH_DP, WIDE_HEIGHT_DP),
                buildRemoteViews(appWidgetId, snapshot, R.layout.widget_car_wide));
        return new RemoteViews(sizeMapping);
    }

    private RemoteViews buildRemoteViews(int appWidgetId, WidgetSnapshot snapshot, int layoutId) {
        RemoteViews remoteViews = new RemoteViews(context.getPackageName(), layoutId);
        bindLocalizedLabels(remoteViews, layoutId);
        bindAccentColor(remoteViews, snapshot.carColor());
        if (snapshot.status() == WidgetSnapshot.Status.READY) {
            bindReady(remoteViews, appWidgetId, snapshot);
        } else {
            bindUnavailable(remoteViews, appWidgetId, snapshot);
        }
        return remoteViews;
    }

    /**
     * Sets labels and descriptions explicitly so the app language is honored even on older
     * versions where the launcher inflates widgets with the system locale.
     */
    private void bindLocalizedLabels(RemoteViews remoteViews, int layoutId) {
        String refuelingAction = localizedContext.getString(R.string.widget_action_add_refueling);
        String expenseAction = localizedContext.getString(R.string.widget_action_add_expense);
        String selectCarAction = localizedContext.getString(R.string.widget_action_select_car);

        remoteViews.setTextViewText(R.id.widget_last_refueling_label,
                localizedContext.getString(R.string.widget_label_last_refueling));
        remoteViews.setTextViewText(R.id.widget_consumption_label,
                localizedContext.getString(R.string.widget_label_fuel_consumption));
        if (layoutId == R.layout.widget_car_wide) {
            remoteViews.setTextViewText(R.id.widget_due_reminders_label,
                    localizedContext.getString(R.string.widget_label_due_reminders));
        }

        remoteViews.setTextViewText(R.id.widget_action_refueling, refuelingAction);
        remoteViews.setContentDescription(R.id.widget_action_refueling, refuelingAction);
        remoteViews.setTextViewText(R.id.widget_action_expense, expenseAction);
        remoteViews.setContentDescription(R.id.widget_action_expense, expenseAction);
        remoteViews.setTextViewText(R.id.widget_action_select_car, selectCarAction);
        remoteViews.setContentDescription(R.id.widget_action_select_car, selectCarAction);
    }

    private void bindAccentColor(RemoteViews remoteViews, int carColor) {
        int accentColor = Color.alpha(carColor) == 0
                ? ContextCompat.getColor(localizedContext, R.color.widget_accent_fallback)
                : carColor;
        remoteViews.setInt(R.id.widget_accent, "setColorFilter", accentColor);
    }

    private void bindReady(RemoteViews remoteViews, int appWidgetId, WidgetSnapshot snapshot) {
        String carName = snapshot.carName().isEmpty()
                ? localizedContext.getString(R.string.widget_car_label)
                : snapshot.carName();

        remoteViews.setTextViewText(R.id.widget_title, carName);
        remoteViews.setViewVisibility(R.id.widget_subtitle, View.GONE);
        remoteViews.setViewVisibility(R.id.widget_content, View.VISIBLE);
        remoteViews.setViewVisibility(R.id.widget_action_select_car, View.GONE);
        remoteViews.setContentDescription(R.id.widget_header,
                localizedContext.getString(R.string.widget_content_desc_open_car, carName));

        remoteViews.setOnClickPendingIntent(R.id.widget_header,
                openCarPendingIntent(appWidgetId, snapshot.carId()));
        remoteViews.setOnClickPendingIntent(R.id.widget_action_refueling,
                addRefuelingPendingIntent(appWidgetId, snapshot.carId()));
        remoteViews.setOnClickPendingIntent(R.id.widget_action_expense,
                addExpensePendingIntent(appWidgetId, snapshot.carId()));

        remoteViews.setTextViewText(R.id.widget_last_refueling_value,
                formatLastRefueling(snapshot.lastRefueling()));

        String consumption = formatter.formatConsumption(snapshot.consumption());
        remoteViews.setTextViewText(R.id.widget_consumption_value, consumption != null
                ? consumption
                : localizedContext.getString(R.string.widget_no_consumption));

        List<String> dueReminders = snapshot.dueReminders();
        remoteViews.setTextViewText(R.id.widget_reminders,
                formatter.formatDueReminders(dueReminders,
                        localizedContext.getString(R.string.widget_no_due_reminders),
                        localizedContext.getString(R.string.widget_reminder_due_plural)));
        remoteViews.setViewVisibility(R.id.widget_due_reminders_label,
                dueReminders.isEmpty() ? View.GONE : View.VISIBLE);
        remoteViews.setViewVisibility(R.id.widget_reminders,
                dueReminders.isEmpty() ? View.GONE : View.VISIBLE);
        if (dueReminders.isEmpty()) {
            remoteViews.setInt(R.id.widget_reminders, "setTextColor",
                    ContextCompat.getColor(localizedContext, R.color.widget_on_surface_variant));
        } else {
            remoteViews.setInt(R.id.widget_reminders, "setBackgroundResource",
                    R.drawable.widget_reminder_background);
            remoteViews.setInt(R.id.widget_reminders, "setTextColor",
                    ContextCompat.getColor(localizedContext, R.color.widget_on_reminder));
        }
    }

    private void bindUnavailable(RemoteViews remoteViews, int appWidgetId,
                                 WidgetSnapshot snapshot) {
        boolean noCar = snapshot.status() == WidgetSnapshot.Status.NO_CAR;
        String title = localizedContext.getString(noCar
                ? R.string.widget_no_car
                : R.string.widget_car_unavailable);

        remoteViews.setTextViewText(R.id.widget_title, title);
        if (!noCar && !snapshot.carName().isEmpty()) {
            remoteViews.setTextViewText(R.id.widget_subtitle, snapshot.carName());
            remoteViews.setViewVisibility(R.id.widget_subtitle, View.VISIBLE);
        } else {
            remoteViews.setViewVisibility(R.id.widget_subtitle, View.GONE);
        }
        remoteViews.setViewVisibility(R.id.widget_content, View.GONE);
        remoteViews.setViewVisibility(R.id.widget_action_select_car, View.VISIBLE);
        remoteViews.setContentDescription(R.id.widget_header, title);

        remoteViews.setOnClickPendingIntent(R.id.widget_header,
                openAppPendingIntent(appWidgetId));
        remoteViews.setOnClickPendingIntent(R.id.widget_action_select_car,
                configurePendingIntent(appWidgetId));
    }

    private String formatLastRefueling(@Nullable WidgetSnapshot.LastRefueling lastRefueling) {
        if (lastRefueling == null) {
            return localizedContext.getString(R.string.widget_no_refueling);
        }
        return formatter.formatDate(lastRefueling.date())
                + "\n"
                + formatter.formatMileage(lastRefueling.mileage())
                + " · "
                + formatter.formatVolume(lastRefueling.volume())
                + " · "
                + formatter.formatAmount(lastRefueling.amount());
    }

    private PendingIntent openCarPendingIntent(int appWidgetId, long carId) {
        Bundle arguments = new Bundle();
        arguments.putLong(DataFragment.EXTRA_CAR_ID, carId);
        Intent intent = new Intent(context, MainActivity.class);
        intent.putExtra(MainActivity.INTENT_EXTRA_FRAGMENT, DataFragment.class.getName());
        intent.putExtra(MainActivity.INTENT_EXTRA_ARGUMENTS, arguments);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return pendingIntent(intent, appWidgetId, ACTION_OPEN_CAR);
    }

    private PendingIntent openAppPendingIntent(int appWidgetId) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return pendingIntent(intent, appWidgetId, ACTION_OPEN_APP);
    }

    private PendingIntent addRefuelingPendingIntent(int appWidgetId, long carId) {
        Intent intent = new Intent(context, DataDetailActivity.class);
        intent.putExtra(DataDetailActivity.EXTRA_EDIT,
                DataDetailActivity.EXTRA_EDIT_REFUELING);
        intent.putExtra(AbstractDataDetailFragment.EXTRA_CAR_ID, carId);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return pendingIntent(intent, appWidgetId, ACTION_ADD_REFUELING);
    }

    private PendingIntent addExpensePendingIntent(int appWidgetId, long carId) {
        Intent intent = new Intent(context, DataDetailActivity.class);
        intent.putExtra(DataDetailActivity.EXTRA_EDIT, DataDetailActivity.EXTRA_EDIT_OTHER);
        intent.putExtra(AbstractDataDetailFragment.EXTRA_CAR_ID, carId);
        intent.putExtra(DataDetailOtherFragment.EXTRA_OTHER_TYPE,
                DataDetailOtherFragment.EXTRA_OTHER_TYPE_EXPENDITURE);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return pendingIntent(intent, appWidgetId, ACTION_ADD_EXPENSE);
    }

    private PendingIntent configurePendingIntent(int appWidgetId) {
        Intent intent = WidgetConfigActivity.createIntent(context, appWidgetId);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return pendingIntent(intent, appWidgetId, ACTION_CONFIGURE);
    }

    private PendingIntent pendingIntent(Intent intent, int appWidgetId, int action) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(context, requestCodeFor(appWidgetId, action),
                intent, flags);
    }

    static int requestCodeFor(int appWidgetId, int action) {
        if (appWidgetId < 0) {
            throw new IllegalArgumentException("appWidgetId must be >= 0");
        }
        if (action < 0 || action >= ACTIONS_PER_WIDGET) {
            throw new IllegalArgumentException("Unknown action: " + action);
        }
        return appWidgetId * ACTIONS_PER_WIDGET + action;
    }

    static LayoutVariant chooseVariant(@Nullable Bundle options) {
        if (options == null) {
            return LayoutVariant.COMPACT;
        }
        int minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
        return chooseVariant(minWidth, minHeight);
    }

    static LayoutVariant chooseVariant(int minWidthDp, int minHeightDp) {
        return minWidthDp >= WIDE_MIN_WIDTH_DP && minHeightDp >= WIDE_MIN_HEIGHT_DP
                ? LayoutVariant.WIDE
                : LayoutVariant.COMPACT;
    }

    private static int layoutFor(LayoutVariant variant) {
        return variant == LayoutVariant.WIDE
                ? R.layout.widget_car_wide
                : R.layout.widget_car_compact;
    }
}
