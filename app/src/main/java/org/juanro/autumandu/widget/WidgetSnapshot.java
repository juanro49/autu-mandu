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

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * Immutable data snapshot used to render a car widget.
 */
public record WidgetSnapshot(
        @NonNull Status status,
        long carId,
        @NonNull String carName,
        int carColor,
        @Nullable LastRefueling lastRefueling,
        @Nullable Float consumption,
        @NonNull List<String> dueReminders
) {
    public enum Status {
        NO_CAR,
        CAR_UNAVAILABLE,
        READY
    }

    public record LastRefueling(@NonNull Date date, int mileage, float volume, float amount) {
        public LastRefueling {
            date = new Date(Objects.requireNonNull(date, "date").getTime());
        }

        @Override
        @NonNull
        public Date date() {
            return new Date(date.getTime());
        }
    }

    public WidgetSnapshot {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(carName, "carName");
        dueReminders = List.copyOf(Objects.requireNonNull(dueReminders, "dueReminders"));
    }

    @NonNull
    public static WidgetSnapshot noCar() {
        return new WidgetSnapshot(Status.NO_CAR, 0, "", 0, null, null, List.of());
    }

    @NonNull
    public static WidgetSnapshot carUnavailable(long carId, @Nullable String carName, int carColor) {
        return new WidgetSnapshot(Status.CAR_UNAVAILABLE, carId, carName == null ? "" : carName,
                carColor, null, null, List.of());
    }

    public boolean isReady() {
        return status == Status.READY;
    }

    public int getDueReminderCount() {
        return dueReminders.size();
    }

    @Nullable
    public String getFirstDueReminder() {
        return dueReminders.isEmpty() ? null : dueReminders.iterator().next();
    }
}
