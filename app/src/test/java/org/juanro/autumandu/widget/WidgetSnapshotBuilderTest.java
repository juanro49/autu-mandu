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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.juanro.autumandu.Preferences;
import org.juanro.autumandu.model.dao.CarDao;
import org.juanro.autumandu.model.dao.RefuelingDao;
import org.juanro.autumandu.model.dao.ReminderDao;
import org.juanro.autumandu.model.dto.RefuelingWithDetails;
import org.juanro.autumandu.model.dto.ReminderWithCar;
import org.juanro.autumandu.model.entity.Car;
import org.juanro.autumandu.model.entity.Refueling;
import org.juanro.autumandu.model.entity.Reminder;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Date;
import java.util.List;

public class WidgetSnapshotBuilderTest {
    @Mock
    private CarDao carDao;
    @Mock
    private RefuelingDao refuelingDao;
    @Mock
    private ReminderDao reminderDao;
    @Mock
    private Preferences preferences;
    @Mock
    private WidgetSnapshotBuilder.ReminderEvaluator reminderEvaluator;

    private AutoCloseable closeable;
    private WidgetSnapshotBuilder builder;

    @Before
    public void setUp() {
        closeable = MockitoAnnotations.openMocks(this);
        builder = new WidgetSnapshotBuilder(carDao, refuelingDao, reminderDao,
                preferences, reminderEvaluator);
    }

    @After
    public void tearDown() throws Exception {
        if (closeable != null) {
            closeable.close();
        }
    }

    @Test
    public void build_withoutConfiguredDefaultCar_returnsNoCar() {
        when(preferences.getDefaultCar()).thenReturn(0L);

        WidgetSnapshot snapshot = builder.build(0);

        assertEquals(WidgetSnapshot.Status.NO_CAR, snapshot.status());
        verifyNoInteractions(carDao, refuelingDao, reminderDao);
    }

    @Test
    public void build_requestedCarMissing_returnsCarUnavailable() {
        when(carDao.getById(7)).thenReturn(null);

        WidgetSnapshot snapshot = builder.build(7);

        assertEquals(WidgetSnapshot.Status.CAR_UNAVAILABLE, snapshot.status());
        assertEquals(7, snapshot.carId());
        assertEquals("", snapshot.carName());
        verifyNoInteractions(refuelingDao, reminderDao);
    }

    @Test
    public void build_suspendedCar_returnsCarUnavailable() {
        Car car = car(5, "Golf", 0xFF112233);
        car.setSuspendedSince(new Date(1_700_000_000_000L));
        when(carDao.getById(5)).thenReturn(car);

        WidgetSnapshot snapshot = builder.build(5);

        assertEquals(WidgetSnapshot.Status.CAR_UNAVAILABLE, snapshot.status());
        assertEquals("Golf", snapshot.carName());
        assertEquals(0xFF112233, snapshot.carColor());
        verifyNoInteractions(refuelingDao, reminderDao);
    }

    @Test
    public void build_usesDefaultCarAndHandlesNoRefuelings() {
        Car car = car(5, "Golf", 0xFF112233);
        when(preferences.getDefaultCar()).thenReturn(5L);
        when(carDao.getById(5)).thenReturn(car);
        when(refuelingDao.getLastForCar(5)).thenReturn(null);
        when(reminderDao.getByCarIdWithCar(5)).thenReturn(List.of());

        WidgetSnapshot snapshot = builder.build(0);

        assertEquals(WidgetSnapshot.Status.READY, snapshot.status());
        assertTrue(snapshot.isReady());
        assertEquals(5, snapshot.carId());
        assertEquals("Golf", snapshot.carName());
        assertEquals(0xFF112233, snapshot.carColor());
        assertNull(snapshot.lastRefueling());
        assertNull(snapshot.consumption());
        assertTrue(snapshot.dueReminders().isEmpty());
    }

    @Test
    public void build_mapsLastRefuelingAndLatestConsumption() {
        Date lastDate = new Date(1_700_000_000_000L);
        Car car = car(5, "Golf", 0xFF112233);
        Refueling last = new Refueling();
        last.setDate(lastDate);
        last.setMileage(1500);
        last.setVolume(40f);
        last.setPrice(64f);

        when(carDao.getById(5)).thenReturn(car);
        when(refuelingDao.getLastForCar(5)).thenReturn(last);
        when(refuelingDao.getWithDetailsForCar(5)).thenReturn(List.of(
                refuelingWithDetails(2, new Date(2_000), 1500, 40f),
                refuelingWithDetails(1, new Date(1_000), 1000, 40f)));
        when(reminderDao.getByCarIdWithCar(5)).thenReturn(List.of());
        when(preferences.getUnitFuelConsumption()).thenReturn(0);
        when(preferences.isAutoGuessMissingDataEnabled()).thenReturn(false);

        WidgetSnapshot snapshot = builder.build(5);

        assertEquals(WidgetSnapshot.Status.READY, snapshot.status());
        WidgetSnapshot.LastRefueling result = snapshot.lastRefueling();
        assertEquals(lastDate, result.date());
        assertEquals(1500, result.mileage());
        assertEquals(40f, result.volume(), 0f);
        assertEquals(64f, result.amount(), 0f);
        assertEquals(8f, snapshot.consumption(), 0.001f);
    }

