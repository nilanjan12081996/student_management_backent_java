package skyware.product.skywareapi.student.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentLoginResponseDto {
    private String token;
    private String role;
    private StudentResponseDto student;
}
