package com.example.smart_expense_tracker;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.content.IntentCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * MainActivity is the main screen of the application
 * It handles user input, database interaction, chart visualization, and PDF generation
 */

public class MainActivity extends AppCompatActivity {

    //UI elements
    private TextInputEditText categoryInput, amountInput;
    private Button addButton, resetButton, exportedPdfButton;
    private PieChart pieChart;
    private LinearLayout pdfContent;

    //Database instance
    private AppDatabase db;

    //ExecutorService is used to run database operations on a background thread
    //to keep the UI smooth and responsive
    private ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        //Link the UI variable to the elements in the activity_main.xml
        categoryInput = findViewById(R.id.catergoryInput);
        amountInput = findViewById(R.id.amountInput);
        addButton = findViewById(R.id.addButton);
        resetButton = findViewById(R.id.resetButton);
        exportedPdfButton = findViewById(R.id.exportPdfButton);
        pieChart = findViewById(R.id.pieChart);
        pdfContent = findViewById(R.id.pdfContent);

        // Initialize the Room database
        db = AppDatabase.getInstance(this);

        //Set up button click Listeners
        addButton.setOnClickListener(v -> addExpense());
        resetButton.setOnClickListener(v -> resetExpense());
        exportedPdfButton.setOnClickListener(v -> exportToPdf());

        // Initialize load of the chart data
        loadChartData();
    }

    /**
     * Read input, saves a new expense to the database, and refreshes the chart
     */
    private void addExpense(){
        String category = categoryInput.getText().toString().trim();
        String amountStr = amountInput.getText().toString().trim();

        //Basic validation: ensures fields are not empty
        if(TextUtils.isEmpty(category) || TextUtils.isEmpty(amountStr)){
            Toast.makeText(this, "Please enter all details", Toast.LENGTH_SHORT).show();
            return;
        }

        try{
            double amount = Double.parseDouble(amountStr);
            Expense expense = new Expense(category, amount);

            //Database operations must run on a background thread
            executor.execute(() ->{
                db.expenseDao().insert(expense);
                //After saving, update the UI on the main thread
                runOnUiThread(() ->{
                    categoryInput.setText("");
                    amountInput.setText("");
                    loadChartData();
                    Toast.makeText(MainActivity.this, "Expense Added", Toast.LENGTH_SHORT).show();

                });
            });
        }catch (NumberFormatException e){
            Toast.makeText(this, "Inavalid amount", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Clears all expense records from the database
     */
    private void resetExpense(){
        executor.execute(() ->{
            db.expenseDao().deleteAll();
            runOnUiThread(() ->{
                loadChartData();
                Toast.makeText(MainActivity.this, "Data Reset", Toast.LENGTH_SHORT).show();
            });
        });
    }

    /**
     * Fetches expenses from the database, groups them by category, and display them in a Pie Chart
     */

    private void loadChartData(){
        executor.execute(() ->{
            //Get all expenses from the Room
            List<Expense> expenses = db.expenseDao().getAllExpenses();
            Map<String, Double> catergoryTotals = new HashMap<>();

            //Sum up amounts for each category (e.g., Food: 40 + 30 = 70)
            for (Expense e: expenses){
                catergoryTotals.put(e.category, catergoryTotals.getOrDefault(e.category, 0.0) + e.amount);
            }

            //Convert our data into 'PieEntry' objects for the chart library
            List<PieEntry> entries = new ArrayList<>();
            for(Map.Entry<String, Double> entry : catergoryTotals.entrySet()){
                entries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
            }

            //Style the dataset
            PieDataSet dataSet = new PieDataSet(entries, "Expenses by Category");
            dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
            dataSet.setValueTextColor(Color.BLACK);
            dataSet.setValueTextSize(12f);

            PieData data = new PieData(dataSet);

            //Update the chart on the UI thread
            runOnUiThread(() ->{
                pieChart.setData(data);
                pieChart.invalidate(); // refresh chart view
                pieChart.getDescription().setEnabled(false);
                pieChart.setCenterText("Total Expenses");
                pieChart.animateY(1000); // Add a simple animation
            });
        });
    }

    /**
     * Starts the process of creating a PDF document
     */
    private void exportToPdf() {
        executor.execute(() -> {
            List<Expense> expenses = db.expenseDao().getAllExpenses();
            runOnUiThread(() -> generatePdfReport(expenses));
        });
    }

    /**
     * Manually draws the report content (text and chart) onto a PDF page
     *
     */
    private void generatePdfReport(List<Expense> expenses){
        PdfDocument document = new PdfDocument();
        int pageWidth = 600;
        //calculate dynamic height based on number of items
        int pageHeight = 100 + (expenses.size()*30) + 450;

        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();
        Paint paint = new Paint();

        // 1. Draw Title
        paint.setColor(Color.BLACK);
        paint.setTextSize(24f);
        paint.setFakeBoldText(true);
        canvas.drawText("Expense Report", 20, 50, paint);

        //2. Draw Table Headers
        paint.setTextSize(16f);
        paint.setFakeBoldText(false);
        int yPosition = 90;

        canvas.drawText("Category", 40, yPosition, paint);
        canvas.drawText("Amount", 400, yPosition, paint);
        yPosition += 10;
        canvas.drawLine(40, yPosition, 560, yPosition, paint);
        yPosition += 25;

        //3. Draw Each Expense Item
        double total = 0;
        for(Expense expense: expenses){
            canvas.drawText(expense.category, 40, yPosition, paint);
            canvas.drawText(String.format("%.2f Rs.", expense.amount), 400, yPosition, paint);
            total += expense.amount;
            yPosition += 30;
        }

        //4. Draw Total
        yPosition += 10;
        paint.setFakeBoldText(true);
        canvas.drawLine(40, yPosition - 20, 560, yPosition - 20, paint);
        canvas.drawText("Total:", 40, yPosition, paint);
        canvas.drawText(String.format("%.2f Rs.", total), 400, yPosition, paint);
        yPosition += 50;

        // 5. Draw Pie Chart as an Image at the bottom
        Bitmap chartBitmap = pieChart.getChartBitmap();
        if(chartBitmap != null){
            float scale = (float) (pageWidth - 100) / chartBitmap.getWidth();
            int scaledWidth = (int) (chartBitmap.getWidth() * scale);
            int scaledHeight = (int) (chartBitmap.getHeight() * scale);
            Bitmap scaledBitmap = Bitmap.createScaledBitmap(chartBitmap, scaledWidth, scaledHeight, true);

            canvas.drawBitmap(scaledBitmap, (pageWidth - scaledWidth) / 2f, yPosition, paint);
        }

        document.finishPage(page);

        //Save the PDF file to the Documents folder
        File filePath = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "ExpenseReport.pdf");
        try{
            document.writeTo(new FileOutputStream(filePath));
            Toast.makeText(this, "Report Generated Successfully", Toast.LENGTH_SHORT).show();
            openPdf(filePath);
        }catch (IOException e){
            e.printStackTrace();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }finally {
            document.close();
        }
    }

    /**
     * uses an Intent to trigger an external PDF viewer to open the generated file
     */

    private void openPdf(File file){
        //Use FileProvider to get a safe URI for the file
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/pdf");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); // Required for other apps to read the file
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);

        // show an app chooser (e.g. Driver PDF Viewer, Adobe Reader)
        Intent chooser  = Intent.createChooser(intent, "Open Report");
        try{
            startActivity(chooser);
        }catch(Exception e){
            Toast.makeText(this, "No PDF viewer found", Toast.LENGTH_SHORT).show();
        }
    }
}