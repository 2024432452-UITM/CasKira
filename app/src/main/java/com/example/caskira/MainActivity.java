package com.example.caskira;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private Spinner spinnerMonth;
    private EditText etUnits;
    private SeekBar seekBarUnits, seekBarRebate;
    private TextView tvRebateBadge, tvTotalCharges, tvRebateDetailLabel, tvRebateAmount, tvFinalCost;
    private Button btnCalculate, btnSave;
    private DatabaseHelper dbHelper;

    private double currentTotalCharges = 0.0;
    private double currentFinalCost = 0.0;
    private boolean isCalculated = false;
    private boolean isSyncing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        spinnerMonth = findViewById(R.id.spinnerMonth);
        etUnits = findViewById(R.id.etUnits);
        seekBarUnits = findViewById(R.id.seekBarUnits);
        seekBarRebate = findViewById(R.id.seekBarRebate);
        tvRebateBadge = findViewById(R.id.tvRebateBadge);
        tvTotalCharges = findViewById(R.id.tvTotalCharges);
        tvRebateDetailLabel = findViewById(R.id.tvRebateDetailLabel);
        tvRebateAmount = findViewById(R.id.tvRebateAmount);
        tvFinalCost = findViewById(R.id.tvFinalCost);
        btnCalculate = findViewById(R.id.btnCalculate);
        btnSave = findViewById(R.id.btnSave);

        loadAvailableMonths();
        setupInputs();
        setupBottomNav();

        btnCalculate.setOnClickListener(v -> calculateBill());
        btnSave.setOnClickListener(v -> saveBill());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAvailableMonths();
    }

    // Muatkan bulan bermula dari bulan terkini (cth: November -> December) dan kecualikan bulan yang sudah disimpan
    private void loadAvailableMonths() {
        String[] allMonths = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};

        // Mengesan bulan semasa daripada tarikh sistem telefon (0 = Jan, 10 = Nov, 11 = Dec)
        int currentMonthIndex = Calendar.getInstance().get(Calendar.MONTH);

        Set<String> savedMonths = new HashSet<>();
        for (BillModel bill : dbHelper.getAllBills()) {
            savedMonths.add(bill.getMonth());
        }

        List<String> unpaidMonths = new ArrayList<>();
        for (int i = currentMonthIndex; i < allMonths.length; i++) {
            if (!savedMonths.contains(allMonths[i])) {
                unpaidMonths.add(allMonths[i]);
            }
        }

        if (unpaidMonths.isEmpty()) {
            unpaidMonths.add("All bills settled for this year");
            btnSave.setEnabled(false);
        } else {
            btnSave.setEnabled(true);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, unpaidMonths);
        spinnerMonth.setAdapter(adapter);
    }

    private void setupInputs() {
        seekBarUnits.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    int val = Math.max(1, progress);
                    isSyncing = true;
                    etUnits.setText(String.valueOf(val));
                    etUnits.setSelection(etUnits.getText().length());
                    isSyncing = false;
                    applyAutoRebate(val);
                    isCalculated = false;
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        etUnits.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                isCalculated = false;
                if (!isSyncing && !s.toString().isEmpty()) {
                    try {
                        int val = Integer.parseInt(s.toString());
                        if (val >= 1 && val <= 1000) {
                            seekBarUnits.setProgress(val);
                            applyAutoRebate(val);
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }
        });

        seekBarRebate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvRebateBadge.setText(progress + "%");
                isCalculated = false;
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    // Melaraskan slider & badge rebat secara automatik apabila unit diisi
    private void applyAutoRebate(int units) {
        int suggestedRebate = BillCalculator.getSuggestedRebatePercent(units);
        seekBarRebate.setProgress(suggestedRebate);
        tvRebateBadge.setText(suggestedRebate + "%");
    }

    private boolean calculateBill() {
        String raw = etUnits.getText().toString().trim();
        if (raw.isEmpty()) {
            etUnits.setError("Please enter electricity units (1 - 1000 kWh)");
            etUnits.requestFocus();
            Toast.makeText(this, "Error: Units field is required!", Toast.LENGTH_SHORT).show();
            return false;
        }

        int units;
        try {
            units = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            etUnits.setError("Invalid number");
            return false;
        }

        if (units < 1 || units > 1000) {
            etUnits.setError("Must be between 1 and 1000 kWh");
            etUnits.requestFocus();
            Toast.makeText(this, "Error: Enter units between 1 and 1000 kWh.", Toast.LENGTH_SHORT).show();
            return false;
        }

        int rebatePercent = seekBarRebate.getProgress();
        currentTotalCharges = BillCalculator.calculateTotalCharges(units);
        double rebateDiscountRM = BillCalculator.calculateRebateAmount(currentTotalCharges, rebatePercent);
        currentFinalCost = BillCalculator.calculateFinalCost(currentTotalCharges, rebatePercent);

        tvTotalCharges.setText(String.format(Locale.US, "RM %.2f", currentTotalCharges));
        tvRebateDetailLabel.setText(String.format(Locale.US, "Rebate Deduction (%d%%)", rebatePercent));
        tvRebateAmount.setText(String.format(Locale.US, "- RM %.2f", rebateDiscountRM));
        tvFinalCost.setText(String.format(Locale.US, "RM %.2f", currentFinalCost));

        isCalculated = true;
        return true;
    }

    private void saveBill() {
        if (!isCalculated && !calculateBill()) return;

        String month = spinnerMonth.getSelectedItem().toString();
        if (month.startsWith("All bills")) return;

        int units = Integer.parseInt(etUnits.getText().toString().trim());
        double rebate = seekBarRebate.getProgress();

        long id = dbHelper.insertBill(month, units, rebate, currentTotalCharges, currentFinalCost);
        if (id != -1) {
            Toast.makeText(this, "Saved bill for " + month + "!", Toast.LENGTH_SHORT).show();
            loadAvailableMonths();
        } else {
            Toast.makeText(this, "Error saving data.", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottomNavigation);
        nav.setSelectedItemId(R.id.nav_calculator);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_calculator) return true;
            if (id == R.id.nav_history) {
                startActivity(new Intent(this, HistoryActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            if (id == R.id.nav_about) {
                startActivity(new Intent(this, AboutActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });
    }
}