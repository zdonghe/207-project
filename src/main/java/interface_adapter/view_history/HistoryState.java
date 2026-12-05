package interface_adapter.view_history;

import java.util.List;

/**
 * Immutable state for the detail screen, already formatted as text.
 *
 * <p>When {@link #getErrorMessage()} is not empty nothing else is filled in. Table rows are lists
 * of cell text that line up with the column names in {@link HistoryViewModel}.
 */
public final class HistoryState {
    private final String errorMessage;
    private final String notice;
    private final String title;
    private final List<String> profileLines;
    private final String latestSummary;
    private final String changeSummary;
    private final List<List<String>> historyRows;
    private final List<List<String>> categoryRows;
    private final List<String> deficiencies;
    private final List<String> changes;

    /** Creates the state of a building that is being shown. */
    public HistoryState(
            String notice,
            String title,
            List<String> profileLines,
            String latestSummary,
            String changeSummary,
            List<List<String>> historyRows,
            List<List<String>> categoryRows,
            List<String> deficiencies,
            List<String> changes) {
        this("", notice, title, profileLines, latestSummary, changeSummary, historyRows, categoryRows,
                deficiencies, changes);
    }

    private HistoryState(
            String errorMessage,
            String notice,
            String title,
            List<String> profileLines,
            String latestSummary,
            String changeSummary,
            List<List<String>> historyRows,
            List<List<String>> categoryRows,
            List<String> deficiencies,
            List<String> changes) {
        this.errorMessage = errorMessage == null ? "" : errorMessage;
        this.notice = notice == null ? "" : notice;
        this.title = title == null ? "" : title;
        this.profileLines = profileLines == null ? List.of() : List.copyOf(profileLines);
        this.latestSummary = latestSummary == null ? "" : latestSummary;
        this.changeSummary = changeSummary == null ? "" : changeSummary;
        this.historyRows = historyRows == null ? List.of() : List.copyOf(historyRows);
        this.categoryRows = categoryRows == null ? List.of() : List.copyOf(categoryRows);
        this.deficiencies = deficiencies == null ? List.of() : List.copyOf(deficiencies);
        this.changes = changes == null ? List.of() : List.copyOf(changes);
    }

    /** Returns the state before any building has been requested. */
    public static HistoryState empty() {
        return error("");
    }

    /** Returns a state that only carries an error message. */
    public static HistoryState error(String message) {
        return new HistoryState(message, "", "", null, "", "", null, null, null, null);
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    /** Returns a warning to show above the details, such as "offline data"; empty if none. */
    public String getNotice() {
        return notice;
    }

    public String getTitle() {
        return title;
    }

    public List<String> getProfileLines() {
        return profileLines;
    }

    public String getLatestSummary() {
        return latestSummary;
    }

    public String getChangeSummary() {
        return changeSummary;
    }

    public List<List<String>> getHistoryRows() {
        return historyRows;
    }

    public List<List<String>> getCategoryRows() {
        return categoryRows;
    }

    public List<String> getDeficiencies() {
        return deficiencies;
    }

    public List<String> getChanges() {
        return changes;
    }
}
