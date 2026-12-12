package skyware.product.skywareapi.student.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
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
public class StudentRegisterRequestDto {

    @NotBlank(message = "Full name is required")
    @JsonAlias({"full_name", "fullName", "name"})
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Valid email is required")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    @JsonAlias({"mobile", "phone", "phone_number", "phoneNumber"})
    private String mobile;
}
