package com.gitupskill.events;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.kafka")
public class KafkaEventProperties {

    private boolean enabled = true;
    private boolean listenerEnabled = true;
    private String scanCompletedTopic = "gitupskill.scan.completed";
    private String levelUpTopic = "gitupskill.user.leveled-up";
    private String cardAssetReadyTopic = "gitupskill.card.asset-ready";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isListenerEnabled() {
        return listenerEnabled;
    }

    public void setListenerEnabled(boolean listenerEnabled) {
        this.listenerEnabled = listenerEnabled;
    }

    public String getScanCompletedTopic() {
        return scanCompletedTopic;
    }

    public void setScanCompletedTopic(String scanCompletedTopic) {
        this.scanCompletedTopic = scanCompletedTopic;
    }

    public String getLevelUpTopic() {
        return levelUpTopic;
    }

    public void setLevelUpTopic(String levelUpTopic) {
        this.levelUpTopic = levelUpTopic;
    }

    public String getCardAssetReadyTopic() {
        return cardAssetReadyTopic;
    }

    public void setCardAssetReadyTopic(String cardAssetReadyTopic) {
        this.cardAssetReadyTopic = cardAssetReadyTopic;
    }
}
