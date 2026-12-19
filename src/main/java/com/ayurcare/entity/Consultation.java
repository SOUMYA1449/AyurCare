package com.ayurcare.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "consultations")
public class Consultation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User user;

    @Column(nullable = false, length = 100)
    private String patientName;

    @Column(nullable = false, length = 20)
    private String patientPhone;

    @Column(nullable = false, length = 20)
    private String age;

    @Column(nullable = false, length = 20)
    private String gender;

    @Column(nullable = false, length = 1000)
    private String concern;

    @Column(length = 1000)
    private String allergies;

    @Column(length = 255)
    private String attachmentName;

    @Column(length = 500)
    private String attachmentPath;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(nullable = false)
    private LocalDateTime submittedAt = LocalDateTime.now();

    protected Consultation() {
    }

    public Consultation(User user, String patientName, String patientPhone, String age, String gender, String concern,
                        String allergies, String attachmentName, String attachmentPath) {
        this.user = user;
        this.patientName = patientName;
        this.patientPhone = patientPhone;
        this.age = age;
        this.gender = gender;
        this.concern = concern;
        this.allergies = allergies;
        this.attachmentName = attachmentName;
        this.attachmentPath = attachmentPath;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getPatientPhone() {
        return patientPhone;
    }

    public String getAge() {
        return age;
    }

    public String getGender() {
        return gender;
    }

    public String getConcern() {
        return concern;
    }

    public String getAllergies() {
        return allergies;
    }

    public String getAttachmentName() {
        return attachmentName;
    }

    public String getAttachmentPath() {
        return attachmentPath;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }
}