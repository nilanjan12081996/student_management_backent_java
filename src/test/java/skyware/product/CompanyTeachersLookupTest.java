package skyware.product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import skyware.product.config.JwtUserDetails;
import skyware.product.skywareapi.company.entity.CompanyEntity;
import skyware.product.skywareapi.company.repository.CompanyRepository;
import skyware.product.skywareapi.teacher.controller.TeacherCompanyMapController;
import skyware.product.skywareapi.teacher.dto.TeacherResponseDto;
import skyware.product.skywareapi.teacher.entity.TeacherCompanyMapEntity;
import skyware.product.skywareapi.teacher.entity.TeacherEntity;
import skyware.product.skywareapi.teacher.repository.TeacherCompanyMapRepository;
import skyware.product.skywareapi.teacher.repository.TeacherRepository;
import skyware.product.skywareapi.teacher.service.TeacherCompanyMapService;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CompanyTeachersLookupTest {

    @Mock
    private TeacherCompanyMapRepository teacherCompanyMapRepository;
    @Mock
    private TeacherRepository teacherRepository;
    @Mock
    private CompanyRepository companyRepository;

    private TeacherCompanyMapService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = new TeacherCompanyMapService(teacherCompanyMapRepository, teacherRepository, companyRepository);
        mockMvc = MockMvcBuilders.standaloneSetup(new TeacherCompanyMapController(service)).build();
    }

    private Authentication companyAuth(Long companyId) {
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_COMPANY"));
        JwtUserDetails details = new JwtUserDetails(companyId, "company@yopmail.com", "COMPANY", "Org", "", authorities);
        return new UsernamePasswordAuthenticationToken(details, null, authorities);
    }

    private Authentication superAdminAuth() {
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_SUPERADMIN"));
        JwtUserDetails details = new JwtUserDetails(1L, "super@skyware.com", "SUPERADMIN", "Super", "Admin", authorities);
        return new UsernamePasswordAuthenticationToken(details, null, authorities);
    }

    @Test
    void companyTokenFetchesMappedTeachersFromTeachersTable() throws Exception {
        CompanyEntity company = CompanyEntity.builder().id(3L).name("Org 3").email("company@yopmail.com").phone("9876543210").build();
        TeacherEntity t1 = TeacherEntity.builder().id(1L).name("Jane Doe").email("jane@yopmail.com").phone("9000000001").status(1).verifyotp(1).build();
        TeacherEntity t2 = TeacherEntity.builder().id(2L).name("John Smith").email("john@yopmail.com").phone("9000000002").status(0).verifyotp(1).build();

        when(companyRepository.findById(3L)).thenReturn(Optional.of(company));
        when(teacherCompanyMapRepository.findMappedTeachersByCompanyIdAndTeacherStatus(3L, null)).thenReturn(List.of(t1, t2));
        when(teacherCompanyMapRepository.findMappedTeachersByCompanyIdAndTeacherStatus(3L, 1)).thenReturn(List.of(t1));
        when(teacherCompanyMapRepository.findMappedTeachersByCompanyIdAndTeacherStatus(3L, 0)).thenReturn(List.of(t2));

        List<TeacherResponseDto> dtoList = service.getTeachersByCompanyId(3L);
        assertEquals(2, dtoList.size());
        assertEquals("Jane Doe", dtoList.get(0).getName());
        assertEquals("John Smith", dtoList.get(1).getName());

        mockMvc.perform(get("/skyware/api/teacher/company/3").principal(companyAuth(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.companyId").value(3))
                .andExpect(jsonPath("$.totalTeachers").value(2))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[1].id").value(2));

        mockMvc.perform(get("/skyware/api/teacher/company/teachers/active").principal(companyAuth(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyId").value(3))
                .andExpect(jsonPath("$.teacherStatus").value(1))
                .andExpect(jsonPath("$.totalTeachers").value(1))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].name").value("Jane Doe"));

        mockMvc.perform(get("/skyware/api/teacher/company/teachers/inactive").principal(companyAuth(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyId").value(3))
                .andExpect(jsonPath("$.teacherStatus").value(0))
                .andExpect(jsonPath("$.totalTeachers").value(1))
                .andExpect(jsonPath("$.data[0].id").value(2))
                .andExpect(jsonPath("$.data[0].name").value("John Smith"));

        mockMvc.perform(get("/skyware/api/teacher/company/teachers?status=1").principal(companyAuth(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTeachers").value(1))
                .andExpect(jsonPath("$.data[0].id").value(1));

        mockMvc.perform(get("/skyware/api/teacher/company/teachers?status=99").principal(companyAuth(3L)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(false));
    }

    @Test
    void companyTokenCannotAccessAnotherCompanyTeachers() throws Exception {
        mockMvc.perform(get("/skyware/api/teacher/company/5").principal(companyAuth(3L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(false));
    }

    @Test
    void companyTokenGetsTotalActiveAndInactiveTeacherCounts() throws Exception {
        CompanyEntity company = CompanyEntity.builder().id(3L).name("Org 3").email("company@yopmail.com").phone("9876543210").build();
        when(companyRepository.findById(3L)).thenReturn(Optional.of(company));
        when(teacherCompanyMapRepository.countMappedTeachersByCompanyIdAndTeacherStatus(3L, null)).thenReturn(5L);
        when(teacherCompanyMapRepository.countMappedTeachersByCompanyIdAndTeacherStatus(3L, 1)).thenReturn(3L);
        when(teacherCompanyMapRepository.countMappedTeachersByCompanyIdAndTeacherStatus(3L, 0)).thenReturn(2L);

        assertEquals(5L, service.getTeacherCountByCompanyId(3L));

        mockMvc.perform(get("/skyware/api/teacher/company/count").principal(companyAuth(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.companyId").value(3))
                .andExpect(jsonPath("$.totalTeachers").value(5))
                .andExpect(jsonPath("$.activeTeachers").value(3))
                .andExpect(jsonPath("$.inactiveTeachers").value(2))
                .andExpect(jsonPath("$.data.totalTeachers").value(5))
                .andExpect(jsonPath("$.data.activeTeachers").value(3))
                .andExpect(jsonPath("$.data.inactiveTeachers").value(2));

        mockMvc.perform(get("/skyware/api/teacher/company/teachers/active/count").principal(companyAuth(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teacherStatus").value(1))
                .andExpect(jsonPath("$.totalTeachers").value(3));

        mockMvc.perform(get("/skyware/api/teacher/company/teachers/inactive/count").principal(companyAuth(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teacherStatus").value(0))
                .andExpect(jsonPath("$.totalTeachers").value(2));

        mockMvc.perform(get("/skyware/api/teacher/company/count?status=0").principal(companyAuth(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTeachers").value(2));

        mockMvc.perform(get("/skyware/api/teacher/company/count"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void superAdminTokenKeepsExistingTeacherLookupOnPathId() throws Exception {
        TeacherEntity teacher = TeacherEntity.builder().id(3L).name("Teacher Three").email("t3@yopmail.com").phone("9000000003").build();
        CompanyEntity company = CompanyEntity.builder().id(12L).name("Acme").email("acme@yopmail.com").phone("9000000012").domain("acme.com").build();
        TeacherCompanyMapEntity map = TeacherCompanyMapEntity.builder().id(20L).teacherId(3L).companyId(12L).status(1).build();

        when(teacherRepository.findById(3L)).thenReturn(Optional.of(teacher));
        when(teacherCompanyMapRepository.findByTeacherId(3L)).thenReturn(List.of(map));
        when(companyRepository.findById(12L)).thenReturn(Optional.of(company));

        mockMvc.perform(get("/skyware/api/teacher/company/3").principal(superAdminAuth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecords").value(1))
                .andExpect(jsonPath("$.data[0].companyId").value(12))
                .andExpect(jsonPath("$.data[0].teacherId").value(3));
    }
}
