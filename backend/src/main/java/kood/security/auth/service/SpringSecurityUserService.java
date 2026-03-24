package kood.security.auth.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import kood.security.auth.repository.UserRepository;
import kood.security.encryption.EmailHashService;
import kood.security.auth.entity.UserInfo;
import kood.security.exceptions.InvalidCredentialsException;

import java.util.Optional;

@Service
public class SpringSecurityUserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final EmailHashService emailHashService;

    public SpringSecurityUserService(UserRepository userRepository,
            EmailHashService emailHashService) {
        this.userRepository = userRepository;
        this.emailHashService = emailHashService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String emailHash = emailHashService.generateEmailHash(username);
        Optional<UserInfo> userInfo = userRepository.findByEmailHash(emailHash);
        if (userInfo.isEmpty()) {
            throw new InvalidCredentialsException("User not found with email: " + username);
        }
        UserInfo user = userInfo.get();
        String password = user.getPassword();
        if (password == null || password.isEmpty()) {
            password = ""; // Spring requires non-null
        }
        return user;
    }
}