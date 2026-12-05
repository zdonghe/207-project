package interface_adapter.view_history;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.view_history.HistoryInputBoundary;
import use_case.view_history.HistoryInputData;

class HistoryControllerTest {

    @Test
    void executePassesTheBuildingIdToTheUseCase() {
        List<String> received = new ArrayList<>();
        HistoryInputBoundary interactor =
                (HistoryInputData inputData) -> received.add(inputData.getRsn());

        new HistoryController(interactor).execute("12345");

        assertEquals(List.of("12345"), received);
    }
}
