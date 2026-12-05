package interface_adapter.view_history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import entity.Evaluation;
import entity.EvaluationItem;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.view_history.HistoryInputData;
import use_case.view_history.HistoryInteractor;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingSearchResult;

/** Runs the real interactor and presenter together and checks the text the view would show. */
class HistoryPresenterTest {
    private HistoryViewModel viewModel;
    private HistoryInteractor interactor;
    private Building building;
    private final List<String> events = new ArrayList<>();
    private boolean fromCache;

    @BeforeEach
    void setUp() {
        building = new Building(
                "100", "1 Balliol St", "12", "Toronto Centre", 1965, 20, 150, "PRIVATE", "Acme Ltd",
                null, null);
        BuildingDataSource dataSource = query -> new BuildingSearchResult(
                "100".equals(query) ? List.of(building) : List.of(), fromCache);
        viewModel = new HistoryViewModel();
        viewModel.addPropertyChangeListener(event -> events.add(event.getPropertyName()));
        interactor = new HistoryInteractor(dataSource, new HistoryPresenter(viewModel));
    }

    @Test
    void showsProfileSummaryHistoryChangesAndDeficiencies() {
        building.addEvaluation(new Evaluation("100", 2024, LocalDate.of(2024, 5, 1), 70, 36, 34,
                List.of(item("Pest Control", "Safety", 1), item("Lobby", "Common areas", 2))));
        building.addEvaluation(new Evaluation("100", 2025, LocalDate.of(2025, 6, 1), 78, 40, 38,
                List.of(item("Pest Control", "Safety", 3), item("Lobby", "Common areas", 1))));

        show("100");

        HistoryState state = viewModel.getState();
        assertEquals("", state.getErrorMessage());
        assertEquals("1 Balliol St - Ward 12", state.getTitle());
        assertEquals(
                List.of(
                        "Building ID: 100",
                        "Address: 1 Balliol St",
                        "Ward: 12 - Toronto Centre",
                        "Year built: 1965",
                        "Storeys: 20",
                        "Units: 150",
                        "Property type: PRIVATE",
                        "Management company: Acme Ltd"),
                state.getProfileLines());
        assertEquals(
                "Latest evaluation: 2025 (completed 2025-06-01) - score 78/100"
                        + " (proactive 40, reactive 38)",
                state.getLatestSummary());
        assertEquals(
                "Score up 8 points since the 2024 evaluation (70/100 -> 78/100).",
                state.getChangeSummary());
        assertEquals(
                List.of(
                        List.of("2024", "2024-05-01", "70/100", "36", "34", "1"),
                        List.of("2025", "2025-06-01", "78/100", "40", "38", "1")),
                state.getHistoryRows());
        assertEquals(
                List.of(
                        List.of("Safety", "Pest Control", "3/3", "Low"),
                        List.of("Common areas", "Lobby", "1/3", "Medium")),
                state.getCategoryRows());
        assertEquals(List.of("Lobby (Common areas): 1/3, Medium severity"), state.getDeficiencies());
        assertEquals(
                List.of("Pest Control: 1 -> 3 (up 2)", "Lobby: 2 -> 1 (down 1)"), state.getChanges());
    }

    @Test
    void describesScoreMovementInBothDirectionsAndWhenUnchanged() {
        assertEquals(
                "Score down 1 point since the 2024 evaluation (70/100 -> 69/100).", changeSummary(70, 69));
        assertEquals(
                "Score unchanged since the 2024 evaluation (70/100 -> 70/100).", changeSummary(70, 70));
        assertEquals(
                "Score up 2 points since the 2024 evaluation (70/100 -> 72/100).", changeSummary(70, 72));
    }

    @Test
    void saysSoWhenThereIsNothingToCompareWith() {
        building.addEvaluation(new Evaluation("100", 2024, null, 70, null, null, List.of()));

        show("100");

        assertEquals("No earlier evaluation to compare with.", viewModel.getState().getChangeSummary());
    }

    @Test
    void saysSoWhenAScoreIsMissing() {
        building.addEvaluation(new Evaluation("100", 2024, null, 70, null, null, List.of()));
        building.addEvaluation(new Evaluation("100", 2025, null, null, null, null, List.of()));

        show("100");

        assertEquals(
                "Score change since the 2024 evaluation is not available (a score is missing).",
                viewModel.getState().getChangeSummary());
        assertEquals("N/A", viewModel.getState().getHistoryRows().get(1).get(2));
    }

