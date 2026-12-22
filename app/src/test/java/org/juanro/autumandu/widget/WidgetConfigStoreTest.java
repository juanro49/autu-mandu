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
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class WidgetConfigStoreTest {
    private SharedPreferences preferences;
    private SharedPreferences.Editor editor;
    private WidgetConfigStore store;

    @Before
    public void setUp() {
        preferences = mock(SharedPreferences.class);
        editor = mock(SharedPreferences.Editor.class);
        when(preferences.edit()).thenReturn(editor);
        when(editor.putLong(anyString(), anyLong())).thenReturn(editor);
        when(editor.remove(anyString())).thenReturn(editor);
        store = new WidgetConfigStore(preferences);
    }

    @Test
    public void saveCarId_storesValueForWidget() {
        store.saveCarId(42, 7L);

        verify(editor).putLong("car_id_42", 7L);
        verify(editor).apply();
    }

    @Test
    public void saveCarId_acceptsUseDefaultCar() {
        store.saveCarId(42, WidgetConfigStore.USE_DEFAULT_CAR);

        verify(editor).putLong("car_id_42", WidgetConfigStore.USE_DEFAULT_CAR);
        verify(editor).apply();
    }

    @Test
    public void saveCarId_rejectsNegativeCarId() {
        assertThrows(IllegalArgumentException.class, () -> store.saveCarId(42, -1L));
        verify(preferences, never()).edit();
    }

    @Test
    public void getCarId_returnsStoredValueOrDefault() {
        when(preferences.getLong("car_id_42", WidgetConfigStore.USE_DEFAULT_CAR)).thenReturn(7L);

        assertEquals(7L, store.getCarId(42));
        verify(preferences).getLong("car_id_42", WidgetConfigStore.USE_DEFAULT_CAR);
    }

    @Test
    public void hasCarId_checksStoredEntry() {
        when(preferences.contains("car_id_42")).thenReturn(true);

        assertTrue(store.hasCarId(42));
    }

    @Test
    public void removeCarId_removesEntry() {
        store.removeCarId(42);

        verify(editor).remove("car_id_42");
        verify(editor).apply();
    }

    @Test
    public void removeCarIds_removesAllEntriesInSingleEdit() {
        store.removeCarIds(new int[]{1, 2, 3});

        verify(editor).remove("car_id_1");
        verify(editor).remove("car_id_2");
        verify(editor).remove("car_id_3");
        verify(editor, times(1)).apply();
    }

    @Test
    public void removeCarIds_withEmptyArrayDoesNothing() {
        store.removeCarIds(new int[0]);

        verify(preferences, never()).edit();
    }

    @Test
    public void cleanupOrphans_removesOnlyInactiveWidgetEntries() {
        Map<String, Object> entries = new HashMap<>();
        entries.put("car_id_1", 10L);
        entries.put("car_id_2", WidgetConfigStore.USE_DEFAULT_CAR);
        entries.put("car_id_invalid", 3L);
        entries.put("unrelated", true);
        when(preferences.getAll()).thenAnswer(invocation -> entries);

        store.cleanupOrphans(new int[]{1});

        verify(editor).remove("car_id_2");
        verify(editor, never()).remove("car_id_1");
        verify(editor, never()).remove("car_id_invalid");
        verify(editor, never()).remove("unrelated");
        verify(editor).apply();
    }

    @Test
    public void cleanupOrphans_withNoOrphansDoesNotEdit() {
        Map<String, Object> entries = new HashMap<>();
        entries.put("car_id_1", 10L);
        when(preferences.getAll()).thenAnswer(invocation -> entries);

        store.cleanupOrphans(new int[]{1, 2});

        verify(preferences, never()).edit();
    }
}
