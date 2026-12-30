package pl.witold.taskhub.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import pl.witold.taskhub.user.User;
import pl.witold.taskhub.user.UserRepository;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.jwt.secret=test-secret-key-for-taskhub-tests-12345678901234567890"
})
@AutoConfigureMockMvc
class TokenRevocationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void revokedTokenShouldNotAllowFurtherAccess() throws Exception {

        // given
        User user = userRepository
                .findByUsername("admin")
                .orElseThrow();

        String token = jwtService.generateToken(user);
        String anotherToken = jwtService.generateToken(user);

        assertNotEquals(token, anotherToken);

        // when + then
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tasks")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + token))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + anotherToken))
                .andExpect(status().isOk());
    }
}