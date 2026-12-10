package com.gitupskill.domain;

/**
 * Six-tier LoL-style collectible rank frame progression:
 * Level 1-2:   Bronze
 * Level 3-4:   Silver
 * Level 5-6:   Gold
 * Level 7-8:   Platinum
 * Level 9-10:  Diamond
 * Level 11+:   Grand Architect
 */
public enum CharacterRank {
    BRONZE("Bronze", "Bronze", 1, 2),
    SILVER("Silver", "Silver", 3, 4),
    GOLD("Gold", "Gold", 5, 6),
    PLATINUM("Platinum", "Platinum", 7, 8),
    DIAMOND("Diamond", "Diamond", 9, 10),
    GRAND_ARCHITECT("Grand Architect", "Grand Architect", 11, Integer.MAX_VALUE);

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
        return fromLevelAndDepth(level, 100);
    }

    /**
     * Resolves rank from both XP level and Engineering Depth score (0-100):
     * - Diamond requires depthScore >= 55
     * - Grand Architect requires depthScore >= 75
     */
    public static CharacterRank fromLevelAndDepth(int level, int depthScore) {
        if (level >= GRAND_ARCHITECT.minLevel && depthScore >= 75) {
            return GRAND_ARCHITECT;
        }
        if (level >= DIAMOND.minLevel && depthScore >= 55) {
            return DIAMOND;
        }
        if (level >= PLATINUM.minLevel) {
            return PLATINUM;
        }
        if (level >= GOLD.minLevel) {
            return GOLD;
        }
        if (level >= SILVER.minLevel) {
            return SILVER;
        }
        return BRONZE;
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
