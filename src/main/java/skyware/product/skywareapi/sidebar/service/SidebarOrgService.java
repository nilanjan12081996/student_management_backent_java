package skyware.product.skywareapi.sidebar.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import skyware.product.skywareapi.sidebar.dto.SidebarRequestDto;
import skyware.product.skywareapi.sidebar.entity.SidebarOrgEntity;
import skyware.product.skywareapi.sidebar.repository.SidebarOrgRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SidebarOrgService {

    private final SidebarOrgRepository sidebarOrgRepository;

    public SidebarOrgEntity saveOrgSidebar(SidebarRequestDto sidebarRequestDto) {
        SidebarOrgEntity entity = SidebarOrgEntity.builder()
                .name(sidebarRequestDto.getName())
                .shortName(sidebarRequestDto.getShortName())
                .parentId(sidebarRequestDto.getParentId())
                .statusId(1L)
                .isActive(true)
                .build();
        return sidebarOrgRepository.save(entity);
    }

    public List<SidebarOrgEntity> getActiveOrgSidebars() {
        return sidebarOrgRepository.findByIsActiveTrueOrderByIdAsc();
    }
}
