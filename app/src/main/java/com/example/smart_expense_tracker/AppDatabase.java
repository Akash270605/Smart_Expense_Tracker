package com.example.smart_expense_tracker;


import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/**
 * AppDatabase is the main entry point for our local database
 * We use Singleton pattern (getInstance) to ensure only one database instance exists at a time
 */

@Database(entities = {Expense.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {

    //Static variable to hold our single database instance
    private static AppDatabase instance;

    //Abstract method that return the DAO. Room will implement this
    public abstract ExpenseDao expenseDao();

    /**
     * Helper method to get the database instance
     * If it doesn't exist, it creates it
     */

    public static synchronized AppDatabase getInstance(Context context){
        if(instance == null){
            //building the database object using Room's databaseBuilder
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    AppDatabase.class, "expense_database")
                    .fallbackToDestructiveMigration() // If we change the version(column), clear the data
                    .build();
        }

        return instance;
    }
}
