package model;

public record DepreciationReport(
        int assetId,
        double purchaseCost,
        double residualValue,
        int usefulLifeYears,
        int elapsedYears,
        DepreciationStrategy strategy) {

    public DepreciationReport(
            int assetId,
            double purchaseCost,
            double residualValue,
            int usefulLifeYears,
            int elapsedYears) {
        this(
                assetId,
                purchaseCost,
                residualValue,
                usefulLifeYears,
                elapsedYears,
                new StraightLineDepreciation()
        );
    }

    public DepreciationReport {
        if (!Double.isFinite(purchaseCost) || purchaseCost <= 0) {
            throw new IllegalArgumentException(
                    "Purchase cost must be greater than zero."
            );
        }

        if (!Double.isFinite(residualValue)
                || residualValue < 0
                || residualValue > purchaseCost) {
            throw new IllegalArgumentException(
                    "Residual value must be between zero and purchase cost."
            );
        }

        if (usefulLifeYears <= 0) {
            throw new IllegalArgumentException(
                    "Useful life must be greater than zero."
            );
        }

        if (elapsedYears < 0) {
            throw new IllegalArgumentException(
                    "Elapsed years cannot be negative."
            );
        }

        if (strategy == null) {
            throw new IllegalArgumentException(
                    "Depreciation strategy cannot be null."
            );
        }
    }

    public int getAssetId() {
        return assetId;
    }

    public double getPurchaseCost() {
        return purchaseCost;
    }

    public double getResidualValue() {
        return residualValue;
    }

    public int getUsefulLifeYears() {
        return usefulLifeYears;
    }

    public int getElapsedYears() {
        return elapsedYears;
    }

    public double getAnnualDepreciation() {
        return strategy.calculateAnnualDepreciation(
                purchaseCost, residualValue, usefulLifeYears
        );
    }

    public double getAccumulatedDepreciation() {
        return purchaseCost - getCurrentValue();
    }

    public double getCurrentValue() {
        return strategy.calculateCurrentValue(
                purchaseCost, residualValue, usefulLifeYears, elapsedYears
        );
    }
}
