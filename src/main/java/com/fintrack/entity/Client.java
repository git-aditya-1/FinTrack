package com.fintrack.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="clients", uniqueConstraints=@UniqueConstraint(name="uk_clients_email", columnNames="email"))
public class Client {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=80) private String firstName;
 @Column(nullable=false,length=80) private String lastName;
 @Column(nullable=false,length=254) private String email;
 @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
 protected Client() {}
 public Client(String firstName,String lastName,String email){this.firstName=firstName;this.lastName=lastName;this.email=email;}
 @PrePersist void create(){createdAt=LocalDateTime.now();}
 public void updateProfile(String first, String last, String mail) {firstName=first;lastName=last;email=mail;}
 public Long getId(){return id;} public String getFirstName(){return firstName;} public String getLastName(){return lastName;} public String getEmail(){return email;} public LocalDateTime getCreatedAt(){return createdAt;}
}
