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

/** Setting only the three Microsoft credentials turns "Sign in with Microsoft" on. */
@SpringBootTest(properties = {
        "app.microsoft.client-id=test-client-id",
        "app.microsoft.client-secret=test-secret",
        "app.microsoft.tenant-id=11111111-2222-3333-4444-555555555555"})
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfig.class)
class MicrosoftOAuthTests {
    @Autowired MockMvc mvc;

    @Test
    void providersShowTheMicrosoftButton() throws Exception {
        mvc.perform(get("/api/auth/providers"))
                .andExpect(jsonPath("$.microsoft").value(true))
                .andExpect(jsonPath("$.microsoftLoginUrl").value("/oauth2/authorization/microsoft"));
    }

    @Test
    void loginRedirectsToTheCollegeTenant() throws Exception {
        mvc.perform(get("/oauth2/authorization/microsoft"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith(
                        "https://login.microsoftonline.com/11111111-2222-3333-4444-555555555555/oauth2/v2.0/authorize?")));
    }
}
