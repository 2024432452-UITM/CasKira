package com.example.caskira;

public class BillModel {
    private int id;
    private String month;
    private int units;
    private double rebate;
    private double totalCharges;
    private double finalCost;

    public BillModel(int id, String month, int units, double rebate, double totalCharges, double finalCost) {
        this.id = id;
        this.month = month;
        this.units = units;
        this.rebate = rebate;
        this.totalCharges = totalCharges;
        this.finalCost = finalCost;
    }

    public int getId() { return id; }
    public String getMonth() { return month; }
    public int getUnits() { return units; }
    public double getRebate() { return rebate; }
    public double getTotalCharges() { return totalCharges; }
    public double getFinalCost() { return finalCost; }
}