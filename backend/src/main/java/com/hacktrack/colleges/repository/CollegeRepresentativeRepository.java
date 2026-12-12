package com.hacktrack.colleges.repository;

import com.hacktrack.colleges.entity.CollegeRepresentative;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollegeRepresentativeRepository extends JpaRepository<CollegeRepresentative, UUID> {
    java.util.List<CollegeRepresentative> findByCollegeId(UUID collegeId);

    Optional<CollegeRepresentative> findByUserId(UUID userId);

    Optional<CollegeRepresentative> findByCollegeIdAndPrimaryTrue(UUID collegeId);
}
