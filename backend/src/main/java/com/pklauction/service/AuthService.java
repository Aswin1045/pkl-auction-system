package com.pklauction.service;

import com.pklauction.config.JwtService;
import com.pklauction.domain.Role;
import com.pklauction.domain.Team;
import com.pklauction.domain.User;
import com.pklauction.dto.AuthDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.repository.RoleRepository;
import com.pklauction.repository.TeamRepository;
import com.pklauction.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AuthService {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final TeamRepository teamRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authManager;

    public AuthService(
        UserRepository userRepo,
        RoleRepository roleRepo,
        TeamRepository teamRepo,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        AuthenticationManager authManager
    ) {
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.teamRepo = teamRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authManager = authManager;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req) {
        if (userRepo.existsByEmailIgnoreCase(req.email())) {
            throw ApiException.conflict("An account with this email already exists.");
        }

        String requestedRole = (req.role() != null && req.role().equalsIgnoreCase("TEAM_OWNER"))
            ? "ROLE_TEAM_OWNER"
            : "ROLE_VIEWER";
        // Self-registration never grants ROLE_ADMIN directly
        Role role = roleRepo.findByName(requestedRole)
            .orElseGet(() -> roleRepo.save(new Role(requestedRole)));

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRoles(Set.of(role));
        if (req.teamId() != null) {
            Team team = teamRepo.findById(req.teamId())
                .orElseThrow(() -> ApiException.notFound("Team not found: " + req.teamId()));
            user.setTeam(team);
        }
        user = userRepo.save(user);
        return toAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        authManager.authenticate(
            new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.password())
        );
        User user = userRepo.findByEmailIgnoreCase(req.email().trim().toLowerCase())
            .orElseThrow(() -> ApiException.notFound("User not found"));
        return toAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserSummary getCurrentUser(String email) {
        User user = userRepo.findByEmailIgnoreCase(email)
            .orElseThrow(() -> ApiException.notFound("User not found"));
        return new AuthDtos.UserSummary(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRoles().stream().map(Role::getName).sorted().toList(),
            user.getTeam() != null ? user.getTeam().getId() : null,
            user.getTeam() != null ? user.getTeam().getTeamName() : null
        );
    }

    private AuthDtos.AuthResponse toAuthResponse(User user) {
        List<String> roles = user.getRoles().stream().map(Role::getName).sorted().toList();
        Long teamId = user.getTeam() != null ? user.getTeam().getId() : null;
        String teamName = user.getTeam() != null ? user.getTeam().getTeamName() : null;
        String token = jwtService.generateToken(user.getEmail(), user.getId(), roles, teamId);
        return new AuthDtos.AuthResponse(
            token, user.getId(), user.getFullName(), user.getEmail(), roles, teamId, teamName
        );
    }
}

