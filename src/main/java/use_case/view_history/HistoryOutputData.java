package use_case.view_history;

import entity.Severity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Everything the presenter needs to show one building's evaluation history. */
public final class HistoryOutputData {
    private final Profile profile;
    private final List<EvaluationRow> history;
    private final EvaluationRow latest;
    private final EvaluationRow previous;
    private final Integer scoreDelta;
    private final List<ItemRow> deficiencies;
    private final List<CategoryRow> categories;
    private final List<ChangeRow> changes;
    private final boolean fromCache;

    /**
     * Creates the output.
     *
     * <p>{@code history} runs from the oldest to the newest evaluation. {@code latest} and {@code
     * previous} are null when there is no such evaluation, and {@code scoreDelta} is null unless
     * both of them have a current score. Deficiencies, categories and changes describe the latest
     * evaluation; changes are measured against the previous one.
     */
    public HistoryOutputData(
            Profile profile,
            List<EvaluationRow> history,
            EvaluationRow latest,
            EvaluationRow previous,
            Integer scoreDelta,
            List<ItemRow> deficiencies,
            List<CategoryRow> categories,
            List<ChangeRow> changes,
            boolean fromCache) {
        this.profile = profile;
        this.history = List.copyOf(history);
        this.latest = latest;
        this.previous = previous;
        this.scoreDelta = scoreDelta;
        this.deficiencies = List.copyOf(deficiencies);
        this.categories = List.copyOf(categories);
        this.changes = List.copyOf(changes);
        this.fromCache = fromCache;
    }

    /** Returns whether the building came from cached (possibly out of date) data. */
    public boolean isFromCache() {
        return fromCache;
    }

    public Profile getProfile() {
        return profile;
    }

    /** Returns every evaluation, oldest first. */
    public List<EvaluationRow> getHistory() {
        return history;
    }

    /** Returns the newest evaluation, when the building has any. */
    public Optional<EvaluationRow> getLatest() {
        return Optional.ofNullable(latest);
    }

    /** Returns the evaluation before the newest one, when there is one. */
    public Optional<EvaluationRow> getPrevious() {
        return Optional.ofNullable(previous);
    }

    /** Returns latest minus previous current score, when both are known. */
    public Optional<Integer> getScoreDelta() {
        return Optional.ofNullable(scoreDelta);
    }

    /** Returns the latest evaluation's deficiencies, worst first. */
    public List<ItemRow> getDeficiencies() {
        return deficiencies;
    }

    /** Returns the latest evaluation's items grouped by category, in order of appearance. */
    public List<CategoryRow> getCategories() {
        return categories;
    }

    /** Returns the items whose score changed since the previous evaluation. */
    public List<ChangeRow> getChanges() {
        return changes;
    }

    /** Registration details of the building. */
    public static final class Profile {
        private final String rsn;
        private final String displayName;
        private final String address;
        private final String ward;
        private final String wardName;
        private final Integer yearBuilt;
        private final Integer storeys;
        private final Integer units;
        private final String propertyType;
        private final String managementCompany;

        /** Creates a profile. Missing numbers are null and missing text is empty. */
        public Profile(
                String rsn,
                String displayName,
                String address,
                String ward,
                String wardName,
                Integer yearBuilt,
                Integer storeys,
                Integer units,
                String propertyType,
                String managementCompany) {
            this.rsn = rsn;
            this.displayName = displayName;
            this.address = address;
            this.ward = ward;
            this.wardName = wardName;
            this.yearBuilt = yearBuilt;
            this.storeys = storeys;
            this.units = units;
            this.propertyType = propertyType;
            this.managementCompany = managementCompany;
        }

        public String getRsn() {
            return rsn;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getAddress() {
            return address;
        }

        public String getWard() {
            return ward;
        }

        public String getWardName() {
            return wardName;
        }

        public Integer getYearBuilt() {
            return yearBuilt;
        }

        public Integer getStoreys() {
            return storeys;
        }

        public Integer getUnits() {
            return units;
        }

        public String getPropertyType() {
            return propertyType;
        }

        public String getManagementCompany() {
            return managementCompany;
        }
    }

    /** One evaluation in the score history. */
    public static final class EvaluationRow {
        private final int year;
        private final LocalDate completedOn;
        private final Integer currentScore;
        private final Integer proactiveScore;
        private final Integer reactiveScore;
        private final int deficiencyCount;

        /** Creates a row. A missing date or score is null. */
        public EvaluationRow(
                int year,
                LocalDate completedOn,
                Integer currentScore,
                Integer proactiveScore,
                Integer reactiveScore,
                int deficiencyCount) {
            this.year = year;
            this.completedOn = completedOn;
            this.currentScore = currentScore;
            this.proactiveScore = proactiveScore;
            this.reactiveScore = reactiveScore;
            this.deficiencyCount = deficiencyCount;
        }

        public int getYear() {
            return year;
        }

        public LocalDate getCompletedOn() {
            return completedOn;
        }

        public Integer getCurrentScore() {
            return currentScore;
        }

        public Integer getProactiveScore() {
            return proactiveScore;
        }

        public Integer getReactiveScore() {
            return reactiveScore;
        }

        public int getDeficiencyCount() {
            return deficiencyCount;
        }
    }

    /** One scored item of the latest evaluation. */
    public static final class ItemRow {
        private final String name;
        private final String category;
        private final Integer score;
        private final Severity severity;
        private final String description;

        /** Creates a row. A null score means the item did not apply to this building. */
        public ItemRow(
                String name, String category, Integer score, Severity severity, String description) {
            this.name = name;
            this.category = category;
            this.score = score;
            this.severity = severity;
            this.description = description;
        }

        public String getName() {
            return name;
        }

        public String getCategory() {
            return category;
        }

        public Integer getScore() {
            return score;
        }

        public Severity getSeverity() {
            return severity;
        }

        public String getDescription() {
            return description;
        }
    }

    /** The items of the latest evaluation that belong to one category. */
    public static final class CategoryRow {
        private final String category;
        private final List<ItemRow> items;

        /** Creates a category with its items. */
        public CategoryRow(String category, List<ItemRow> items) {
            this.category = category;
            this.items = List.copyOf(items);
        }

        public String getCategory() {
            return category;
        }

        public List<ItemRow> getItems() {
            return items;
        }
    }

    /** A change to one item's score between the previous and the latest evaluation. */
    public static final class ChangeRow {
        private final String itemName;
        private final int previousScore;
        private final int currentScore;

        /** Creates a change record. */
        public ChangeRow(String itemName, int previousScore, int currentScore) {
            this.itemName = itemName;
            this.previousScore = previousScore;
            this.currentScore = currentScore;
        }

        public String getItemName() {
            return itemName;
        }

        public int getPreviousScore() {
            return previousScore;
        }

        public int getCurrentScore() {
            return currentScore;
        }

        /** Returns the signed difference between the current and previous scores. */
        public int getDelta() {
            return currentScore - previousScore;
        }
    }
}
