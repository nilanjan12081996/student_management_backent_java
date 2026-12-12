package skyware.product.skywareapi.teacher.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherLoginResponseDto {
    private String token;
    private String role;
    private TeacherResponseDto teacher;
}
