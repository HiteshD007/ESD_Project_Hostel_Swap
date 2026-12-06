package com.example.esd.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

/** "Sign in with Google". Switches itself on when GOOGLE_CLIENT_ID is set. */
@Configuration
@ConditionalOnExpression("!'${app.google.client-id:}'.isBlank()")
public class GoogleOAuthConfig {

    @Bean
    ClientRegistrationRepository clientRegistrationRepository(AppProperties props) {
        AppProperties.Google g = props.google();
        return new InMemoryClientRegistrationRepository(CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(g.clientId().trim())
                .clientSecret(g.clientSecret() == null ? null : g.clientSecret().trim())
                .build());
    }
}