    @Test
    public void build_withOnlyOneRefueling_hasNoConsumption() {
        Car car = car(5, "Golf", 0xFF112233);
        Refueling last = new Refueling();
        last.setDate(new Date(1_000));
        last.setMileage(1500);
        last.setVolume(40f);
        last.setPrice(64f);

        when(carDao.getById(5)).thenReturn(car);
        when(refuelingDao.getLastForCar(5)).thenReturn(last);
        when(refuelingDao.getWithDetailsForCar(5)).thenReturn(
                List.of(refuelingWithDetails(1, new Date(1_000), 1500, 40f)));
        when(reminderDao.getByCarIdWithCar(5)).thenReturn(List.of());
        when(preferences.getUnitFuelConsumption()).thenReturn(0);
        when(preferences.isAutoGuessMissingDataEnabled()).thenReturn(false);

        WidgetSnapshot snapshot = builder.build(5);

        assertEquals(WidgetSnapshot.Status.READY, snapshot.status());
        assertNull(snapshot.consumption());
    }

    @Test
    public void build_filtersDismissedSnoozedAndNotDueReminders() {
        Car car = car(5, "Golf", 0xFF112233);
        ReminderWithCar due = reminderWithCar("Oil change", false);
        ReminderWithCar secondDue = reminderWithCar("Tire rotation", false);
        ReminderWithCar dismissed = reminderWithCar("Insurance", true);
        ReminderWithCar snoozed = reminderWithCar("Inspection", false);
        ReminderWithCar notDue = reminderWithCar("Brake fluid", false);

        when(carDao.getById(5)).thenReturn(car);
        when(refuelingDao.getLastForCar(5)).thenReturn(null);
        when(reminderDao.getByCarIdWithCar(5)).thenReturn(
                List.of(due, secondDue, dismissed, snoozed, notDue));
        when(reminderEvaluator.isSnoozed(due)).thenReturn(false);
        when(reminderEvaluator.isDue(due)).thenReturn(true);
        when(reminderEvaluator.isSnoozed(secondDue)).thenReturn(false);
        when(reminderEvaluator.isDue(secondDue)).thenReturn(true);
        when(reminderEvaluator.isSnoozed(snoozed)).thenReturn(true);
        when(reminderEvaluator.isSnoozed(notDue)).thenReturn(false);
        when(reminderEvaluator.isDue(notDue)).thenReturn(false);

        WidgetSnapshot snapshot = builder.build(5);

        assertEquals(List.of("Oil change", "Tire rotation"), snapshot.dueReminders());
        assertEquals(2, snapshot.getDueReminderCount());
        assertEquals("Oil change", snapshot.getFirstDueReminder());
        verify(reminderEvaluator, never()).isSnoozed(dismissed);
        verify(reminderEvaluator, never()).isDue(snoozed);
    }

    @Test
    public void build_handlesNullDaoListsSafely() {
        Car car = car(5, "Golf", 0xFF112233);
        Refueling last = new Refueling();
        last.setDate(new Date(1_000));
        last.setMileage(1500);
        last.setVolume(40f);
        last.setPrice(64f);

        when(carDao.getById(5)).thenReturn(car);
        when(refuelingDao.getLastForCar(5)).thenReturn(last);
        when(refuelingDao.getWithDetailsForCar(5)).thenReturn(null);
        when(reminderDao.getByCarIdWithCar(5)).thenReturn(null);

        WidgetSnapshot snapshot = builder.build(5);

        assertEquals(WidgetSnapshot.Status.READY, snapshot.status());
        assertNull(snapshot.consumption());
        assertTrue(snapshot.dueReminders().isEmpty());
    }

    private static Car car(long id, String name, int color) {
        Car car = new Car(name, color, 0, null, 0, 4);
        car.setId(id);
        return car;
    }

    private static ReminderWithCar reminderWithCar(String title, boolean dismissed) {
        Reminder reminder = new Reminder();
        reminder.setTitle(title);
        reminder.setNotificationDismissed(dismissed);
        return new ReminderWithCar(reminder, "Golf");
    }

    private static RefuelingWithDetails refuelingWithDetails(long id, Date date, int mileage,
                                                              float volume) {
        return new RefuelingWithDetails(id, date, mileage, volume, volume * 1.6f, false, "",
                1, 1, 5, 0, 0, 1, "Gasoline", "GASOLINE", "Station", "Golf",
                0xFF112233, 0, null, 0, 4);
    }
}
