package com.techtree.domain;

/**
 * Evolving RPG character classes driving the Phase 5 holographic developer card.
 * Level 1-3: Çırak (Apprentice)
 * Level 4-7: Battlemage
 * Level 8+:  Grand Architect
 */
public enum CharacterRank {
    APPRENTICE("Çırak", "Apprentice", 1, 3),
    BATTLEMAGE("Battlemage", "Battlemage", 4, 7),
    GRAND_ARCHITECT("Grand Architect", "Grand Architect", 8, Integer.MAX_VALUE);

    private final String displayTitleTr;
    private final String displayTitleEn;
    private final int minLevel;
    private final int maxLevel;

    CharacterRank(String displayTitleTr, String displayTitleEn, int minLevel, int maxLevel) {
        this.displayTitleTr = displayTitleTr;
        this.displayTitleEn = displayTitleEn;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
    }

    public static CharacterRank fromLevel(int level) {
        if (level >= GRAND_ARCHITECT.minLevel) {
            return GRAND_ARCHITECT;
        }
        if (level >= BATTLEMAGE.minLevel) {
            return BATTLEMAGE;
        }
        return APPRENTICE;
    }

    public String displayTitleTr() {
        return displayTitleTr;
    }

    public String displayTitleEn() {
        return displayTitleEn;
    }

    public int minLevel() {
        return minLevel;
    }

    public int maxLevel() {
        return maxLevel;
    }
}
