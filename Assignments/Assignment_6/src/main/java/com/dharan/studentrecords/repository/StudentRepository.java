package com.dharan.studentrecords.repository;

import com.dharan.studentrecords.entity.Student;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRepository extends JpaRepository<Student, Integer> {

    boolean existsByRollNumberIgnoreCase(String rollNumber);

    boolean existsByRollNumberIgnoreCaseAndIdNot(String rollNumber, Integer id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);

    @Query("""
            select s from Student s
            where (:department is null or lower(s.department) = lower(:department))
              and (:year is null or s.yearOfStudy = :year)
              and (:name is null or lower(s.name) like lower(concat('%', :name, '%')))
            order by s.id
            """)
    List<Student> search(@Param("department") String department, @Param("year") Integer year,
                         @Param("name") String name);
}
