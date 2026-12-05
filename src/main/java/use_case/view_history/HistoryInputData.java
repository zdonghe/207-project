package use_case.view_history;

/** Input for the view-building-evaluation-history use case. */
public final class HistoryInputData {
    private final String rsn;

    /** Creates input for the building with the given City registration number (RSN). */
    public HistoryInputData(String rsn) {
        this.rsn = rsn;
    }

    public String getRsn() {
        return rsn;
    }
}
