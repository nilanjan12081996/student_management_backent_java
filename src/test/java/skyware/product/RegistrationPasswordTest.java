package skyware.product;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BeanPropertyBindingResult;
import skyware.product.config.AuthLoginHelper;
import skyware.product.config.JwtUtil;
import skyware.product.error.ValidationError;
import skyware.product.skywareapi.company.controller.CompanyController;
import skyware.product.skywareapi.company.dto.CompanyRegisterRequestDto;
import skyware.product.skywareapi.company.entity.CompanyEntity;
import skyware.product.skywareapi.company.repository.CompanyRepository;
import skyware.product.skywareapi.company.service.CompanyEmailService;
import skyware.product.skywareapi.company.service.CompanyService;
import skyware.product.skywareapi.student.dto.StudentRegisterRequestDto;
import skyware.product.skywareapi.student.entity.StudentEntity;
import skyware.product.skywareapi.student.repository.StudentRepository;
import skyware.product.skywareapi.student.service.StudentEmailService;
import skyware.product.skywareapi.student.service.StudentService;
import skyware.product.skywareapi.teacher.controller.TeacherController;
import skyware.product.skywareapi.teacher.dto.TeacherRegisterRequestDto;
import skyware.product.skywareapi.teacher.entity.TeacherEntity;
import skyware.product.skywareapi.teacher.repository.TeacherCompanyMapRepository;
import skyware.product.skywareapi.teacher.repository.TeacherRepository;
import skyware.product.skywareapi.teacher.repository.TeacherSpecialisationMapRepository;
import skyware.product.skywareapi.teacher.service.TeacherEmailService;
import skyware.product.skywareapi.teacher.service.TeacherService;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationPasswordTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final AuthLoginHelper authLoginHelper = new AuthLoginHelper(passwordEncoder);
    private final JwtUtil jwtUtil = new JwtUtil();

    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private CompanyEmailService companyEmailService;
    @Mock
    private TeacherCompanyMapRepository teacherCompanyMapRepository;

    @Mock
    private TeacherRepository teacherRepository;
    @Mock
    private TeacherEmailService teacherEmailService;
    @Mock
    private TeacherSpecialisationMapRepository teacherSpecialisationMapRepository;

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private StudentEmailService studentEmailService;

    @Test
    void companyRegisterEncodesAndStoresPassword() {
        CompanyService service = new CompanyService(companyRepository, companyEmailService, teacherCompanyMapRepository, passwordEncoder, jwtUtil, authLoginHelper);
        when(companyRepository.findByEmail("org@example.com")).thenReturn(Optional.empty());
        when(companyRepository.findByPhone("9876543210")).thenReturn(Optional.empty());
        when(companyRepository.save(any(CompanyEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        CompanyRegisterRequestDto dto = CompanyRegisterRequestDto.builder()
                .name("Org One")
                .email("org@example.com")
                .password("Secret@123")
                .phone("9876543210")
                .domain("example.com")
                .build();

        service.register(dto);

        ArgumentCaptor<CompanyEntity> captor = ArgumentCaptor.forClass(CompanyEntity.class);
        verify(companyRepository).save(captor.capture());
        String savedPassword = captor.getValue().getPassword();
        assertNotNull(savedPassword);
        assertNotEquals("Secret@123", savedPassword);
        assertTrue(passwordEncoder.matches("Secret@123", savedPassword));
    }

    @Test
    void teacherRegisterEncodesAndStoresPassword() {
        TeacherService service = new TeacherService(teacherRepository, teacherEmailService, teacherCompanyMapRepository, teacherSpecialisationMapRepository, passwordEncoder, jwtUtil, authLoginHelper);
        when(teacherRepository.findByEmail("teacher@example.com")).thenReturn(Optional.empty());
        when(teacherRepository.findByPhone("9876543211")).thenReturn(Optional.empty());
        when(teacherRepository.save(any(TeacherEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        TeacherRegisterRequestDto dto = TeacherRegisterRequestDto.builder()
                .name("Teacher One")
                .email("teacher@example.com")
                .password("TeachPass@123")
                .phone("9876543211")
                .build();

        service.register(dto);

        ArgumentCaptor<TeacherEntity> captor = ArgumentCaptor.forClass(TeacherEntity.class);
        verify(teacherRepository).save(captor.capture());
        String savedPassword = captor.getValue().getPassword();
        assertNotNull(savedPassword);
        assertNotEquals("TeachPass@123", savedPassword);
        assertTrue(passwordEncoder.matches("TeachPass@123", savedPassword));
    }

    @Test
    void studentRegisterEncodesAndStoresPassword() {
        StudentService service = new StudentService(studentRepository, studentEmailService, passwordEncoder, jwtUtil, authLoginHelper);
        when(studentRepository.findByEmail("student@example.com")).thenReturn(Optional.empty());
        when(studentRepository.findByMobile("9876543212")).thenReturn(Optional.empty());
        when(studentRepository.save(any(StudentEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        StudentRegisterRequestDto dto = StudentRegisterRequestDto.builder()
                .fullName("Student One")
                .email("student@example.com")
                .password("StudPass@123")
                .mobile("9876543212")
                .build();

        service.registerStudent(dto);

        ArgumentCaptor<StudentEntity> captor = ArgumentCaptor.forClass(StudentEntity.class);
        verify(studentRepository).save(captor.capture());
        String savedPassword = captor.getValue().getPassword();
        assertNotNull(savedPassword);
        assertNotEquals("StudPass@123", savedPassword);
        assertTrue(passwordEncoder.matches("StudPass@123", savedPassword));
    }

    @Test
    void blankPasswordRejectedAcrossRegistrations() {
        CompanyService companyService = new CompanyService(companyRepository, companyEmailService, teacherCompanyMapRepository, passwordEncoder, jwtUtil, authLoginHelper);
        TeacherService teacherService = new TeacherService(teacherRepository, teacherEmailService, teacherCompanyMapRepository, teacherSpecialisationMapRepository, passwordEncoder, jwtUtil, authLoginHelper);
        StudentService studentService = new StudentService(studentRepository, studentEmailService, passwordEncoder, jwtUtil, authLoginHelper);

        CompanyRegisterRequestDto companyDto = CompanyRegisterRequestDto.builder()
                .name("Org").email("org@example.com").phone("9876543210").build();
        TeacherRegisterRequestDto teacherDto = TeacherRegisterRequestDto.builder()
                .name("Teacher").email("teacher@example.com").phone("9876543211").build();
        StudentRegisterRequestDto studentDto = StudentRegisterRequestDto.builder()
                .fullName("Student").email("student@example.com").mobile("9876543212").build();

        assertThrows(ValidationError.class, () -> companyService.register(companyDto));
        assertThrows(ValidationError.class, () -> teacherService.register(teacherDto));
        assertThrows(ValidationError.class, () -> studentService.registerStudent(studentDto));

        CompanyController companyController = new CompanyController(companyService, authLoginHelper);
        var companyRes = companyController.registerCompany(companyDto, new BeanPropertyBindingResult(companyDto, "companyDto"));
        assertEquals(422, companyRes.getStatusCode().value());
        assertEquals("Password is required", ((Map<?, ?>) ((Map<?, ?>) companyRes.getBody()).get("error")).get("password"));

        TeacherController teacherController = new TeacherController(teacherService, null, null, authLoginHelper);
        var teacherRes = teacherController.registerTeacher(teacherDto, new BeanPropertyBindingResult(teacherDto, "teacherDto"));
        assertEquals(422, teacherRes.getStatusCode().value());
        assertEquals("Password is required", ((Map<?, ?>) ((Map<?, ?>) teacherRes.getBody()).get("error")).get("password"));
    }
}