    @Test
    void formatsMissingDatesAndScoresInTheHistory() {
        building.addEvaluation(new Evaluation("100", 2024, null, 70, null, null, List.of()));

        show("100");

        HistoryState state = viewModel.getState();
        assertEquals(List.of("2024", "Not recorded", "70/100", "N/A", "N/A", "0"),
                state.getHistoryRows().get(0));
        assertEquals(
                "Latest evaluation: 2024 (date not recorded) - score 70/100 (proactive N/A, reactive N/A)",
                state.getLatestSummary());
    }

    @Test
    void showsAMessageWhenThereAreNoEvaluations() {
        show("100");

        HistoryState state = viewModel.getState();
        assertEquals("No evaluations are on record for this building.", state.getLatestSummary());
        assertEquals("", state.getChangeSummary());
        assertTrue(state.getHistoryRows().isEmpty());
        assertTrue(state.getCategoryRows().isEmpty());
        assertTrue(state.getDeficiencies().isEmpty());
        assertTrue(state.getChanges().isEmpty());
    }

    @Test
    void showsNotRecordedForMissingProfileDetails() {
        building = new Building("200", "", "", "", null, null, null, "", "", null, null);
        BuildingDataSource dataSource = query -> new BuildingSearchResult(List.of(building), false);
        new HistoryInteractor(dataSource, new HistoryPresenter(viewModel))
                .execute(new HistoryInputData("200"));

        HistoryState state = viewModel.getState();
        assertEquals("Building 200", state.getTitle());
        assertEquals(
                List.of(
                        "Building ID: 200",
                        "Address: Not recorded",
                        "Ward: Not recorded",
                        "Year built: N/A",
                        "Storeys: N/A",
                        "Units: N/A",
                        "Property type: Not recorded",
                        "Management company: Not recorded"),
                state.getProfileLines());
    }

    @Test
    void failureShowsOnlyTheMessage() {
        show("999");

        HistoryState state = viewModel.getState();
        assertEquals("No building found with ID 999.", state.getErrorMessage());
        assertEquals("", state.getTitle());
        assertTrue(state.getProfileLines().isEmpty());
        assertTrue(state.getHistoryRows().isEmpty());
    }

    @Test
    void listenersAreToldOncePerPresentationAndSeeTheNewState() {
        HistoryState before = viewModel.getState();
        List<Object> seen = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> seen.add(event.getNewValue()));

        show("100");
        show("999");

        assertEquals(
                List.of(HistoryViewModel.STATE_PROPERTY, HistoryViewModel.STATE_PROPERTY), events);
        assertEquals(2, seen.size());
        assertTrue(seen.get(0) != before);
        assertSame(viewModel.getState(), seen.get(1));
    }

    @Test
    void offlineDataShowsANotice() {
        fromCache = true;

        show("100");

        assertEquals(
                "Showing the offline BALLIOL sample; results may be out of date.",
                viewModel.getState().getNotice());
    }

    @Test
    void liveDataShowsNoNotice() {
        show("100");

        assertEquals("", viewModel.getState().getNotice());
    }

    @Test
    void tableColumnsMatchTheRows() {
        building.addEvaluation(new Evaluation("100", 2024, null, 70, null, null,
                List.of(item("Lobby", "Common areas", 2))));

        show("100");

        HistoryState state = viewModel.getState();
        assertEquals(HistoryViewModel.HISTORY_COLUMNS.size(), state.getHistoryRows().get(0).size());
        assertEquals(HistoryViewModel.CATEGORY_COLUMNS.size(), state.getCategoryRows().get(0).size());
    }

    private void show(String rsn) {
        interactor.execute(new HistoryInputData(rsn));
    }

    private String changeSummary(int previousScore, int latestScore) {
        building = new Building("100", "1 Balliol St", "12", "", null, null, null, "", "", null, null);
        building.addEvaluation(new Evaluation("100", 2024, null, previousScore, null, null, List.of()));
        building.addEvaluation(new Evaluation("100", 2025, null, latestScore, null, null, List.of()));
        show("100");
        return viewModel.getState().getChangeSummary();
    }

    private static EvaluationItem item(String name, String category, Integer score) {
        return new EvaluationItem(name, category, score, 1.0, "");
    }
}
