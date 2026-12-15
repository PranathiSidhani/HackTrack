
package com.hacktrack.hackathons.repository;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.entity.HackathonMode;
import com.hacktrack.hackathons.entity.HackathonStatus;

import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;

public class HackathonSpecification {

    public static Specification<Hackathon> search(
            String keyword,
            String domain,
            HackathonMode mode,
            String city,
            OffsetDateTime startDate,
            OffsetDateTime endDate) {

        return (root, query, criteriaBuilder) -> {

            var predicate = criteriaBuilder.conjunction();

            // Only published hackathons
            predicate = criteriaBuilder.and(
                    predicate,
                    criteriaBuilder.equal(
                            root.get("status"),
                            HackathonStatus.PUBLISHED
                    )
            );

            // Search title and description
            if (keyword != null && !keyword.isBlank()) {

                String searchKeyword =
                        "%" + keyword.toLowerCase().trim() + "%";

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.or(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("title")
                                        ),
                                        searchKeyword
                                ),
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("description")
                                        ),
                                        searchKeyword
                                )
                        )
                );
            }

            // Domain filter
            if (domain != null && !domain.isBlank()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(
                                        root.get("domain")
                                ),
                                domain.toLowerCase().trim()
                        )
                );
            }

            // Mode filter
            if (mode != null) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                root.get("mode"),
                                mode
                        )
                );
            }

            // City filter
            if (city != null && !city.isBlank()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("city")
                                ),
                                "%" + city.toLowerCase().trim() + "%"
                        )
                );
            }

            // Start date range
            if (startDate != null) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("startDate"),
                                startDate
                        )
                );
            }

            if (endDate != null) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("startDate"),
                                endDate
                        )
                );
            }

            return predicate;
        };
    }
}
