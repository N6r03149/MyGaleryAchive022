package com.example.mygaleryachive;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "achievements.db";
    private static final int DATABASE_VERSION = 1;

    // Таблица категорий
    private static final String TABLE_CATEGORIES = "Categories";
    private static final String COLUMN_CATEGORY_ID = "id";
    private static final String COLUMN_CATEGORY_NAME = "name";

    // Таблица достижений
    private static final String TABLE_ACHIEVEMENTS = "Achievements";
    private static final String COLUMN_ACHIEVEMENT_ID = "id";
    private static final String COLUMN_TITLE = "title";
    private static final String COLUMN_DESCRIPTION = "description";
    private static final String COLUMN_DATE = "date";
    private static final String COLUMN_IMAGE_PATH = "image_path";
    private static final String COLUMN_ACHIEVEMENT_CATEGORY_ID = "category_id";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Создание таблицы категорий
        String createCategoriesTable = "CREATE TABLE " + TABLE_CATEGORIES + " (" +
                COLUMN_CATEGORY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_CATEGORY_NAME + " TEXT UNIQUE)";
        db.execSQL(createCategoriesTable);

        // Создание таблицы достижений
        String createAchievementsTable = "CREATE TABLE " + TABLE_ACHIEVEMENTS + " (" +
                COLUMN_ACHIEVEMENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_TITLE + " TEXT NOT NULL, " +
                COLUMN_DESCRIPTION + " TEXT, " +
                COLUMN_DATE + " TEXT, " +
                COLUMN_IMAGE_PATH + " TEXT, " +
                COLUMN_ACHIEVEMENT_CATEGORY_ID + " INTEGER, " +
                "FOREIGN KEY (" + COLUMN_ACHIEVEMENT_CATEGORY_ID + ") REFERENCES " +
                TABLE_CATEGORIES + "(" + COLUMN_CATEGORY_ID + "))";
        db.execSQL(createAchievementsTable);

        // Добавление стандартных категорий
        insertDefaultCategories(db);
    }

    private void insertDefaultCategories(SQLiteDatabase db) {
        String[] categories = {"Учёба", "Спорт", "Работа", "Личное", "Хобби"};
        for (String category : categories) {
            ContentValues values = new ContentValues();
            values.put(COLUMN_CATEGORY_NAME, category);
            db.insert(TABLE_CATEGORIES, null, values);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ACHIEVEMENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CATEGORIES);
        onCreate(db);
    }

    // ==================== МЕТОДЫ ДЛЯ КАТЕГОРИЙ ====================

    public Cursor getAllCategories() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_CATEGORIES, null);
    }

    // ==================== МЕТОДЫ ДЛЯ ДОСТИЖЕНИЙ ====================

    public long addAchievement(String title, String description, String date,
                               String imagePath, int categoryId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, title);
        values.put(COLUMN_DESCRIPTION, description);
        values.put(COLUMN_DATE, date);
        values.put(COLUMN_IMAGE_PATH, imagePath);
        values.put(COLUMN_ACHIEVEMENT_CATEGORY_ID, categoryId);

        long id = db.insert(TABLE_ACHIEVEMENTS, null, values);
        db.close();
        return id;
    }

    public int updateAchievement(int id, String title, String description,
                                 String date, String imagePath, int categoryId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, title);
        values.put(COLUMN_DESCRIPTION, description);
        values.put(COLUMN_DATE, date);
        values.put(COLUMN_IMAGE_PATH, imagePath);
        values.put(COLUMN_ACHIEVEMENT_CATEGORY_ID, categoryId);

        int result = db.update(TABLE_ACHIEVEMENTS, values,
                COLUMN_ACHIEVEMENT_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return result;
    }

    public void deleteAchievement(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_ACHIEVEMENTS, COLUMN_ACHIEVEMENT_ID + " = ?",
                new String[]{String.valueOf(id)});
        db.close();
    }

    public Cursor getAchievementById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT a.*, c.name as category_name FROM " +
                TABLE_ACHIEVEMENTS + " a LEFT JOIN " + TABLE_CATEGORIES +
                " c ON a." + COLUMN_ACHIEVEMENT_CATEGORY_ID + " = c." + COLUMN_CATEGORY_ID +
                " WHERE a." + COLUMN_ACHIEVEMENT_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public Cursor getAllAchievements() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT a.*, c.name as category_name FROM " +
                TABLE_ACHIEVEMENTS + " a LEFT JOIN " + TABLE_CATEGORIES +
                " c ON a." + COLUMN_ACHIEVEMENT_CATEGORY_ID + " = c." + COLUMN_CATEGORY_ID +
                " ORDER BY a." + COLUMN_DATE + " DESC", null);
    }

    public Cursor searchAchievements(String query) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT a.*, c.name as category_name FROM " +
                TABLE_ACHIEVEMENTS + " a LEFT JOIN " + TABLE_CATEGORIES +
                " c ON a." + COLUMN_ACHIEVEMENT_CATEGORY_ID + " = c." + COLUMN_CATEGORY_ID +
                " WHERE a." + COLUMN_TITLE + " LIKE ? ORDER BY a." +
                COLUMN_DATE + " DESC", new String[]{"%" + query + "%"});
    }

    public Cursor filterAchievementsByCategory(int categoryId) {
        SQLiteDatabase db = this.getReadableDatabase();

        if (categoryId == 0) {
            // Если 0 - возвращаем все достижения
            return getAllAchievements();
        }

        String sql = "SELECT a.*, c.name as category_name FROM " +
                TABLE_ACHIEVEMENTS + " a " +
                "LEFT JOIN " + TABLE_CATEGORIES + " c ON a." +
                COLUMN_ACHIEVEMENT_CATEGORY_ID + " = c." + COLUMN_CATEGORY_ID +
                " WHERE a." + COLUMN_ACHIEVEMENT_CATEGORY_ID + " = ? " +
                "ORDER BY a." + COLUMN_DATE + " DESC";

        return db.rawQuery(sql, new String[]{String.valueOf(categoryId)});
    }
}