/*
 * Decompiled with CFR 0.152.
 * Manually restored to valid Java enum syntax.
 */
package com.neweconomy.plugin.data;

public enum Achievement {
    FIRST_MONEY("First Money", "Earn your first coins", 1.0, 50.0),
    HUNDRED_CLUB("Clube dos 100", "Acumule 100 moedas", 100.0, 100.0),
    THOUSAND_CLUB("Clube dos 1000", "Acumule 1.000 moedas", 1000.0, 500.0),
    MILLIONAIRE("Millionaire", "Acumule 10.000 moedas", 10000.0, 2000.0),
    FIRST_TRANSFER("First Transfer", "Make your first transfer", 0.0, 25.0),
    GENEROUS("Generoso", "Doe 1.000 moedas no total", 1000.0, 300.0),
    BANKER("Banqueiro", "Deposit 5,000 coins in the bank", 5000.0, 750.0),
    LOAN_FREE("Debt Free", "Pay off a loan completely", 0.0, 200.0),
    DAILY_WARRIOR("Daily Warrior", "Maintain a 7-day streak", 7.0, 500.0),
    DEDICATED("Dedicado", "Maintain a 30-day streak", 30.0, 2500.0);

    private final String name;
    private final String description;
    private final double requirement;
    private final double reward;

    Achievement(String name, String description, double requirement, double reward) {
        this.name = name;
        this.description = description;
        this.requirement = requirement;
        this.reward = reward;
    }

    public String getName() {
        return this.name;
    }

    public String getDescription() {
        return this.description;
    }

    public double getRequirement() {
        return this.requirement;
    }

    public double getReward() {
        return this.reward;
    }
}
