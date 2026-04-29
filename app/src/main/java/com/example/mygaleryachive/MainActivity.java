package com.example.mygaleryachive;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.mygaleryachive.databinding.ActivityMainBinding;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DatabaseHelper dbHelper;
    private AchievementAdapter adapter;
    private List<Category> categories;
    private int selectedCategoryId = 0; // 0 = все категории

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = new DatabaseHelper(this);
        setupRecyclerView();
        setupSearch();
        setupCategoryFilter();
        setupAddButton();
        loadCategories();
        loadAchievements();
    }

    private void setupRecyclerView() {
        adapter = new AchievementAdapter(this, achievementId -> {
            Intent intent = new Intent(MainActivity.this, DetailActivity.class);
            intent.putExtra("achievement_id", achievementId);
            startActivity(intent);
        });

        binding.recyclerViewAchievements.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewAchievements.setAdapter(adapter);
    }

    private void setupSearch() {
        binding.editTextSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (selectedCategoryId == 0) {
                    adapter.swapCursor(dbHelper.searchAchievements(s.toString()));
                } else {
                    // Комбинированный поиск и фильтр (упрощенно)
                    adapter.swapCursor(dbHelper.searchAchievements(s.toString()));
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupCategoryFilter() {
        binding.spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    // "Все категории"
                    selectedCategoryId = 0;
                    loadAchievements();
                } else {
                    // ИСПРАВЛЕНО: берем category по тому же position (без -1)
                    Category selectedCategory = categories.get(position);
                    selectedCategoryId = selectedCategory.getId();

                    // Для отладки можно вывести в лог
                    // Log.d("FILTER", "Selected: " + selectedCategory.getName() + " (ID=" + selectedCategoryId + ")");

                    Cursor filteredCursor = dbHelper.filterAchievementsByCategory(selectedCategoryId);
                    adapter.swapCursor(filteredCursor);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedCategoryId = 0;
                loadAchievements();
            }
        });
    }

    private void setupAddButton() {
        binding.fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditActivity.class);
            startActivity(intent);
        });
    }

    private void loadCategories() {
        categories = new ArrayList<>();
        categories.add(new Category(0, "Все категории"));

        Cursor cursor = dbHelper.getAllCategories();
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
            categories.add(new Category(id, name));
        }
        cursor.close();

        List<String> categoryNames = new ArrayList<>();
        for (Category cat : categories) {
            categoryNames.add(cat.getName());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categoryNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCategory.setAdapter(adapter);
    }

    private void loadAchievements() {
        Cursor cursor = dbHelper.getAllAchievements();
        adapter.swapCursor(cursor);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAchievements();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dbHelper.close();
    }
}