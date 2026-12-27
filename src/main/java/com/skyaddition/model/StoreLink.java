package com.skyaddition.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class StoreLink {

    @Column(nullable = false, length = 80)
    private String storeName;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(length = 40)
    private String label;

    public StoreLink() {
    }

    public StoreLink(String storeName, String url, String label) {
        this.storeName = storeName;
        this.url = url;
        this.label = label;
    }

    public String getStoreName() {
        return storeName;
    }

    public void setStoreName(String storeName) {
        this.storeName = storeName;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }
}
