package skyware.product.skywareapi.student.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "students")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name")
    private String fullName;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password")
    private String password;

    @Column(name = "mobile", length = 20)
    private String mobile;

    @Column(name = "avatar")
    private String avatar;

    @Column(name = "otp")
    private Integer otp;

    @Column(name = "otp_expire")
    private LocalDateTime otpExpire;

    @Column(name = "o_auth")
    private String oAuth;

    @Column(name = "oauth_provider")
    private String oauthProvider;

    @Column(name = "status_id")
    private Long statusId;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private Integer isActive = 1;

    @Builder.Default
    @Column(name = "otp_verified")
    private Integer otpVerified = 0;

    @Builder.Default
    @Column(name = "is_verified")
    private Integer isVerified = 0;

    @Builder.Default
    @Column(name = "added_by_superadmin")
    private Integer addedBySuperadmin = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "updated_by")
    private LocalDateTime updatedBy;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
        if (updatedBy == null) {
            updatedBy = LocalDateTime.now();
        }
        if (isActive == null) {
            isActive = 1;
        }
        if (otpVerified == null) {
            otpVerified = 0;
        }
        if (isVerified == null) {
            isVerified = 0;
        }
        if (addedBySuperadmin == null) {
            addedBySuperadmin = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        updatedBy = LocalDateTime.now();
    }
}
