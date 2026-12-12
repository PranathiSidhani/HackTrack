package com.hacktrack.colleges;

import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.colleges.entity.College;
import com.hacktrack.colleges.entity.Department;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;

public final class CollegeData {
    private CollegeData() {}

    public record Contact(@Email @Size(max = 255) String email,
                          @Pattern(regexp = "^$|[+]?[0-9][0-9 ()-]{5,18}") String phoneNumber,
                          @Size(max = 255) @Pattern(regexp = "^$|https?://[^\\s/]+.*") String website,
                          @Size(max = 255) String addressLine1, @Size(max = 255) String addressLine2,
                          @Size(max = 100) String city, @Size(max = 100) String state,
                          @NotBlank @Size(max = 100) String country, @Size(max = 20) String postalCode,
                          @Null UUID collegeId, @Null Object verificationStatus) {
        public void apply(College c) {
            c.setEmail(email);
            c.setPhoneNumber(phoneNumber);
            c.setWebsite(website);
            c.setAddressLine1(addressLine1);
            c.setAddressLine2(addressLine2);
            c.setCity(city);
            c.setState(state);
            c.setCountry(country.strip());
            c.setPostalCode(postalCode);
        }
    }

    public record Applicant(@NotBlank @Size(max = 150) String fullName,
                            @NotBlank @Email @Size(max = 255) String email,
                            @NotBlank @Size(min = 12, max = 72) String password,
                            @NotBlank @Size(max = 100) String designation,
                            @Null Object role, @Null Object roles, @Null Object verificationStatus) {
        @Override public String toString() { return "Applicant[redacted]"; }
    }

    public record Registration(@NotBlank @Size(max = 200) String name, @Valid @NotNull Contact contact,
                               @Valid @NotNull Applicant representative,
                               @Null Object verificationStatus, @Null Object role, @Null Object roles) {}
    public record Application(@NotNull UUID collegeId, @Valid @NotNull Applicant representative,
                              @Null Object verificationStatus, @Null Object role, @Null Object roles) {}
    public record Status(UUID requestId, UUID collegeId, String collegeName, VerificationStatus collegeStatus,
                         VerificationStatus representativeStatus) {}
    public record DepartmentInput(@NotBlank @Size(max = 150) String name, @Size(max = 30) String code,
                                  @Null UUID collegeId) {}
    public record DepartmentView(UUID id, String name, String code) {
        static DepartmentView from(Department d) {
            return new DepartmentView(d.getId(), d.getName(), d.getCode());
        }
    }
    public record Details(UUID id, String name, VerificationStatus verificationStatus,
                          String email, String phoneNumber, String website, String addressLine1,
                          String addressLine2, String city, String state, String country, String postalCode,
                          List<DepartmentView> departments) {}
}
