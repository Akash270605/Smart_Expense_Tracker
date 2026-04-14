package com.example.smart_expense_tracker;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

/**
 * DAO stands for Data Access Object
 * It defines the operations we can perform on the database
 * Room will automatically generate the code to run these SQL commands
 */

@Dao
public interface ExpenseDao {

    // Inserts  a new expense into the "expenses" table
    @Insert
    void insert(Expense expense);

    //Retrieves all entries from the 'expenses' table
    @Query("SELECT * FROM expenses")
    List<Expense> getAllExpenses();

    // Deletes every record in the 'expenses table (Reset feature)
    @Query("DELETE FROM expenses")
    void deleteAll();
}
