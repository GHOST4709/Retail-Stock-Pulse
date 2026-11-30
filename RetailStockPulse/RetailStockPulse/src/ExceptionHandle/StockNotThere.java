package ExceptionHandle;

public class StockNotThere extends Exception {
    private static final long serialVersionUID = 1L;

    private final int available;
    private final int requested;

    public StockNotThere(int available, int requested) {
        super("Only " + available + " available, requested " + requested + ".");
        this.available = available;
        this.requested = requested;
    }

    public int getAvailable() {
        return available;
    }

    public int getRequested() {
        return requested;
    }
    
}
