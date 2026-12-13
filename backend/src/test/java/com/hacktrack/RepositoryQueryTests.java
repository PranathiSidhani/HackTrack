package com.hacktrack;

import com.hacktrack.colleges.entity.*;
import com.hacktrack.colleges.repository.*;
import com.hacktrack.users.entity.*;
import com.hacktrack.users.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.query.parser.PartTree;

class RepositoryQueryTests {

    @Test
    void derivedQueriesResolveAgainstEntityProperties() {
        check(UserRepository.class, User.class);
        check(RoleRepository.class, Role.class);
        check(StudentRepository.class, Student.class);
        check(CollegeRepository.class, College.class);
        check(DepartmentRepository.class, Department.class);
        check(CollegeRepresentativeRepository.class, CollegeRepresentative.class);
    }

    private void check(Class<?> repository, Class<?> entity) {
        for (var method : repository.getDeclaredMethods()) {
            new PartTree(method.getName(), entity);
        }
    }
}
