package skyware.product.skywareapi.teacher.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TeacherRegisterRequestDto {

    @NotBlank(message = "Teacher name is required")
    @JsonAlias({"name", "fullName", "full_name"})
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Valid email is required")
    private String email;

    private String password;

    @NotBlank(message = "Phone number is required")
    @JsonAlias({"phone", "phoneNumber", "phone_number", "mobile"})
    private String phone;

    private Integer status;

    private Integer createdBySuperadmin;
}
