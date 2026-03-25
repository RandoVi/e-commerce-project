package kood.security.auth.controller;

import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import kood.security.auth.dto.LoginRequest;
import kood.security.auth.dto.LoginResult;
import kood.security.auth.dto.ReCaptchaResponse;
import kood.security.auth.dto.RegistrationRequest;
import kood.security.auth.dto.TokenPair;
import kood.security.auth.service.AuthService;
import kood.security.auth.service.JwtService;
import kood.security.reCaptcha.service.RecaptchaService;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
public class AuthControllerIntegrationTest {

	private MockMvc mockMvc;

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Mock
	private AuthService authService;

	@Mock
	private RecaptchaService reCaptchaService;

	@Mock
	private JwtService jwtService;

	@InjectMocks
	private AuthController authController;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(authController).build();
	}

	@Test
	void testLogin_Success() throws Exception {
		LoginRequest loginRequest = new LoginRequest("test@example.com", "password");

		TokenPair tokenPair = new TokenPair("accessToken", "refreshToken");
		List<String> roles = new ArrayList<>();
		roles.add("ROLE_USER");
		LoginResult loginResult = LoginResult.success(tokenPair, roles);

		when(authService.authenticateUser("test@example.com", "password")).thenReturn(loginResult);

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(loginRequest))))
				.andExpect(MockMvcResultMatchers.status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.success").value(true));
	}

	@Test
	void testLogin_Requires2FA() throws Exception {
		LoginRequest loginRequest = new LoginRequest("test2@example.com", "password");

		when(authService.authenticateUser("test2@example.com", "password"))
				.thenReturn(LoginResult.requires2FA("temp-token"));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(loginRequest))))
				.andExpect(MockMvcResultMatchers.status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.requires2FA").value(true));
	}

	@Test
	void testLogin_RequiresAdminSetup() throws Exception {
		LoginRequest loginRequest = new LoginRequest("admin@example.com", "tempPass");

		TokenPair tokenPair = new TokenPair("access", "refresh");
		List<String> roles = new ArrayList<>();
		roles.add("ROLE_ADMIN");

		when(authService.authenticateUser("admin@example.com", "tempPass"))
				.thenReturn(LoginResult.requiresAdminSetup(tokenPair, roles));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(loginRequest))))
				.andExpect(MockMvcResultMatchers.status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.requiresAdminSetup").value(true));
	}

	@Test
	void testLogin_Unauthorized() throws Exception {
		LoginRequest loginRequest = new LoginRequest("bad@example.com", "wrong");

		when(authService.authenticateUser("bad@example.com", "wrong"))
				.thenThrow(new kood.security.exceptions.AuthenticationException("Invalid email or password"));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(loginRequest))))
				.andExpect(MockMvcResultMatchers.status().isUnauthorized())
				.andExpect(MockMvcResultMatchers.jsonPath("$.error").value("Invalid email or password"));
	}

	@Test
	void testLogin_InvalidPassword() throws Exception {
		LoginRequest loginRequest = new LoginRequest("user@example.com", "badpass");

		when(authService.authenticateUser("user@example.com", "badpass"))
				.thenThrow(new kood.security.exceptions.AuthenticationException("Invalid password"));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(loginRequest))))
				.andExpect(MockMvcResultMatchers.status().isUnauthorized())
				.andExpect(MockMvcResultMatchers.jsonPath("$.error").value("Invalid password"));
	}

	@Test
	void testRegister_Success() throws Exception {
		RegistrationRequest registerRequest = new RegistrationRequest("new@example.com", "password", "token", "v3");

		TokenPair tokenPair = new TokenPair("accessToken", "refreshToken");
		when(authService.registerUser("new@example.com", "password")).thenReturn(tokenPair);
		when(reCaptchaService.verify("token", "v3")).thenReturn(
				new ReCaptchaResponse(true, 0.9, "register", null, "localhost", null));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(registerRequest))))
				.andExpect(MockMvcResultMatchers.status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.success").value(true))
				.andExpect(MockMvcResultMatchers.jsonPath("$.message").value("Registration successful"));
	}

	@Test
	void testRegister_MissingRecaptchaToken() throws Exception {
		RegistrationRequest registerRequest = new RegistrationRequest("x@example.com", "password", "", "v3");

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(registerRequest))))
				.andExpect(MockMvcResultMatchers.status().isBadRequest())
				.andExpect(MockMvcResultMatchers.jsonPath("$.error").value("Missing reCAPTCHA token"));
	}

	@Test
	void testRegister_RecaptchaLowScore() throws Exception {
		RegistrationRequest registerRequest = new RegistrationRequest("y@example.com", "password", "token", "v3");

		when(reCaptchaService.verify(eq("token"), eq("v3")))
				.thenReturn(new ReCaptchaResponse(true, 0.3, "register", null, "localhost", null));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(registerRequest))))
				.andExpect(MockMvcResultMatchers.status().is(428))
				.andExpect(MockMvcResultMatchers.jsonPath("$.action").value("requiresV2"));
	}

	@Test
	void testLogout_Success() throws Exception {
		when(authService.handleLogout(any(), any())).thenReturn(true);

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/logout"))
				.andExpect(MockMvcResultMatchers.status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.message").value("Logged out successfully"));
	}

	@Test
	void testLogout_Unauthenticated() throws Exception {
		when(authService.handleLogout(any(), any())).thenReturn(false);

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/logout"))
				.andExpect(MockMvcResultMatchers.status().isUnauthorized())
				.andExpect(MockMvcResultMatchers.jsonPath("$.error").value("Not authenticated"));
	}

	@Test
	void testLogin_ServerError() throws Exception {
		LoginRequest loginRequest = new LoginRequest("explode@example.com", "pw");

		when(authService.authenticateUser("explode@example.com", "pw"))
				.thenThrow(new RuntimeException("boom"));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(loginRequest))))
				.andExpect(MockMvcResultMatchers.status().isInternalServerError())
				.andExpect(MockMvcResultMatchers.jsonPath("$.error").value("boom"));
	}

	@Test
	void testRegister_ConflictUser() throws Exception {
		RegistrationRequest registerRequest = new RegistrationRequest("exists@example.com", "password", "token", "v3");

		when(reCaptchaService.verify(eq("token"), eq("v3")))
				.thenReturn(new ReCaptchaResponse(true, 0.9, "register", null, "localhost", null));

		when(authService.registerUser("exists@example.com", "password"))
				.thenThrow(new IllegalArgumentException("User with email exists@example.com already exists"));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(registerRequest))))
				.andExpect(MockMvcResultMatchers.status().isBadRequest())
				.andExpect(MockMvcResultMatchers.jsonPath("$.error")
						.value("User with email exists@example.com already exists"));
	}

	@Test
	void testRegister_RecaptchaException() throws Exception {
		RegistrationRequest registerRequest = new RegistrationRequest("z@example.com", "password", "token", "v3");

		when(reCaptchaService.verify(eq("token"), eq("v3")))
				.thenThrow(new RuntimeException("recaptcha-fail"));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(registerRequest))))
				.andExpect(MockMvcResultMatchers.status().isInternalServerError())
				.andExpect(MockMvcResultMatchers.jsonPath("$.error").value("reCAPTCHA verification failed internally"));
	}

	@Test
	void testRegister_InternalError() throws Exception {
		RegistrationRequest registerRequest = new RegistrationRequest("err@example.com", "password", "token", "v3");

		when(reCaptchaService.verify(eq("token"), eq("v3")))
				.thenReturn(new ReCaptchaResponse(true, 0.9, "register", null, "localhost", null));

		when(authService.registerUser("err@example.com", "password"))
				.thenThrow(new RuntimeException("db-down"));

		mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content(Objects.requireNonNull(objectMapper.writeValueAsString(registerRequest))))
				.andExpect(MockMvcResultMatchers.status().isInternalServerError())
				.andExpect(MockMvcResultMatchers.jsonPath("$.error").value("Registration failed: db-down"));
	}

}
