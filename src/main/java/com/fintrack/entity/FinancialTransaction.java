package com.fintrack.entity;
import jakarta.persistence.*; import java.math.BigDecimal; import java.time.LocalDateTime;
@MappedSuperclass public abstract class FinancialTransaction {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) protected Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="client_id",nullable=false) protected Client client;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="category_id",nullable=false) protected Category category;
 @Column(nullable=false,precision=12,scale=2) protected BigDecimal amount;
 @Column(name="date_time",nullable=false) protected LocalDateTime dateTime;
 @Column(length=500) protected String description;
 @Column(nullable=false,updatable=false) protected LocalDateTime createdAt;
 @Column(nullable=false) protected LocalDateTime updatedAt;
 protected FinancialTransaction(){} protected FinancialTransaction(Client c,Category cat,BigDecimal a,LocalDateTime dt,String d){client=c;category=cat;amount=a;dateTime=dt;description=d;}
 @PrePersist void create(){createdAt=updatedAt=LocalDateTime.now();} @PreUpdate void updateTime(){updatedAt=LocalDateTime.now();}
 public void update(Category cat,BigDecimal a,LocalDateTime dt,String d){category=cat;amount=a;dateTime=dt;description=d;}
 public Long getId(){return id;} public Client getClient(){return client;} public Category getCategory(){return category;} public BigDecimal getAmount(){return amount;} public LocalDateTime getDateTime(){return dateTime;} public String getDescription(){return description;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
}
