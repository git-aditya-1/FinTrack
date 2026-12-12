package com.fintrack.entity;
import jakarta.persistence.*;
@Entity @Table(name="categories") public class Category {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=80) private String name;
 @Enumerated(EnumType.STRING) @Column(name="transaction_type",nullable=false,length=10) private TransactionType transactionType;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="owner_id") private Client owner;
 @Column(nullable=false) private boolean active=true;
 protected Category(){} public Category(String name,TransactionType type,Client owner){this.name=name;this.transactionType=type;this.owner=owner;}
 public Long getId(){return id;} public String getName(){return name;} public TransactionType getTransactionType(){return transactionType;} public Client getOwner(){return owner;} public boolean isActive(){return active;} public void rename(String name){this.name=name;} public void activate(){active=true;} public void deactivate(){active=false;}
}
