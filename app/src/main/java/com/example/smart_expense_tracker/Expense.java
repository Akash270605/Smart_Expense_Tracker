package com.example.smart_expense_tracker;


import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * This class represents a single "Expense" record in database
 * @Entity annotation tells Room that this class will be a table in the database
 */

@Entity(tableName = "expenses")
public class Expense {

    //@PrimaryKey marks this field as unique ID for each entry.
    //autoGenerate = true means the database will automatically assign a new number

    @PrimaryKey(autoGenerate = true)
    public int id;

    // The category of the expense(e.g. "Food")
    public String category;

    // The cost of the item
    public double amount;

    /**
     * Constructor used to create a new Expense object
     */

    public Expense(String category, double amount){
        this.category = category;
        this.amount = amount;
    }
}
