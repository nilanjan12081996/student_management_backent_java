package skyware.product.skywareapi.teacher.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import skyware.product.skywareapi.teacher.entity.TeacherEntity;

<<<<<<< HEAD
=======
import java.time.LocalDateTime;
>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
import java.util.List;
import java.util.Optional;

@Repository
public interface TeacherRepository extends JpaRepository<TeacherEntity, Long> {
    Optional<TeacherEntity> findByEmail(String email);
    Optional<TeacherEntity> findByPhone(String phone);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
    List<TeacherEntity> findByStatus(Integer status, Sort sort);
<<<<<<< HEAD
=======

    @Query("SELECT t.createdAt FROM TeacherEntity t WHERE t.createdAt IS NOT NULL AND t.createdAt >= :start AND t.createdAt < :end")
    List<LocalDateTime> findCreatedAtBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT t.createdAt FROM TeacherEntity t WHERE t.createdAt IS NOT NULL")
    List<LocalDateTime> findAllCreatedAt();
>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
}
