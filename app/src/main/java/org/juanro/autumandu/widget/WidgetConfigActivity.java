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

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.juanro.autumandu.Preferences;
import org.juanro.autumandu.R;
import org.juanro.autumandu.model.dao.CarDao;
import org.juanro.autumandu.model.entity.Car;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Lets the user choose the car shown by a widget instance.
 */
@AndroidEntryPoint
public class WidgetConfigActivity extends AppCompatActivity {
    private static final String TAG = "WidgetConfigActivity";

    @Inject
    CarDao carDao;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private int appWidgetId;
    private WidgetConfigStore configStore;
    private ListView listCars;
    private ProgressBar progressBar;
    private List<CarOption> options = List.of();

    @NonNull
    public static Intent createIntent(@NonNull Context context, int appWidgetId) {
        Intent intent = new Intent(context, WidgetConfigActivity.class);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setResult(Activity.RESULT_CANCELED);

        appWidgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        setContentView(R.layout.activity_widget_config);
        if (getWindow() != null) {
            getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        configStore = new WidgetConfigStore(this);
        listCars = findViewById(R.id.list_cars);
        progressBar = findViewById(R.id.progress);
        findViewById(R.id.btn_cancel).setOnClickListener(v -> finish());

        loadCars();
    }

    private void loadCars() {
        long defaultCarId = new Preferences(this).getDefaultCar();
        executor.execute(() -> {
            List<Car> cars = List.of();
            try {
                List<Car> loaded = carDao.getNotSuspended();
                if (loaded != null) {
                    cars = loaded;
                }
            } catch (RuntimeException e) {
                Log.e(TAG, "Error loading cars for widget configuration", e);
            }

            Car defaultCar = null;
            if (defaultCarId > 0) {
                for (Car car : cars) {
                    if (car.getId() != null && car.getId() == defaultCarId) {
                        defaultCar = car;
                        break;
                    }
                }
            }

            final List<Car> loadedCars = cars;
            final Car resolvedDefaultCar = defaultCar;
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                showOptions(loadedCars, resolvedDefaultCar);
            });
        });
    }

    private void showOptions(@NonNull List<Car> cars, Car defaultCar) {
        List<CarOption> loadedOptions = new ArrayList<>();
        String defaultLabel = defaultCar == null
                ? getString(R.string.widget_config_use_default_car)
                : getString(R.string.widget_config_use_default_car_named, defaultCar.getName());
        loadedOptions.add(new CarOption(WidgetConfigStore.USE_DEFAULT_CAR));

        List<String> labels = new ArrayList<>();
        labels.add(defaultLabel);
        for (Car car : cars) {
            if (car.getId() == null) {
                continue;
            }
            loadedOptions.add(new CarOption(car.getId()));
            labels.add(car.getName());
        }
        options = loadedOptions;

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_single_choice, labels);
        listCars.setAdapter(adapter);
        listCars.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

        if (configStore.hasCarId(appWidgetId)) {
            long selectedCarId = configStore.getCarId(appWidgetId);
            for (int i = 0; i < options.size(); i++) {
                if (options.get(i).carId == selectedCarId) {
                    listCars.setItemChecked(i, true);
                    break;
                }
            }
        }

        listCars.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= options.size()) {
                return;
            }
            listCars.setOnItemClickListener(null);
            CarOption selected = options.get(position);
            configStore.saveCarId(appWidgetId, selected.carId);
            requestWidgetUpdate(appWidgetId);
            setResult(Activity.RESULT_OK);
            finish();
        });

        progressBar.setVisibility(View.GONE);
        listCars.setVisibility(View.VISIBLE);
    }

    private void requestWidgetUpdate(int appWidgetId) {
        WidgetUpdateScheduler.requestRefresh(this, appWidgetId);
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
        super.onDestroy();
    }

    private record CarOption(long carId) {
    }
}
