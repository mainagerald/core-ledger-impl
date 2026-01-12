package com.prep.ledger.domain.enums;

public enum Currency {
    KES("Kenyan Shilling"),
    TZS("Tanzanian Shilling"),
    UGX("Ugandan Shilling"),
    USD("US Dollar"),
    EUR("Euro");

    private final String displayName;

    Currency(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCode() {
        return this.name();
    }
}
