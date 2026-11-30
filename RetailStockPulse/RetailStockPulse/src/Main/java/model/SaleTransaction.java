package model;

import java.time.LocalDate;

public class SaleTransaction {
    private int saleId;
    private String sku;
    private String productName;
    private int quantity;
    private double sellingPrice;
    private LocalDate saleDate;

    public SaleTransaction(String sku, String productName, int quantity, double sellingPrice, LocalDate saleDate) {
        this.sku = sku;
        this.productName = productName;
        this.quantity = quantity;
        this.sellingPrice = sellingPrice;
        this.saleDate = saleDate;
    }

    public int getSaleId() {
        return saleId;
    }

    public void setSaleId(int saleId) {
        this.saleId = saleId;
    }

    public String getSku() {
        return sku;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public double getTotalAmount() {
        return quantity * sellingPrice;
    }
}
