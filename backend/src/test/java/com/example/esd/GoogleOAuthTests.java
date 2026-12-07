package com.example.esd;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Setting the Google client id and secret turns "Sign in with Google" on. */
@SpringBootTest(properties = {
        "app.google.client-id=test-client-id",
        "app.google.client-secret=test-secret"})
@AutoConfigureMockMvc
@Import(MySqlTestDatabaseConfig.class)
class GoogleOAuthTests {
    @Autowired MockMvc mvc;

    @Test
    void providersShowTheGoogleButton() throws Exception {
        mvc.perform(get("/api/auth/providers"))
                .andExpect(jsonPath("$.google").value(true))
                .andExpect(jsonPath("$.googleLoginUrl").value("/oauth2/authorization/google"));
    }

    @Test
    void loginRedirectsToGoogle() throws Exception {
        mvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://accounts.google.com/o/oauth2/v2/auth?")));
    }
}
