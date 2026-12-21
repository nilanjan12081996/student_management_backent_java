package skyware.product.skywareapi.sidebar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import skyware.product.skywareapi.sidebar.entity.SidebarOrgEntity;

import java.util.List;

public interface SidebarOrgRepository extends JpaRepository<SidebarOrgEntity, Long>, JpaSpecificationExecutor<SidebarOrgEntity> {
    List<SidebarOrgEntity> findByIsActiveTrueOrderByIdAsc();
    List<SidebarOrgEntity> findAllByOrderByIdAsc();
}
