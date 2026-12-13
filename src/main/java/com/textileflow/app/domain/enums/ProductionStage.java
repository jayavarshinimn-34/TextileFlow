package com.textileflow.app.domain.enums;

public enum ProductionStage {
    YARN_SUPPLY(1, "Yarn supply", "Yarn"),
    DYEING(2, "Dyeing", "Dyeing"),
    WEAVING(3, "Weaving", "Weaving"),
    FINISHING(4, "Finishing", "Finishing"),
    RETAIL(5, "Retail", "Retail");

    private final int stepOrder;
    private final String label;
    private final String shortLabel;

    ProductionStage(int stepOrder, String label, String shortLabel) {
        this.stepOrder = stepOrder;
        this.label = label;
        this.shortLabel = shortLabel;
    }

    public int getStepOrder() { return stepOrder; }
    public String getLabel() { return label; }
    public String getShortLabel() { return shortLabel; }
}
