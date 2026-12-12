package com.fintrack.entity;
import jakarta.persistence.*; import java.time.LocalDateTime; import java.util.*;
@Entity @Table(name="users",uniqueConstraints=@UniqueConstraint(name="uk_users_username",columnNames="username"))
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=50) private String username;
 @Column(name="password_hash",nullable=false,length=100) private String passwordHash;
 @Column(nullable=false) private boolean enabled=true;
 @OneToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="client_id",nullable=false,unique=true) private Client client;
 @ManyToMany(fetch=FetchType.EAGER) @JoinTable(name="users_roles",joinColumns=@JoinColumn(name="user_id"),inverseJoinColumns=@JoinColumn(name="role_id")) private Set<Role> roles=new HashSet<>();
 @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
 protected User(){} public User(String username,String passwordHash,Client client){this.username=username;this.passwordHash=passwordHash;this.client=client;}
 @PrePersist void create(){createdAt=LocalDateTime.now();}
 public void changePassword(String hash) {passwordHash=hash;}
 public Long getId(){return id;} public String getUsername(){return username;} public String getPasswordHash(){return passwordHash;} public boolean isEnabled(){return enabled;} public Client getClient(){return client;} public Set<Role> getRoles(){return roles;} public LocalDateTime getCreatedAt(){return createdAt;}
}
