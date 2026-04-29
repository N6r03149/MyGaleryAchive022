package com.example.mygaleryachive;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.mygaleryachive.databinding.ActivityAddEditBinding;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AddEditActivity extends AppCompatActivity {

    private ActivityAddEditBinding binding;
    private DatabaseHelper dbHelper;
    private int achievementId = -1;
    private String imagePath = null;
    private int selectedCategoryId = 1;
    private List<Category> categories;
    private static final int PICK_IMAGE_REQUEST = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddEditBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = new DatabaseHelper(this);

        // Проверяем, редактируем ли мы существующее достижение
        achievementId = getIntent().getIntExtra("achievement_id", -1);

        setupViews();
        loadCategories();

        if (achievementId != -1) {
            loadAchievementData();
            setTitle("Редактирование достижения");
        } else {
            setTitle("Новое достижение");
        }
    }

    private void setupViews() {
        // Выбор даты
        binding.editTextDate.setOnClickListener(v -> showDatePicker());

        // Выбор изображения
        binding.buttonPickImage.setOnClickListener(v -> openImagePicker());

        // Сохранение
        binding.buttonSave.setOnClickListener(v -> saveAchievement());

        // Отмена
        binding.buttonCancel.setOnClickListener(v -> finish());
    }

    private void loadCategories() {
        categories = new ArrayList<>();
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
                android.R.layout.simple_spinner_dropdown_item, categoryNames);
        binding.spinnerCategory.setAdapter(adapter);

        binding.spinnerCategory.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                selectedCategoryId = categories.get(position).getId();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
    }

    private void loadAchievementData() {
        Cursor cursor = dbHelper.getAchievementById(achievementId);
        if (cursor.moveToFirst()) {
            String title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
            String description = cursor.getString(cursor.getColumnIndexOrThrow("description"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            imagePath = cursor.getString(cursor.getColumnIndexOrThrow("image_path"));
            int categoryId = cursor.getInt(cursor.getColumnIndexOrThrow("category_id"));

            binding.editTextTitle.setText(title);
            binding.editTextDescription.setText(description);
            binding.editTextDate.setText(date);

            // Выбираем категорию
            for (int i = 0; i < categories.size(); i++) {
                if (categories.get(i).getId() == categoryId) {
                    binding.spinnerCategory.setSelection(i);
                    break;
                }
            }

            // Загружаем изображение
            if (imagePath != null && !imagePath.isEmpty()) {
                Glide.with(this).load(imagePath).into(binding.imageViewPreview);
            }
        }
        cursor.close();
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    String date = String.format("%02d.%02d.%04d", dayOfMonth, month + 1, year);
                    binding.editTextDate.setText(date);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.show();
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri selectedImageUri = data.getData();
            try {
                // Сохраняем изображение во внутреннюю память
                imagePath = saveImageToInternalStorage(selectedImageUri);
                Glide.with(this).load(imagePath).into(binding.imageViewPreview);
            } catch (Exception e) {
                Toast.makeText(this, "Ошибка загрузки изображения", Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }
        }
    }

    private String saveImageToInternalStorage(Uri imageUri) throws Exception {
        String fileName = "achievement_" + System.currentTimeMillis() + ".jpg";
        File file = new File(getFilesDir(), fileName);

        InputStream inputStream = getContentResolver().openInputStream(imageUri);
        FileOutputStream outputStream = new FileOutputStream(file);

        byte[] buffer = new byte[4096];
        int bytesRead;
        while ((bytesRead = inputStream.read(buffer)) != -1) {
            outputStream.write(buffer, 0, bytesRead);
        }

        inputStream.close();
        outputStream.close();

        return file.getAbsolutePath();
    }

    private void saveAchievement() {
        String title = binding.editTextTitle.getText().toString().trim();
        String description = binding.editTextDescription.getText().toString().trim();
        String date = binding.editTextDate.getText().toString().trim();

        // Валидация
        if (title.isEmpty()) {
            binding.editTextTitle.setError("Введите название");
            binding.editTextTitle.requestFocus();
            return;
        }

        if (date.isEmpty()) {
            binding.editTextDate.setError("Выберите дату");
            binding.editTextDate.requestFocus();
            return;
        }

        try {
            if (achievementId == -1) {
                // Добавление нового
                dbHelper.addAchievement(title, description, date, imagePath, selectedCategoryId);
                Toast.makeText(this, "Достижение добавлено", Toast.LENGTH_SHORT).show();
            } else {
                // Обновление существующего
                dbHelper.updateAchievement(achievementId, title, description, date, imagePath, selectedCategoryId);
                Toast.makeText(this, "Достижение обновлено", Toast.LENGTH_SHORT).show();
            }
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dbHelper.close();
    }
}