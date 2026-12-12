package skyware.product.skywareapi.company.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import skyware.product.skywareapi.company.entity.CompanyEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyRepository extends JpaRepository<CompanyEntity, Long> {
    Optional<CompanyEntity> findByEmail(String email);
    Optional<CompanyEntity> findByPhone(String phone);
    List<CompanyEntity> findByAdminApprove(Integer adminApprove, Sort sort);
    List<CompanyEntity> findByAdminApprove(Integer adminApprove);
    List<CompanyEntity> findByStatus(Integer status, Sort sort);
<<<<<<< HEAD
=======

    @Query("SELECT c.createdAt FROM CompanyEntity c WHERE c.createdAt IS NOT NULL AND c.createdAt >= :start AND c.createdAt < :end")
    List<LocalDateTime> findCreatedAtBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT c.createdAt FROM CompanyEntity c WHERE c.createdAt IS NOT NULL")
    List<LocalDateTime> findAllCreatedAt();
>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
}
