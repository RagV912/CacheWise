package com.cachewise.auth;
import java.time.LocalDateTime;
import jakarta.persistence.*;
@Entity @Table(name="user_accounts",uniqueConstraints={@UniqueConstraint(name="uk_user_accounts_username",columnNames="username"),@UniqueConstraint(name="uk_user_accounts_email",columnNames="email")})
public class UserAccount {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=100) private String fullName;
 @Column(nullable=false,length=50) private String username;
 @Column(nullable=false,length=150) private String email;
 @Column(nullable=false,length=100) private String passwordHash;
 @Column(nullable=false,length=20) private String role="USER";
 @Column(nullable=false) private boolean enabled=true;
 @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
 @PrePersist void onCreate(){createdAt=LocalDateTime.now();}
 public Long getId(){return id;} public String getFullName(){return fullName;} public String getUsername(){return username;} public String getEmail(){return email;} public String getRole(){return role;} public boolean isEnabled(){return enabled;} public LocalDateTime getCreatedAt(){return createdAt;} public String getPasswordHash(){return passwordHash;}
 public void setFullName(String v){fullName=v;} public void setUsername(String v){username=v;} public void setEmail(String v){email=v;} public void setPasswordHash(String v){passwordHash=v;} public void setRole(String v){role=v;} public void setEnabled(boolean v){enabled=v;}
}