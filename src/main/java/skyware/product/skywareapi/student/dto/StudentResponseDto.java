package skyware.product.skywareapi.student.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentResponseDto {
    private Long id;
    private String fullName;
    private String email;
    private String mobile;
    private String avatar;
    private Integer otp;
    private LocalDateTime otpExpire;
    private String oAuth;
    private String oauthProvider;
    private Long statusId;
    private Integer isActive;
    private Integer otpVerified;
    private Integer isVerified;
    private Integer addedBySuperadmin;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime updatedBy;
}
