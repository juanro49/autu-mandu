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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.juanro.autumandu.FuelConsumption;
import org.juanro.autumandu.Preferences;
import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WidgetFormatterTest {
    @Test
    public void formatsValuesWithConfiguredUnits() {
        WidgetFormatter formatter = new WidgetFormatter("km", "l", "EUR",
                FuelConsumption.Type.VOL_FOR_DIST, Locale.US);

        assertEquals("1234 km", formatter.formatMileage(1234));
        assertEquals("42.50 l", formatter.formatVolume(42.5f));
        assertEquals("75.25 EUR", formatter.formatAmount(75.25f));
        assertEquals("8.00 l/100km", formatter.formatConsumption(8f));
        assertNull(formatter.formatConsumption(null));
    }

    @Test
    public void formatsDecimalsWithLocale() {
        WidgetFormatter formatter = new WidgetFormatter("mi", "gal", "USD",
                FuelConsumption.Type.VOL_FOR_DIST, Locale.GERMANY);

        assertEquals("42,50 gal", formatter.formatVolume(42.5f));
        assertEquals("75,25 USD", formatter.formatAmount(75.25f));
    }

    @Test
    public void consumptionUnitLabel_matchesSelectedType() {
        assertEquals("km/l", new WidgetFormatter("km", "l", "EUR",
                FuelConsumption.Type.DIST_FOR_VOL, Locale.US).getConsumptionUnitLabel());
        assertEquals("l/100km", new WidgetFormatter("km", "l", "EUR",
                FuelConsumption.Type.VOL_FOR_DIST, Locale.US).getConsumptionUnitLabel());
        assertEquals("mpg (UK)", new WidgetFormatter("mi", "gal", "GBP",
                FuelConsumption.Type.MPG_UK, Locale.UK).getConsumptionUnitLabel());
        assertEquals("mpg (US)", new WidgetFormatter("mi", "gal", "USD",
                FuelConsumption.Type.MPG_US, Locale.US).getConsumptionUnitLabel());
    }

    @Test
    public void formatsDateWithLocale() {
        Instant instant = Instant.parse("2026-12-22T12:00:00Z");
        Date date = Date.from(instant);
        WidgetFormatter formatter = new WidgetFormatter("km", "l", "EUR",
                FuelConsumption.Type.VOL_FOR_DIST, Locale.US);
        String expected = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
                .withLocale(Locale.US)
                .format(LocalDate.ofInstant(instant, ZoneId.systemDefault()));

        assertEquals(expected, formatter.formatDate(date));
    }

    @Test
    public void readsPreferencesForUnitsCurrencyTypeAndLanguage() {
        Preferences preferences = mock(Preferences.class);
        when(preferences.getUnitDistance()).thenReturn("mi");
        when(preferences.getUnitVolume()).thenReturn("gal");
        when(preferences.getUnitCurrency()).thenReturn("USD");
        when(preferences.getUnitFuelConsumption()).thenReturn(2);
        when(preferences.getLanguage()).thenReturn("en-US");

        WidgetFormatter formatter = new WidgetFormatter(preferences);

        assertEquals("mpg (UK)", formatter.getConsumptionUnitLabel());
        assertEquals("42.50 gal", formatter.formatVolume(42.5f));
        assertEquals("75.25 USD", formatter.formatAmount(75.25f));
    }

    @Test
    public void formatDueReminders_handlesEmptySingleAndMultiple() {
        WidgetFormatter formatter = new WidgetFormatter("km", "l", "EUR",
                FuelConsumption.Type.VOL_FOR_DIST, Locale.GERMANY);

        assertEquals("No hay recordatorios vencidos",
                formatter.formatDueReminders(List.of(), "No hay recordatorios vencidos",
                        "%1$d recordatorios vencidos"));
        assertEquals("Cambio de aceite",
                formatter.formatDueReminders(List.of("Cambio de aceite"),
                        "No hay recordatorios vencidos", "%1$d recordatorios vencidos"));
        assertEquals("3 recordatorios vencidos",
                formatter.formatDueReminders(List.of("A", "B", "C"),
                        "No hay recordatorios vencidos", "%1$d recordatorios vencidos"));
    }
}
