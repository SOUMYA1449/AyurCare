package com.ayurcare.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class User {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@Column(nullable = false, length = 100)
	private String fullName;
	@Column(nullable = false, unique = true, length = 160)
	private String email;
	@Column(nullable = false, length = 20)
	private String phone;
	@Column(nullable = false)
	private String password;
	@Column(nullable = false)
	private LocalDateTime createdAt = LocalDateTime.now();
	@Column(nullable = false, length = 20)
	private String role = "USER";

	protected User() {
	}

	public User(String fullName, String email, String phone, String password) {
		this.fullName = fullName;
		this.email = email;
		this.phone = phone;
		this.password = password;
	}

	public Long getId() {
		return id;
	}

	public String getFullName() {
		return fullName;
	}

	public String getEmail() {
		return email;
	}

	public String getPhone() {
		return phone;
	}

	public String getPassword() {
		return password;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String role) {
		this.role = role;
	}
	
}
