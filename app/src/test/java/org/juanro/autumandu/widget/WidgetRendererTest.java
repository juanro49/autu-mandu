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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.appwidget.AppWidgetManager;
import android.os.Bundle;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class WidgetRendererTest {
    @Test
    public void chooseVariant_withoutOptionsDefaultsToCompact() {
        assertEquals(WidgetRenderer.LayoutVariant.COMPACT, WidgetRenderer.chooseVariant(null));
    }

    @Test
    public void chooseVariant_readsMinSizeFromOptions() {
        Bundle options = mock(Bundle.class);
        when(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)).thenReturn(250);
        when(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)).thenReturn(110);

        assertEquals(WidgetRenderer.LayoutVariant.WIDE, WidgetRenderer.chooseVariant(options));
    }

    @Test
    public void chooseVariant_requiresBothDimensionsForWide() {
        assertEquals(WidgetRenderer.LayoutVariant.COMPACT, WidgetRenderer.chooseVariant(250, 100));
        assertEquals(WidgetRenderer.LayoutVariant.COMPACT, WidgetRenderer.chooseVariant(200, 110));
        assertEquals(WidgetRenderer.LayoutVariant.WIDE, WidgetRenderer.chooseVariant(250, 110));
    }

    @Test
    public void requestCodeFor_isUniquePerWidgetAndAction() {
        Set<Integer> codes = new HashSet<>();
        for (int appWidgetId = 1; appWidgetId <= 10; appWidgetId++) {
            for (int action = 0; action < WidgetRenderer.ACTIONS_PER_WIDGET; action++) {
                int code = WidgetRenderer.requestCodeFor(appWidgetId, action);
                assertTrue(codes.add(code));
            }
        }
        assertEquals(10 * WidgetRenderer.ACTIONS_PER_WIDGET, codes.size());
    }

    @Test
    public void requestCodeFor_rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> WidgetRenderer.requestCodeFor(-1, WidgetRenderer.ACTION_OPEN_CAR));
        assertThrows(IllegalArgumentException.class,
                () -> WidgetRenderer.requestCodeFor(1, -1));
        assertThrows(IllegalArgumentException.class,
                () -> WidgetRenderer.requestCodeFor(1, WidgetRenderer.ACTIONS_PER_WIDGET));
    }
}
