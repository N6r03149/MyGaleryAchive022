package com.example.mygaleryachive;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.mygaleryachive.databinding.ActivityDetailBinding;

public class DetailActivity extends AppCompatActivity {

    private ActivityDetailBinding binding;
    private DatabaseHelper dbHelper;
    private int achievementId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = new DatabaseHelper(this);
        achievementId = getIntent().getIntExtra("achievement_id", -1);

        if (achievementId == -1) {
            Toast.makeText(this, "Ошибка: достижение не найдено", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupButtons();
        loadAchievementData();
    }

    private void setupButtons() {
        binding.buttonEdit.setOnClickListener(v -> {
            Intent intent = new Intent(DetailActivity.this, AddEditActivity.class);
            intent.putExtra("achievement_id", achievementId);
            startActivity(intent);
        });

        binding.buttonDelete.setOnClickListener(v -> showDeleteConfirmation());
    }

    private void loadAchievementData() {
        Cursor cursor = dbHelper.getAchievementById(achievementId);

        if (cursor.moveToFirst()) {
            String title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
            String description = cursor.getString(cursor.getColumnIndexOrThrow("description"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            String imagePath = cursor.getString(cursor.getColumnIndexOrThrow("image_path"));
            String category = cursor.getString(cursor.getColumnIndexOrThrow("category_name"));

            binding.textViewTitle.setText(title);
            binding.textViewDate.setText("Дата: " + date);
            binding.textViewCategory.setText("Категория: " + category);
            binding.textViewDescription.setText(description);

            if (imagePath != null && !imagePath.isEmpty()) {
                Glide.with(this).load(imagePath).into(binding.imageViewDetail);
            } else {
                binding.imageViewDetail.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            Toast.makeText(this, "Достижение не найдено", Toast.LENGTH_SHORT).show();
            finish();
        }

        cursor.close();
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Удаление достижения")
                .setMessage("Вы уверены, что хотите удалить это достижение?")
                .setPositiveButton("Удалить", (dialog, which) -> deleteAchievement())
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void deleteAchievement() {
        try {
            dbHelper.deleteAchievement(achievementId);
            Toast.makeText(this, "Достижение удалено", Toast.LENGTH_SHORT).show();
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка удаления: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAchievementData();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dbHelper.close();
    }
}
