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

import androidx.annotation.NonNull;

import org.juanro.autumandu.FuelConsumption;
import org.juanro.autumandu.Preferences;
import org.juanro.autumandu.data.query.ReminderQueries;
import org.juanro.autumandu.model.AutuManduDatabase;
import org.juanro.autumandu.model.dao.CarDao;
import org.juanro.autumandu.model.dao.RefuelingDao;
import org.juanro.autumandu.model.dao.ReminderDao;
import org.juanro.autumandu.model.dto.BalancedRefueling;
import org.juanro.autumandu.model.dto.RefuelingWithDetails;
import org.juanro.autumandu.model.dto.ReminderWithCar;
import org.juanro.autumandu.model.entity.Car;
import org.juanro.autumandu.model.entity.Refueling;
import org.juanro.autumandu.model.entity.Reminder;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the immutable data snapshot for a car widget from the local database.
 */
public final class WidgetSnapshotBuilder {
    interface ReminderEvaluator {
        boolean isDue(@NonNull ReminderWithCar reminder);

        boolean isSnoozed(@NonNull ReminderWithCar reminder);
    }

    private static final class ReminderQueriesEvaluator implements ReminderEvaluator {
        private final Context context;

        ReminderQueriesEvaluator(@NonNull Context context) {
            this.context = context.getApplicationContext();
        }

        @Override
        public boolean isDue(@NonNull ReminderWithCar reminder) {
            return new ReminderQueries(context, reminder).isDue();
        }

        @Override
        public boolean isSnoozed(@NonNull ReminderWithCar reminder) {
            return new ReminderQueries(context, reminder).isSnoozed();
        }
    }

    private final CarDao carDao;
    private final RefuelingDao refuelingDao;
    private final ReminderDao reminderDao;
    private final Preferences preferences;
    private final ReminderEvaluator reminderEvaluator;

    public WidgetSnapshotBuilder(@NonNull Context context) {
        this(AutuManduDatabase.getInstance(context), new Preferences(context),
                new ReminderQueriesEvaluator(context));
    }

    private WidgetSnapshotBuilder(@NonNull AutuManduDatabase database, @NonNull Preferences preferences,
                                  @NonNull ReminderEvaluator reminderEvaluator) {
        this(database.getCarDao(), database.getRefuelingDao(), database.getReminderDao(),
                preferences, reminderEvaluator);
    }

    WidgetSnapshotBuilder(@NonNull CarDao carDao, @NonNull RefuelingDao refuelingDao,
                          @NonNull ReminderDao reminderDao, @NonNull Preferences preferences,
                          @NonNull ReminderEvaluator reminderEvaluator) {
        this.carDao = carDao;
        this.refuelingDao = refuelingDao;
        this.reminderDao = reminderDao;
        this.preferences = preferences;
        this.reminderEvaluator = reminderEvaluator;
    }

    /**
     * Loads the snapshot for the given car. A non-positive id selects the default car.
     */
    @NonNull
    public WidgetSnapshot build(long requestedCarId) {
        long carId = requestedCarId > 0 ? requestedCarId : preferences.getDefaultCar();
        if (carId <= 0) {
            return WidgetSnapshot.noCar();
        }

        Car car = carDao.getById(carId);
        if (car == null) {
            return WidgetSnapshot.carUnavailable(carId, "", 0);
        }
        if (car.getSuspendedSince() != null) {
            return WidgetSnapshot.carUnavailable(carId, car.getName(), car.getColor());
        }

        Refueling lastRefueling = refuelingDao.getLastForCar(carId);
        WidgetSnapshot.LastRefueling lastRefuelingSnapshot = lastRefueling == null
                ? null
                : new WidgetSnapshot.LastRefueling(lastRefueling.getDate(),
                        lastRefueling.getMileage(), lastRefueling.getVolume(), lastRefueling.getPrice());

        Float consumption = lastRefueling == null ? null : getLatestConsumption(carId);
        List<String> dueReminders = getDueReminderTitles(carId);

        return new WidgetSnapshot(WidgetSnapshot.Status.READY, carId, car.getName(), car.getColor(),
                lastRefuelingSnapshot, consumption, dueReminders);
    }

    private Float getLatestConsumption(long carId) {
        List<RefuelingWithDetails> refuelings = refuelingDao.getWithDetailsForCar(carId);
        if (refuelings == null || refuelings.isEmpty()) {
            return null;
        }

        FuelConsumption.Type consumptionType =
                FuelConsumption.Type.fromId(preferences.getUnitFuelConsumption());
        List<BalancedRefueling> balanced = BalancedRefueling.balance(refuelings, consumptionType,
                preferences.isAutoGuessMissingDataEnabled(), true);

        for (BalancedRefueling refueling : balanced) {
            if (!refueling.isGuessed() && refueling.getConsumption() != null) {
                return refueling.getConsumption();
            }
        }
        return null;
    }

    private List<String> getDueReminderTitles(long carId) {
        List<ReminderWithCar> reminders = reminderDao.getByCarIdWithCar(carId);
        if (reminders == null || reminders.isEmpty()) {
            return List.of();
        }

        List<String> titles = new ArrayList<>();
        for (ReminderWithCar reminderWithCar : reminders) {
            if (reminderWithCar == null || reminderWithCar.reminder() == null) {
                continue;
            }
            Reminder reminder = reminderWithCar.reminder();
            if (reminder.isNotificationDismissed() || reminderEvaluator.isSnoozed(reminderWithCar)) {
                continue;
            }
            if (reminderEvaluator.isDue(reminderWithCar)) {
                titles.add(reminder.getTitle());
            }
        }
        return titles;
    }
}
