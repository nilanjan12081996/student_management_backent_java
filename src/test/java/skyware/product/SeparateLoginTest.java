package skyware.product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import skyware.product.config.AuthLoginHelper;
import skyware.product.config.JwtUtil;
import skyware.product.error.ValidationError;
import skyware.product.skywareapi.admin.repository.AdminRepository;
import skyware.product.skywareapi.company.controller.CompanyController;
import skyware.product.skywareapi.company.dto.CompanyLoginResponseDto;
import skyware.product.skywareapi.company.entity.CompanyEntity;
import skyware.product.skywareapi.company.repository.CompanyRepository;
import skyware.product.skywareapi.company.service.CompanyEmailService;
import skyware.product.skywareapi.company.service.CompanyService;
import skyware.product.skywareapi.role.repository.RoleRepository;
import skyware.product.skywareapi.student.controller.StudentController;
import skyware.product.skywareapi.student.dto.StudentLoginResponseDto;
import skyware.product.skywareapi.student.entity.StudentEntity;
import skyware.product.skywareapi.student.repository.StudentRepository;
import skyware.product.skywareapi.student.service.StudentEmailService;
import skyware.product.skywareapi.student.service.StudentService;
import skyware.product.skywareapi.superadmin.dto.LoginPayloadDto;
import skyware.product.skywareapi.superadmin.repository.SuperAdminRepository;
import skyware.product.skywareapi.superadmin.service.EmailService;
import skyware.product.skywareapi.superadmin.service.SuperAdminService;
import skyware.product.skywareapi.teacher.controller.TeacherController;
import skyware.product.skywareapi.teacher.dto.TeacherLoginResponseDto;
import skyware.product.skywareapi.teacher.entity.TeacherEntity;
import skyware.product.skywareapi.teacher.repository.TeacherCompanyMapRepository;
import skyware.product.skywareapi.teacher.repository.TeacherRepository;
import skyware.product.skywareapi.teacher.repository.TeacherSpecialisationMapRepository;
import skyware.product.skywareapi.teacher.service.TeacherEmailService;
import skyware.product.skywareapi.teacher.service.TeacherService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SeparateLoginTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final AuthLoginHelper authLoginHelper = new AuthLoginHelper(passwordEncoder);
    private JwtUtil jwtUtil;

    private CompanyService companyService;
    private TeacherService teacherService;
    private StudentService studentService;
    private SuperAdminService superAdminService;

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

    @Mock
    private SuperAdminRepository superAdminRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private AdminRepository adminRepository;
    @Mock
    private RoleRepository roleRepository;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "skyware_product_secret_key_which_should_be_long_enough_for_hmac_sha256");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 86400000L);

        companyService = new CompanyService(companyRepository, companyEmailService, teacherCompanyMapRepository, passwordEncoder, jwtUtil, authLoginHelper);
        teacherService = new TeacherService(teacherRepository, teacherEmailService, teacherCompanyMapRepository, teacherSpecialisationMapRepository, passwordEncoder, jwtUtil, authLoginHelper);
        studentService = new StudentService(studentRepository, studentEmailService, passwordEncoder, jwtUtil, authLoginHelper);
        superAdminService = new SuperAdminService(superAdminRepository, passwordEncoder, jwtUtil, emailService, adminRepository, roleRepository);
    }

    @Test
    void companyLoginSucceedsAndEndpointRoutesCleanly() throws Exception {
        CompanyEntity company = CompanyEntity.builder()
                .id(12L)
                .name("Test Company")
                .email("company@yopmail.com")
                .password(passwordEncoder.encode("Comp@123"))
                .phone("9876543210")
                .adminApprove(1)
                .status(1)
                .build();

        when(companyRepository.findByEmail("company@yopmail.com")).thenReturn(Optional.of(company));

        CompanyLoginResponseDto res = companyService.login(new LoginPayloadDto("company@yopmail.com", "Comp@123"));
        assertEquals("COMPANY", res.getRole());
        assertEquals(12L, res.getCompany().getId());
        assertEquals("COMPANY", jwtUtil.extractAllClaims(res.getToken()).get("role", String.class));

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new CompanyController(companyService, authLoginHelper)).build();
        mockMvc.perform(post("/skyware/api/company/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"company@yopmail.com\",\"password\":\"Comp@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.role").value("COMPANY"))
                .andExpect(jsonPath("$.data.company.email").value("company@yopmail.com"))
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        mockMvc.perform(post("/skyware/api/organaisation/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"company@yopmail.com\",\"password\":\"Comp@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.role").value("COMPANY"))
                .andExpect(jsonPath("$.data.company.email").value("company@yopmail.com"))
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    void companyLoginFailsWhenAdminApproveIsZero() {
        CompanyEntity company = CompanyEntity.builder()
                .id(13L)
                .name("Pending Company")
                .email("pending@yopmail.com")
                .password(passwordEncoder.encode("Comp@123"))
                .phone("9876543212")
                .adminApprove(0)
                .build();

        when(companyRepository.findByEmail("pending@yopmail.com")).thenReturn(Optional.of(company));

        ValidationError err = assertThrows(ValidationError.class,
                () -> companyService.login(new LoginPayloadDto("pending@yopmail.com", "Comp@123")));
        assertEquals("Company account is not approved by admin yet", err.getMessage());
    }

    @Test
    void teacherLoginSucceedsAndEndpointRoutesCleanly() throws Exception {
        TeacherEntity teacher = TeacherEntity.builder()
                .id(1L)
                .name("Jane Doe")
                .email("teacher@yopmail.com")
                .password(passwordEncoder.encode("Teach@123"))
                .phone("9876543210")
                .status(1)
                .build();

        when(teacherRepository.findByEmail("teacher@yopmail.com")).thenReturn(Optional.of(teacher));

        TeacherLoginResponseDto res = teacherService.login(new LoginPayloadDto("teacher@yopmail.com", "Teach@123"));
        assertEquals("TEACHER", res.getRole());
        assertEquals(1L, res.getTeacher().getId());
        assertEquals("TEACHER", jwtUtil.extractAllClaims(res.getToken()).get("role", String.class));

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new TeacherController(teacherService, null, null, authLoginHelper)).build();
        mockMvc.perform(post("/skyware/api/teacher/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"teacher@yopmail.com\",\"password\":\"Teach@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.role").value("TEACHER"))
                .andExpect(jsonPath("$.data.teacher.email").value("teacher@yopmail.com"))
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    void teacherLoginFailsWhenStatusIsZero() {
        TeacherEntity teacher = TeacherEntity.builder()
                .id(5L)
                .name("Inactive Teacher")
                .email("inactive.teacher@yopmail.com")
                .password(passwordEncoder.encode("Teach@123"))
                .phone("9876543299")
                .status(0)
                .build();

        when(teacherRepository.findByEmail("inactive.teacher@yopmail.com")).thenReturn(Optional.of(teacher));

        ValidationError err = assertThrows(ValidationError.class,
                () -> teacherService.login(new LoginPayloadDto("inactive.teacher@yopmail.com", "Teach@123")));
        assertEquals("Teacher account is not active", err.getMessage());
    }

    @Test
    void studentLoginSucceedsAndEndpointRoutesCleanly() throws Exception {
        StudentEntity student = StudentEntity.builder()
                .id(10L)
                .fullName("Student One")
                .email("student@yopmail.com")
                .password(passwordEncoder.encode("Stud@123"))
                .mobile("9876543215")
                .isActive(1)
                .build();

        when(studentRepository.findByEmail("student@yopmail.com")).thenReturn(Optional.of(student));

        StudentLoginResponseDto res = studentService.login(new LoginPayloadDto("student@yopmail.com", "Stud@123"));
        assertEquals("STUDENT", res.getRole());
        assertEquals(10L, res.getStudent().getId());
        assertEquals("STUDENT", jwtUtil.extractAllClaims(res.getToken()).get("role", String.class));

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StudentController(studentService, authLoginHelper)).build();
        mockMvc.perform(post("/skyware/api/student/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"student@yopmail.com\",\"password\":\"Stud@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.student.email").value("student@yopmail.com"))
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    void studentLoginFailsWhenIsActiveIsZeroAndCrossPortalRejected() {
        StudentEntity student = StudentEntity.builder()
                .id(11L)
                .fullName("Inactive Student")
                .email("inactive.student@yopmail.com")
                .password(passwordEncoder.encode("Stud@123"))
                .mobile("9876543216")
                .isActive(0)
                .build();

        when(studentRepository.findByEmail("inactive.student@yopmail.com")).thenReturn(Optional.of(student));

        ValidationError inactiveErr = assertThrows(ValidationError.class,
                () -> studentService.login(new LoginPayloadDto("inactive.student@yopmail.com", "Stud@123")));
        assertEquals("Student account is not active", inactiveErr.getMessage());

        when(companyRepository.findByEmail("teacher@yopmail.com")).thenReturn(Optional.empty());
        assertThrows(ValidationError.class,
                () -> companyService.login(new LoginPayloadDto("teacher@yopmail.com", "Teach@123")));

        when(superAdminRepository.findByEmail("teacher@yopmail.com")).thenReturn(Optional.empty());
        when(adminRepository.findByEmail("teacher@yopmail.com")).thenReturn(Optional.empty());
        assertThrows(ValidationError.class,
                () -> superAdminService.login(new LoginPayloadDto("teacher@yopmail.com", "Teach@123")));
    }
}
