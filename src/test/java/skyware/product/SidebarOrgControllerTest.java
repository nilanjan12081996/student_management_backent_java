package skyware.product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import skyware.product.skywareapi.sidebar.controller.SidebarOrgController;
import skyware.product.skywareapi.sidebar.entity.SidebarOrgEntity;
import skyware.product.skywareapi.sidebar.repository.SidebarOrgRepository;
import skyware.product.skywareapi.sidebar.service.SidebarOrgService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SidebarOrgControllerTest {

    @Mock
    private SidebarOrgRepository sidebarOrgRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SidebarOrgService service = new SidebarOrgService(sidebarOrgRepository);
        mockMvc = MockMvcBuilders.standaloneSetup(new SidebarOrgController(service)).build();
    }

    @Test
    void listsActiveOrgSidebarsAcrossAllOrgRoutes() throws Exception {
        SidebarOrgEntity dashboard = SidebarOrgEntity.builder()
                .id(1L).name("Dashboard").shortName("dashboard").parentId(0L).statusId(1L).isActive(true).build();
        SidebarOrgEntity teachers = SidebarOrgEntity.builder()
                .id(2L).name("Teachers").shortName("teachers").parentId(0L).statusId(1L).isActive(true).build();

        when(sidebarOrgRepository.findByIsActiveTrueOrderByIdAsc()).thenReturn(List.of(dashboard, teachers));

        for (String path : List.of(
                "/skyware/api/organaisation/sidebar/list",
                "/skyware/api/company/sidebar/list",
                "/skyware/api/sidebar-org/list"
        )) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(true))
                    .andExpect(jsonPath("$.totalItems").value(2))
                    .andExpect(jsonPath("$.data[0].name").value("Dashboard"))
                    .andExpect(jsonPath("$.data[0].shortName").value("dashboard"))
                    .andExpect(jsonPath("$.data[1].name").value("Teachers"))
                    .andExpect(jsonPath("$.data[1].shortName").value("teachers"));
        }
    }

    @Test
    void addOrgSidebarSavesAndValidates() throws Exception {
        SidebarOrgEntity saved = SidebarOrgEntity.builder()
                .id(3L).name("Courses").shortName("courses").parentId(0L).statusId(1L).isActive(true).build();
        when(sidebarOrgRepository.save(any(SidebarOrgEntity.class))).thenReturn(saved);

        mockMvc.perform(post("/skyware/api/organaisation/sidebar/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Courses\",\"shortName\":\"courses\",\"parentId\":0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.id").value(3))
                .andExpect(jsonPath("$.data.shortName").value("courses"));

        mockMvc.perform(post("/skyware/api/organaisation/sidebar/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"shortName\":\"\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(false));
    }
}
