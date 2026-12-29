package com.skyaddition.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "support_tickets", indexes = {
        @Index(name = "idx_support_ticket_code", columnList = "ticketCode", unique = true),
        @Index(name = "idx_support_ticket_status", columnList = "status")
})
public class SupportTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 24)
    private String ticketCode;

    @Column(nullable = false, length = 120)
    private String customerName;

    @Column(nullable = false, length = 180)
    private String customerEmail;

    private Long productId;

    @Column(length = 180)
    private String productTitle;

    @Column(length = 16)
    private String productIcao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SupportTicketCategory category = SupportTicketCategory.INSTALLATION;

    @Column(nullable = false, length = 60)
    private String simulator = "MSFS 2024";

    @Column(length = 40)
    private String sceneryVersion;

    @Column(length = 80)
    private String purchaseStore;

    @Column(length = 100)
    private String orderReference;

    @Column(nullable = false, length = 200)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SupportTicketStatus status = SupportTicketStatus.OPEN;

    @Column(nullable = false)
    private boolean notifyOnReply = true;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("createdAt ASC, id ASC")
    private List<SupportTicketMessage> messages = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    @PrePersist
    public void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void touchUpdatedAt() {
        this.updatedAt = Instant.now();
    }

    public void addMessage(SupportTicketMessage message) {
        message.setTicket(this);
        this.messages.add(message);
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTicketCode() {
        return ticketCode;
    }

    public void setTicketCode(String ticketCode) {
        this.ticketCode = ticketCode;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductTitle() {
        return productTitle;
    }

    public void setProductTitle(String productTitle) {
        this.productTitle = productTitle;
    }

    public String getProductIcao() {
        return productIcao;
    }

    public void setProductIcao(String productIcao) {
        this.productIcao = productIcao;
    }

    public SupportTicketCategory getCategory() {
        return category;
    }

    public void setCategory(SupportTicketCategory category) {
        this.category = category;
    }

    public String getSimulator() {
        return simulator;
    }

    public void setSimulator(String simulator) {
        this.simulator = simulator;
    }

    public String getSceneryVersion() {
        return sceneryVersion;
    }

    public void setSceneryVersion(String sceneryVersion) {
        this.sceneryVersion = sceneryVersion;
    }

    public String getPurchaseStore() {
        return purchaseStore;
    }

    public void setPurchaseStore(String purchaseStore) {
        this.purchaseStore = purchaseStore;
    }

    public String getOrderReference() {
        return orderReference;
    }

    public void setOrderReference(String orderReference) {
        this.orderReference = orderReference;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public SupportTicketStatus getStatus() {
        return status;
    }

    public void setStatus(SupportTicketStatus status) {
        this.status = status;
    }

    public boolean isNotifyOnReply() {
        return notifyOnReply;
    }

    public void setNotifyOnReply(boolean notifyOnReply) {
        this.notifyOnReply = notifyOnReply;
    }

    public List<SupportTicketMessage> getMessages() {
        return messages;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
