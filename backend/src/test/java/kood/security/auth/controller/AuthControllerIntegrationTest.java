
package kood.security.auth.controller;

import org.mockito.Mockito;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.mockito.Mock;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import kood.security.auth.dto.LoginRequest;
import kood.security.auth.dto.LoginResult;
import kood.security.auth.dto.ReCaptchaResponse;
import kood.security.auth.dto.RegistrationRequest;
import kood.security.auth.dto.TokenPair;
import kood.security.auth.service.AuthService;
import kood.security.reCaptcha.service.RecaptchaService;

import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import kood.security.auth.service.JwtService;
import kood.security.oAuth.service.OAuthService;
import kood.security.passwordReset.service.PasswordResetService;
import kood.security.ratelimit.RateLimitService;
import kood.security.auth.repository.UserRepository;

@SuppressWarnings("null")
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
public class AuthControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Mock
	private AuthService authService;

	@Mock
	private RecaptchaService reCaptchaService;

	@Mock
	private RateLimitService rateLimitService;

	@Mock
	private JwtService jwtService;

	@Mock
	private UserRepository userRepository;

	@Mock
	private OAuthService oAuthService;

	@Mock
	private PasswordResetService passwordResetService;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void testLogin_Success() throws Exception {
		LoginRequest loginRequest = new LoginRequest("test@example.com", "password");

		TokenPair tokenPair = new TokenPair("accessToken", "refreshToken");
		List<String> roles = new ArrayList<>();
		roles.add("ROLE_USER");
		LoginResult loginResult = LoginResult.success(tokenPair, roles);

		Mockito.when(authService.authenticateUser("test@example.com", "password")).thenReturn(loginResult);

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(Objects.requireNonNull(loginRequest)))))
				.andExpect(MockMvcResultMatchers.status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.success").value(true));
	}

	@Test
	void testRegister_Success() throws Exception {
		RegistrationRequest registerRequest = new RegistrationRequest("new@example.com", "password", "token", "v3");

		TokenPair tokenPair = new TokenPair("accessToken", "refreshToken");
		Mockito.when(authService.registerUser("new@example.com", "password")).thenReturn(tokenPair);
		Mockito.when(reCaptchaService.verify("token", "v3")).thenReturn(
				new ReCaptchaResponse(true, 0.9, "register", null, "localhost", null));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(registerRequest))))
				.andExpect(MockMvcResultMatchers.status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.success").value(true))
				.andExpect(MockMvcResultMatchers.jsonPath("$.message").value("Registration successful"));
	}
}
