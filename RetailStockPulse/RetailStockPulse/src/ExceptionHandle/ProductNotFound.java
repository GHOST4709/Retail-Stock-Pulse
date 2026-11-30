package ExceptionHandle;

public class ProductNotFound extends Exception {
    private static final long serialVersionUID = 1L;

    public ProductNotFound(String sku) {
        super("Product with SKU '" + sku + "' was not found.");
    }
    
}
