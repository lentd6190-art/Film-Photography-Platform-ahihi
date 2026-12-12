package com.lentd6190art.fpp.identity.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lentd6190art.fpp.identity.dto.LoginResponse;
import com.lentd6190art.fpp.identity.entity.OAuthAccount;
import com.lentd6190art.fpp.identity.repository.OAuthAccountRepository;
import com.lentd6190art.fpp.identity.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2LoginSuccessHandler
        implements AuthenticationSuccessHandler {

    private final OAuthAccountRepository oauthAccountRepository;
    private final AuthService authService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OAuth2LoginSuccessHandler(
            OAuthAccountRepository oauthAccountRepository,
            AuthService authService
    ) {
        this.oauthAccountRepository = oauthAccountRepository;
        this.authService = authService;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {

        if (!(authentication.getPrincipal() instanceof OidcUser oidcUser)) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid OAuth principal"
            );
            return;
        }

        String subject = oidcUser.getSubject();

        OAuthAccount account = oauthAccountRepository
                .findByProviderAndProviderSubject("google", subject)
                .orElse(null);

        if (account == null) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "OAuth account is not linked to a platform user"
            );
            return;
        }

        LoginResponse loginResponse =
                authService.issueTokens(account.getUser());

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        objectMapper.writeValue(response.getWriter(), loginResponse);

        SecurityContextHolder.clearContext();

        jakarta.servlet.http.HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}