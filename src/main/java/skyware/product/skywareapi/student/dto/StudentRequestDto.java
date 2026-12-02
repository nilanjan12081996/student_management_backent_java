package skyware.product.skywareapi.student.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentRequestDto {

    // If id is provided -> update; if omitted / null -> create
    private Long id;

    @JsonAlias({"full_name", "fullName", "name"})
    private String fullName;

    @Email(message = "Valid email is required")
    private String email;

    @JsonAlias({"mobile", "phone", "phone_number", "phoneNumber"})
    private String mobile;

    private String avatar;

    @JsonAlias({"status_id", "statusId"})
    private Long statusId;

    @JsonAlias({"is_active", "isActive", "status"})
    private Integer isActive;

    @JsonAlias({"otp_verified", "otpVerified"})
    private Integer otpVerified;

    @JsonAlias({"is_verified", "isVerified"})
    private Integer isVerified;

    @JsonAlias({"added_by_superadmin", "addedBySuperadmin"})
    private Integer addedBySuperadmin;
}
