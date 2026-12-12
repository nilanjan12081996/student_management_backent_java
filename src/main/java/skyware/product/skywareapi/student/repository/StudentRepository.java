package skyware.product.skywareapi.student.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import skyware.product.skywareapi.student.entity.StudentEntity;

<<<<<<< HEAD
=======
import java.time.LocalDateTime;
>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<StudentEntity, Long> {
    Optional<StudentEntity> findByEmail(String email);
    Optional<StudentEntity> findByMobile(String mobile);
    boolean existsByEmail(String email);
    boolean existsByMobile(String mobile);
    List<StudentEntity> findByIsActive(Integer isActive, Sort sort);
<<<<<<< HEAD
=======

    @Query("SELECT s.createdAt FROM StudentEntity s WHERE s.createdAt IS NOT NULL AND s.createdAt >= :start AND s.createdAt < :end")
    List<LocalDateTime> findCreatedAtBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT s.createdAt FROM StudentEntity s WHERE s.createdAt IS NOT NULL")
    List<LocalDateTime> findAllCreatedAt();
>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
}
