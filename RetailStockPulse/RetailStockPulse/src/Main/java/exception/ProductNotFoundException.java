package exception;

public class ProductNotFoundException extends Exception {
    private static final long serialVersionUID = 1L;

    public ProductNotFoundException(String sku) {
        super("Product with SKU '" + sku + "' was not found.");
    }
}
