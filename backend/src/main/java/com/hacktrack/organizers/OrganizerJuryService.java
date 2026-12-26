
package com.hacktrack.organizers;

import com.hacktrack.auth.JuryAccountInvitation;
import com.hacktrack.organizers.entity.OrganizerJuryMember;
import com.hacktrack.organizers.repository.OrganizerJuryMemberRepository;
import com.hacktrack.users.entity.Role;
import com.hacktrack.users.entity.User;
import com.hacktrack.users.repository.RoleRepository;
import com.hacktrack.users.repository.UserRepository;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizerJuryService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final OrganizerJuryMemberRepository juryMembers;
    private final PasswordEncoder passwordEncoder;
    private final JuryAccountInvitation invitation;

    public OrganizerData.JuryMemberView registerJuryMember(
            UUID organizerId,
            OrganizerData.JuryRegistrationRequest request) {

        // Verify that the organizer account exists and is active.
        User organizer = users.findById(organizerId)
                .filter(User::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Organizer account is unavailable."));

        boolean isOrganizer = organizer.getRoles()
                .stream()
                .anyMatch(role -> "ORGANIZER".equals(role.getName()));

        if (!isOrganizer) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only organizers can register jury members.");
        }

        String email = request.email().strip().toLowerCase(Locale.ROOT);
        String fullName = request.fullName().strip();

        String phoneNumber = request.phoneNumber() == null
                || request.phoneNumber().isBlank()
                        ? null
                        : request.phoneNumber().strip();

        // Never silently add the JURY role to an existing account.
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists.");
        }

        Role juryRole = roles.findByName("JURY")
                .orElseThrow(() -> new IllegalStateException(
                        "JURY role is missing from the database."));

        // Generate an undisclosed initial password.
        // The jury member must use the emailed setup link.
        String initialPassword = UUID.randomUUID().toString()
                + UUID.randomUUID().toString();

        User juryUser = new User();
        juryUser.setFullName(fullName);
        juryUser.setEmail(email);
        juryUser.setPhoneNumber(phoneNumber);
        juryUser.setPasswordHash(
                passwordEncoder.encode(initialPassword));
        juryUser.getRoles().add(juryRole);

        juryUser = users.saveAndFlush(juryUser);

        // Associate the newly created account with its organizer.
        OrganizerJuryMember association = new OrganizerJuryMember();
        association.setOrganizerId(organizerId);
        association.setJuryUserId(juryUser.getId());

        association = juryMembers.saveAndFlush(association);

        // Queue the secure password setup email only after commit.
        invitation.enqueueAfterCommit(email);

        return new OrganizerData.JuryMemberView(
                juryUser.getId(),
                juryUser.getFullName(),
                juryUser.getEmail(),
                juryUser.getPhoneNumber(),
                association.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<OrganizerData.JuryMemberView> getJuryMembers(
            UUID organizerId) {

        return juryMembers
                .findByOrganizerIdOrderByCreatedAtDesc(organizerId)
                .stream()
                .map(association -> {

                    User juryUser = users.findById(
                            association.getJuryUserId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Jury member account was not found."));

                    return new OrganizerData.JuryMemberView(
                            juryUser.getId(),
                            juryUser.getFullName(),
                            juryUser.getEmail(),
                            juryUser.getPhoneNumber(),
                            association.getCreatedAt());
                })
                .toList();
    }
}
