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
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class WidgetSnapshotTest {
    @Test
    public void noCar_hasExplicitEmptyState() {
        WidgetSnapshot snapshot = WidgetSnapshot.noCar();

        assertEquals(WidgetSnapshot.Status.NO_CAR, snapshot.status());
        assertEquals(0, snapshot.carId());
        assertEquals("", snapshot.carName());
        assertNull(snapshot.lastRefueling());
        assertNull(snapshot.consumption());
        assertTrue(snapshot.dueReminders().isEmpty());
        assertEquals(0, snapshot.getDueReminderCount());
        assertNull(snapshot.getFirstDueReminder());
    }

    @Test
    public void carUnavailable_preservesKnownCarInformation() {
        WidgetSnapshot snapshot = WidgetSnapshot.carUnavailable(7, "Golf", 0xFF123456);

        assertEquals(WidgetSnapshot.Status.CAR_UNAVAILABLE, snapshot.status());
        assertEquals(7, snapshot.carId());
        assertEquals("Golf", snapshot.carName());
        assertEquals(0xFF123456, snapshot.carColor());
        assertNull(snapshot.lastRefueling());
        assertNull(snapshot.consumption());
    }

    @Test
    public void dueReminders_areCopiedDefensively() {
        List<String> source = new ArrayList<>();
        source.add("Oil change");

        WidgetSnapshot snapshot = new WidgetSnapshot(WidgetSnapshot.Status.READY, 5, "Golf",
                0, null, null, source);
        source.add("Tires");

        assertEquals(List.of("Oil change"), snapshot.dueReminders());
        assertEquals("Oil change", snapshot.getFirstDueReminder());
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.dueReminders().add("Insurance"));
    }

    @Test
    public void lastRefueling_dateIsCopiedDefensively() {
        Date date = new Date(1_700_000_000_000L);
        WidgetSnapshot.LastRefueling refueling = new WidgetSnapshot.LastRefueling(date, 1000, 40f, 60f);
        date.setTime(0);

        assertEquals(1_700_000_000_000L, refueling.date().getTime());
        refueling.date().setTime(0);
        assertEquals(1_700_000_000_000L, refueling.date().getTime());
    }
}
