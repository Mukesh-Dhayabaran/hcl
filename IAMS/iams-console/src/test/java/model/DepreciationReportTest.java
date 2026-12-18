package model;

import com.iams.domain.model.DepreciationReport;
import com.iams.domain.model.DepreciationStrategy;
import com.iams.domain.model.StraightLineDepreciation;
import com.iams.domain.model.WrittenDownValueDepreciation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DepreciationReportTest {

    private static final double DELTA = 0.000001;

    @Test
    void defaultConstructorUsesStraightLineStrategy() {
        DepreciationReport report = new DepreciationReport(
                1L, 50_000, 5_000, 5, 2
        );

        assertEquals(9_000, report.getAnnualDepreciation(), DELTA);
        assertEquals(32_000, report.getCurrentValue(), DELTA);
        assertEquals(18_000, report.getAccumulatedDepreciation(), DELTA);
    }

    @Test
    void explicitWrittenDownValueStrategyIsUsed() {
        DepreciationReport report = new DepreciationReport(
                1L,
                50_000,
                5_000,
                5,
                2,
                new WrittenDownValueDepreciation()
        );

        double rate = 1 - Math.pow(5_000.0 / 50_000.0, 1.0 / 5);
        double expectedAnnual = 50_000 * rate;
        double expectedValue = 50_000 * Math.pow(1 - rate, 2);

        assertEquals(expectedAnnual, report.getAnnualDepreciation(), DELTA);
        assertEquals(expectedValue, report.getCurrentValue(), DELTA);
    }

    @Test
    void recordAccessorsAndCompatibilityGettersExposeComponents() {
        DepreciationStrategy strategy = new StraightLineDepreciation();
        DepreciationReport report = new DepreciationReport(
                7L, 50_000, 5_000, 5, 2, strategy
        );

        assertEquals(7, report.assetId());
        assertEquals(50_000, report.purchaseCost());
        assertEquals(5_000, report.residualValue());
        assertEquals(5, report.usefulLifeYears());
        assertEquals(2, report.elapsedYears());
        assertEquals(strategy, report.strategy());
        assertEquals(report.assetId(), report.getAssetId());
        assertEquals(report.purchaseCost(), report.getPurchaseCost());
        assertEquals(report.residualValue(), report.getResidualValue());
        assertEquals(report.usefulLifeYears(), report.getUsefulLifeYears());
        assertEquals(report.elapsedYears(), report.getElapsedYears());
    }

    @Test
    void recordUsesValueBasedEqualityForEqualComponents() {
        DepreciationStrategy strategy = new StraightLineDepreciation();
        DepreciationReport first = new DepreciationReport(
                1L, 50_000, 5_000, 5, 2, strategy
        );
        DepreciationReport second = new DepreciationReport(
                1L, 50_000, 5_000, 5, 2, strategy
        );

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(
                first,
                new DepreciationReport(
                        1L, 50_000, 5_000, 5, 2,
                        new StraightLineDepreciation()
                )
        );
    }

    @Test
    void constructorRejectsInvalidInputs() {
        assertValidationFailure(
                "Purchase cost must be greater than zero.",
                () -> new DepreciationReport(1L, 0, 5_000, 5, 1)
        );
        assertValidationFailure(
                "Purchase cost must be greater than zero.",
                () -> new DepreciationReport(1L, Double.NaN, 5_000, 5, 1)
        );
        assertValidationFailure(
                "Residual value must be between zero and purchase cost.",
                () -> new DepreciationReport(1L, 50_000, -1, 5, 1)
        );
        assertValidationFailure(
                "Residual value must be between zero and purchase cost.",
                () -> new DepreciationReport(1L, 50_000, 60_000, 5, 1)
        );
        assertValidationFailure(
                "Useful life must be greater than zero.",
                () -> new DepreciationReport(1L, 50_000, 5_000, 0, 1)
        );
        assertValidationFailure(
                "Elapsed years cannot be negative.",
                () -> new DepreciationReport(1L, 50_000, 5_000, 5, -1)
        );
        assertValidationFailure(
                "Depreciation strategy cannot be null.",
                () -> new DepreciationReport(
                        1L, 50_000, 5_000, 5, 1, null
                )
        );
    }

    private static void assertValidationFailure(
            String expectedMessage,
            org.junit.jupiter.api.function.Executable action) {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                action
        );
        assertEquals(expectedMessage, exception.getMessage());
    }
}
