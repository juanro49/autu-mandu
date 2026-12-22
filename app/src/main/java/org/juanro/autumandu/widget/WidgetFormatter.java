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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.juanro.autumandu.FuelConsumption;
import org.juanro.autumandu.Preferences;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Formats widget values using the app preferences and the selected locale.
 */
public final class WidgetFormatter {
    private static final String NUMBER_WITH_UNIT_FORMAT = "%.2f %s";

    private final String unitDistance;
    private final String unitVolume;
    private final String unitCurrency;
    private final FuelConsumption.Type consumptionType;
    private final Locale locale;
    private final DateTimeFormatter dateFormatter;

    public WidgetFormatter(@NonNull Preferences preferences) {
        this(preferences.getUnitDistance(), preferences.getUnitVolume(), preferences.getUnitCurrency(),
                FuelConsumption.Type.fromId(preferences.getUnitFuelConsumption()),
                resolveLocale(preferences.getLanguage()));
    }

    WidgetFormatter(@NonNull String unitDistance, @NonNull String unitVolume,
                    @NonNull String unitCurrency, @NonNull FuelConsumption.Type consumptionType,
                    @NonNull Locale locale) {
        this.unitDistance = Objects.requireNonNull(unitDistance, "unitDistance");
        this.unitVolume = Objects.requireNonNull(unitVolume, "unitVolume");
        this.unitCurrency = Objects.requireNonNull(unitCurrency, "unitCurrency");
        this.consumptionType = Objects.requireNonNull(consumptionType, "consumptionType");
        this.locale = Objects.requireNonNull(locale, "locale");
        this.dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale);
    }

    private static Locale resolveLocale(@Nullable String languageTag) {
        if (languageTag == null || languageTag.trim().isEmpty()) {
            return Locale.getDefault();
        }
        Locale locale = Locale.forLanguageTag(languageTag.replace('_', '-'));
        return locale.getLanguage().isEmpty() ? Locale.getDefault() : locale;
    }

    @NonNull
    public String formatDate(@NonNull Date date) {
        return dateFormatter.format(date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
    }

    @NonNull
    public String formatMileage(int mileage) {
        return String.format(locale, "%d %s", mileage, unitDistance);
    }

    @NonNull
    public String formatVolume(float volume) {
        return String.format(locale, NUMBER_WITH_UNIT_FORMAT, volume, unitVolume);
    }

    @NonNull
    public String formatAmount(float amount) {
        return String.format(locale, NUMBER_WITH_UNIT_FORMAT, amount, unitCurrency);
    }

    @Nullable
    public String formatConsumption(@Nullable Float consumption) {
        if (consumption == null) {
            return null;
        }
        return String.format(locale, NUMBER_WITH_UNIT_FORMAT, consumption, getConsumptionUnitLabel());
    }

    @NonNull
    public String getConsumptionUnitLabel() {
        return switch (consumptionType) {
            case DIST_FOR_VOL -> String.format(locale, "%s/%s", unitDistance, unitVolume);
            case VOL_FOR_DIST -> String.format(locale, "%s/100%s", unitVolume, unitDistance);
            case MPG_UK -> "mpg (UK)";
            case MPG_US -> "mpg (US)";
        };
    }

    /**
     * Returns the reminder title for a single due reminder or a localized summary for multiple ones.
     */
    @NonNull
    public String formatDueReminders(@NonNull List<String> titles, @NonNull String noRemindersText,
                                     @NonNull String multipleRemindersFormat) {
        if (titles.isEmpty()) {
            return noRemindersText;
        }
        if (titles.size() == 1) {
            return titles.get(0);
        }
        return String.format(locale, multipleRemindersFormat, titles.size());
    }
}
