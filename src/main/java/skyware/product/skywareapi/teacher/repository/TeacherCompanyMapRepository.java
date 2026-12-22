package skyware.product.skywareapi.teacher.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import skyware.product.skywareapi.teacher.entity.TeacherCompanyMapEntity;
import skyware.product.skywareapi.teacher.entity.TeacherEntity;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeacherCompanyMapRepository extends JpaRepository<TeacherCompanyMapEntity, Long> {
    List<TeacherCompanyMapEntity> findByTeacherId(Long teacherId);
    List<TeacherCompanyMapEntity> findByCompanyId(Long companyId);
    List<TeacherCompanyMapEntity> findByCompanyIdAndStatus(Long companyId, Integer status);

    @Query("SELECT DISTINCT t FROM TeacherCompanyMapEntity m JOIN TeacherEntity t ON m.teacherId = t.id " +
            "WHERE m.companyId = :companyId AND m.status = 1 AND (:teacherStatus IS NULL OR t.status = :teacherStatus) " +
            "ORDER BY t.id DESC")
    List<TeacherEntity> findMappedTeachersByCompanyIdAndTeacherStatus(
            @Param("companyId") Long companyId,
            @Param("teacherStatus") Integer teacherStatus);

    @Query("SELECT COUNT(DISTINCT m.teacherId) FROM TeacherCompanyMapEntity m JOIN TeacherEntity t ON m.teacherId = t.id " +
            "WHERE m.companyId = :companyId AND m.status = 1 AND (:teacherStatus IS NULL OR t.status = :teacherStatus)")
    long countMappedTeachersByCompanyIdAndTeacherStatus(
            @Param("companyId") Long companyId,
            @Param("teacherStatus") Integer teacherStatus);

    Optional<TeacherCompanyMapEntity> findByTeacherIdAndCompanyId(Long teacherId, Long companyId);
    Optional<TeacherCompanyMapEntity> findByTeacherIdAndStatus(Long teacherId, Integer status);
    boolean existsByTeacherIdAndStatus(Long teacherId, Integer status);
    void deleteByTeacherIdAndCompanyId(Long teacherId, Long companyId);
    void deleteByTeacherId(Long teacherId);
    void deleteByCompanyId(Long companyId);
}
