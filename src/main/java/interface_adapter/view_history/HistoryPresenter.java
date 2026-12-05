package interface_adapter.view_history;

import entity.Severity;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import use_case.view_history.HistoryOutputBoundary;
import use_case.view_history.HistoryOutputData;

/** Formats the detail use case's output as text for the view model and notifies the view. */
public final class HistoryPresenter implements HistoryOutputBoundary {
    private static final String NOT_AVAILABLE = "N/A";
    private static final String NOT_RECORDED = "Not recorded";
    private static final String OFFLINE_NOTICE =
            "Showing the offline BALLIOL sample; results may be out of date.";

    private final HistoryViewModel viewModel;

    /** Creates a presenter that updates the given view model. */
    public HistoryPresenter(HistoryViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void present(HistoryOutputData outputData) {
        HistoryOutputData.Profile profile = outputData.getProfile();
        viewModel.setState(
                new HistoryState(
                        outputData.isFromCache() ? OFFLINE_NOTICE : "",
                        title(profile),
                        profileLines(profile),
                        latestSummary(outputData),
                        changeSummary(outputData),
                        historyRows(outputData.getHistory()),
                        categoryRows(outputData.getCategories()),
                        deficiencyLines(outputData.getDeficiencies()),
                        changeLines(outputData.getChanges())));
    }

    @Override
    public void presentError(String message) {
        viewModel.setState(HistoryState.error(message));
    }

    private static String title(HistoryOutputData.Profile profile) {
        return profile.getDisplayName().isBlank()
                ? "Building " + profile.getRsn()
                : profile.getDisplayName();
    }

    private static List<String> profileLines(HistoryOutputData.Profile profile) {
        List<String> lines = new ArrayList<>();
        lines.add("Building ID: " + text(profile.getRsn()));
        lines.add("Address: " + text(profile.getAddress()));
        lines.add("Ward: " + ward(profile));
        lines.add("Year built: " + number(profile.getYearBuilt()));
        lines.add("Storeys: " + number(profile.getStoreys()));
        lines.add("Units: " + number(profile.getUnits()));
        lines.add("Property type: " + text(profile.getPropertyType()));
        lines.add("Management company: " + text(profile.getManagementCompany()));
        return lines;
    }

    private static String ward(HistoryOutputData.Profile profile) {
        if (profile.getWard().isBlank()) {
            return NOT_RECORDED;
        }
        return profile.getWardName().isBlank()
                ? profile.getWard()
                : profile.getWard() + " - " + profile.getWardName();
    }

    private static String latestSummary(HistoryOutputData outputData) {
        Optional<HistoryOutputData.EvaluationRow> latest = outputData.getLatest();
        if (latest.isEmpty()) {
            return "No evaluations are on record for this building.";
        }
        HistoryOutputData.EvaluationRow row = latest.get();
        return "Latest evaluation: " + row.getYear() + " (" + completed(row.getCompletedOn()) + ")"
                + " - score " + outOf100(row.getCurrentScore())
                + " (proactive " + number(row.getProactiveScore())
                + ", reactive " + number(row.getReactiveScore()) + ")";
    }

    private static String changeSummary(HistoryOutputData outputData) {
        if (outputData.getLatest().isEmpty()) {
            return "";
        }
        Optional<HistoryOutputData.EvaluationRow> previous = outputData.getPrevious();
        if (previous.isEmpty()) {
            return "No earlier evaluation to compare with.";
        }
        int previousYear = previous.get().getYear();
        Optional<Integer> delta = outputData.getScoreDelta();
        if (delta.isEmpty()) {
            return "Score change since the " + previousYear
                    + " evaluation is not available (a score is missing).";
        }
        String scores = "(" + outOf100(previous.get().getCurrentScore()) + " -> "
                + outOf100(outputData.getLatest().get().getCurrentScore()) + ")";
        int points = delta.get();
        if (points == 0) {
            return "Score unchanged since the " + previousYear + " evaluation " + scores + ".";
        }
        return "Score " + (points > 0 ? "up " : "down ") + pluralPoints(Math.abs(points))
                + " since the " + previousYear + " evaluation " + scores + ".";
    }

    private static String pluralPoints(int points) {
        return points + (points == 1 ? " point" : " points");
    }

    private static List<List<String>> historyRows(List<HistoryOutputData.EvaluationRow> history) {
        List<List<String>> rows = new ArrayList<>();
        for (HistoryOutputData.EvaluationRow row : history) {
            rows.add(
                    List.of(
                            String.valueOf(row.getYear()),
                            row.getCompletedOn() == null ? NOT_RECORDED : row.getCompletedOn().toString(),
                            outOf100(row.getCurrentScore()),
                            number(row.getProactiveScore()),
                            number(row.getReactiveScore()),
                            String.valueOf(row.getDeficiencyCount())));
        }
        return rows;
    }

    private static List<List<String>> categoryRows(List<HistoryOutputData.CategoryRow> categories) {
        List<List<String>> rows = new ArrayList<>();
        for (HistoryOutputData.CategoryRow category : categories) {
            for (HistoryOutputData.ItemRow item : category.getItems()) {
                rows.add(
                        List.of(
                                category.getCategory(),
                                item.getName(),
                                outOf3(item.getScore()),
                                severityLabel(item.getSeverity())));
            }
        }
        return rows;
    }

    private static List<String> deficiencyLines(List<HistoryOutputData.ItemRow> deficiencies) {
        List<String> lines = new ArrayList<>();
        for (HistoryOutputData.ItemRow item : deficiencies) {
            String category = item.getCategory().isBlank() ? "" : " (" + item.getCategory() + ")";
            lines.add(
                    item.getName() + category + ": " + outOf3(item.getScore()) + ", "
                            + severityLabel(item.getSeverity()) + " severity");
        }
        return lines;
    }

    private static List<String> changeLines(List<HistoryOutputData.ChangeRow> changes) {
        List<String> lines = new ArrayList<>();
        for (HistoryOutputData.ChangeRow change : changes) {
            int delta = change.getDelta();
            lines.add(
                    change.getItemName() + ": " + change.getPreviousScore() + " -> "
                            + change.getCurrentScore() + (delta > 0 ? " (up " : " (down ")
                            + Math.abs(delta) + ")");
        }
        return lines;
    }

    private static String severityLabel(Severity severity) {
        switch (severity) {
            case HIGH:
                return "High";
            case MEDIUM:
                return "Medium";
            case LOW:
                return "Low";
            default:
                return NOT_AVAILABLE;
        }
    }

    private static String completed(LocalDate date) {
        return date == null ? "date not recorded" : "completed " + date;
    }

    private static String outOf100(Integer score) {
        return score == null ? NOT_AVAILABLE : score + "/100";
    }

    private static String outOf3(Integer score) {
        return score == null ? NOT_AVAILABLE : score + "/3";
    }

    private static String number(Integer value) {
        return value == null ? NOT_AVAILABLE : String.valueOf(value);
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? NOT_RECORDED : value;
    }
}
