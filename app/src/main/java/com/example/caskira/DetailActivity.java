package com.example.caskira;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Arrays;
import java.util.Locale;

public class DetailActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private int billId;
    private BillModel currentBill;

    private TextView tvHeroCost, tvHeroSub, tvMonth, tvUnits, tvTotal, tvRebate, tvFinal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        dbHelper = new DatabaseHelper(this);
        billId = getIntent().getIntExtra("BILL_ID", -1);

        ImageButton btnBack = findViewById(R.id.btnBack);
        Button btnEdit = findViewById(R.id.btnEdit);
        Button btnDelete = findViewById(R.id.btnDelete);

        tvHeroCost = findViewById(R.id.tvDetailHeroCost);
        tvHeroSub = findViewById(R.id.tvDetailHeroSub);
        tvMonth = findViewById(R.id.tvDetailMonth);
        tvUnits = findViewById(R.id.tvDetailUnits);
        tvTotal = findViewById(R.id.tvDetailTotal);
        tvRebate = findViewById(R.id.tvDetailRebate);
        tvFinal = findViewById(R.id.tvDetailFinal);

        btnBack.setOnClickListener(v -> finish());
        btnEdit.setOnClickListener(v -> showEditDialog());
        btnDelete.setOnClickListener(v -> confirmDelete());

        loadBillDetails();
    }

    private void loadBillDetails() {
        currentBill = dbHelper.getBillById(billId);
        if (currentBill == null) {
            finish();
            return;
        }

        tvHeroCost.setText(String.format(Locale.US, "RM %.2f", currentBill.getFinalCost()));
        tvHeroSub.setText(currentBill.getMonth() + " • " + currentBill.getUnits() + " kWh");
        tvMonth.setText(currentBill.getMonth());
        tvUnits.setText(currentBill.getUnits() + " kWh");
        tvTotal.setText(String.format(Locale.US, "RM %.2f", currentBill.getTotalCharges()));
        tvRebate.setText((int) currentBill.getRebate() + "%");
        tvFinal.setText(String.format(Locale.US, "RM %.2f", currentBill.getFinalCost()));
    }

    private void showEditDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 30, 50, 10);

        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, months);
        spinner.setAdapter(adapter);
        spinner.setSelection(Arrays.asList(months).indexOf(currentBill.getMonth()));
        layout.addView(spinner);

        EditText etUnits = new EditText(this);
        etUnits.setHint("Units (1 - 1000 kWh)");
        etUnits.setInputType(InputType.TYPE_CLASS_NUMBER);
        etUnits.setText(String.valueOf(currentBill.getUnits()));
        layout.addView(etUnits);

        EditText etRebate = new EditText(this);
        etRebate.setHint("Rebate % (0 - 5)");
        etRebate.setInputType(InputType.TYPE_CLASS_NUMBER);
        etRebate.setText(String.valueOf((int) currentBill.getRebate()));
        layout.addView(etRebate);

        new AlertDialog.Builder(this)
                .setTitle("Edit Bill")
                .setView(layout)
                .setPositiveButton("Update", (dialog, which) -> {
                    String uStr = etUnits.getText().toString().trim();
                    String rStr = etRebate.getText().toString().trim();
                    if (uStr.isEmpty() || rStr.isEmpty()) {
                        Toast.makeText(this, "Fields cannot be empty!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int newUnits = Integer.parseInt(uStr);
                    int newRebate = Integer.parseInt(rStr);
                    if (newUnits < 1 || newUnits > 1000 || newRebate < 0 || newRebate > 5) {
                        Toast.makeText(this, "Invalid range (Units: 1-1000, Rebate: 0-5%)", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String newMonth = spinner.getSelectedItem().toString();
                    double newTotal = BillCalculator.calculateTotalCharges(newUnits);
                    double newFinal = BillCalculator.calculateFinalCost(newTotal, newRebate);

                    dbHelper.updateBill(billId, newMonth, newUnits, newRebate, newTotal, newFinal);
                    Toast.makeText(this, "Bill updated!", Toast.LENGTH_SHORT).show();
                    loadBillDetails();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete bill")
                .setMessage("Are you sure you want to delete the bill for " + currentBill.getMonth() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteBill(billId);
                    Toast.makeText(this, "Bill deleted.", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}