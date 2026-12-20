/*
 * Copyright 2013 Jan Kühle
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

package org.juanro.autumandu.gui.dialog;

import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.datepicker.MaterialDatePicker;

public class DatePickerDialogFragment extends Fragment {
    public static final String REQUEST_KEY = "org.juanro.autumandu.DATE_PICKER_DIALOG_REQUEST";
    public static final String RESULT_DATE = "date";
    public static final String RESULT_REQUEST_CODE = "request_code";

    private static final String ARG_DATE = "date";
    private static final String ARG_REQUEST_CODE = "request_code";
    private static final String PICKER_TAG = "autumandu_date_picker";

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    public static DatePickerDialogFragment newInstance(int requestCode, Date date) {
        DatePickerDialogFragment f = new DatePickerDialogFragment();

        Bundle args = new Bundle();
        args.putLong(ARG_DATE, date.getTime());
        args.putInt(ARG_REQUEST_CODE, requestCode);
        f.setArguments(args);
        return f;
    }

    public void show(@NonNull FragmentManager fragmentManager, @Nullable String tag) {
        fragmentManager.beginTransaction().add(this, tag).commit();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Bundle args = requireArguments();
        long dateMillis = args.getLong(ARG_DATE);
        int requestCode = args.getInt(ARG_REQUEST_CODE);

        FragmentManager fm = getChildFragmentManager();
        Fragment existingPicker = fm.findFragmentByTag(PICKER_TAG);

        if (existingPicker instanceof MaterialDatePicker<?>) {
            @SuppressWarnings("unchecked")
            MaterialDatePicker<Long> restoredPicker = (MaterialDatePicker<Long>) existingPicker;
            attachListeners(restoredPicker, requestCode);
        } else {
            Calendar local = Calendar.getInstance();
            local.setTimeInMillis(dateMillis);

            long utcSelection = localDateToUtcMillis(
                    local.get(Calendar.YEAR),
                    local.get(Calendar.MONTH),
                    local.get(Calendar.DAY_OF_MONTH));

            MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                    .setSelection(utcSelection)
                    .build();
            attachListeners(picker, requestCode);
            picker.show(fm, PICKER_TAG);
        }
    }

    private void attachListeners(@NonNull MaterialDatePicker<Long> picker, int requestCode) {
        picker.clearOnPositiveButtonClickListeners();
        picker.clearOnNegativeButtonClickListeners();
        picker.clearOnCancelListeners();
        picker.clearOnDismissListeners();

        picker.addOnPositiveButtonClickListener(selection -> {
            Bundle result = new Bundle();
            result.putLong(RESULT_DATE, utcMillisToLocalDateMillis(selection));
            result.putInt(RESULT_REQUEST_CODE, requestCode);
            getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
        });
        picker.addOnNegativeButtonClickListener(v -> dismissWrapper());
        picker.addOnCancelListener(dialog -> dismissWrapper());
        picker.addOnDismissListener(dialog -> dismissWrapper());
    }

    private void dismissWrapper() {
        if (isAdded()) {
            getParentFragmentManager().beginTransaction()
                    .remove(this)
                    .commitAllowingStateLoss();
        }
    }

    private static long localDateToUtcMillis(int year, int month, int dayOfMonth) {
        Calendar utc = Calendar.getInstance(UTC);
        utc.clear();
        utc.set(year, month, dayOfMonth);
        return utc.getTimeInMillis();
    }

    private static long utcMillisToLocalDateMillis(long utcMillis) {
        Calendar utc = Calendar.getInstance(UTC);
        utc.setTimeInMillis(utcMillis);

        Calendar local = Calendar.getInstance();
        local.clear();
        local.set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH));
        return local.getTimeInMillis();
    }
}
