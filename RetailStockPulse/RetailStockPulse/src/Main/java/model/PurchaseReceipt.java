package model;

import java.time.LocalDate;

public class PurchaseReceipt {
    private int receiptId;
    private String sku;
    private int quantity;
    private LocalDate purchaseDate;

    public PurchaseReceipt(String sku, int quantity, LocalDate purchaseDate) {
        this.sku = sku;
        this.quantity = quantity;
        this.purchaseDate = purchaseDate;
    }

    public int getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(int receiptId) {
        this.receiptId = receiptId;
    }

    public String getSku() {
        return sku;
    }

    public int getQuantity() {
        return quantity;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }
}
