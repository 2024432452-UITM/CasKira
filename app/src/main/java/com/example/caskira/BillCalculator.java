package com.example.caskira;

public class BillCalculator {

    public static double calculateTotalCharges(int units) {
        double total;
        if (units <= 200) {
            total = units * 0.218;
        } else if (units <= 300) {
            total = (200 * 0.218) + ((units - 200) * 0.334);
        } else if (units <= 600) {
            total = (200 * 0.218) + (100 * 0.334) + ((units - 300) * 0.516);
        } else {
            total = (200 * 0.218) + (100 * 0.334) + (300 * 0.516) + ((units - 600) * 0.546);
        }
        return total;
    }

    // Auto-cadang kadar rebat (0% - 5%) berdasarkan unit kWh (selaras contoh PDF: 150 kWh -> 5%)
    public static int getSuggestedRebatePercent(int units) {
        if (units <= 200) {
            return 5;
        } else if (units <= 300) {
            return 3;
        } else if (units <= 600) {
            return 1;
        } else {
            return 0;
        }
    }

    public static double calculateRebateAmount(double totalCharges, double rebatePercent) {
        return totalCharges * (rebatePercent / 100.0);
    }

    public static double calculateFinalCost(double totalCharges, double rebatePercent) {
        return totalCharges - calculateRebateAmount(totalCharges, rebatePercent);
    }
}