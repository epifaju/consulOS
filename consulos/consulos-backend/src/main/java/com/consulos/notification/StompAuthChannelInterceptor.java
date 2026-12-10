package com.consulos.notification;

import com.consulos.auth.ConsulosUserDetails;
import com.consulos.auth.JwtService;
import com.consulos.auth.UserDetailsServiceImpl;
import com.consulos.logging.SensitiveDataMasker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.Principal;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    static final String FILE_TOPIC_PREFIX = "/topic/file.";

    private final JwtService jwtService;
    private final UserDetailsServiceImpl userDetailsService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = extractToken(accessor);
            if (!StringUtils.hasText(token) || !jwtService.validateToken(token)) {
                throw new IllegalArgumentException("JWT WebSocket invalide ou manquant");
            }
            String email = jwtService.extractEmail(token);
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            if (!(userDetails instanceof ConsulosUserDetails consulosUser) || !consulosUser.isEnabled()) {
                throw new IllegalArgumentException("Utilisateur WebSocket inactif");
            }
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(consulosUser, null, consulosUser.getAuthorities());
            accessor.setUser(authentication);
            log.debug("STOMP CONNECT authentifié pour {}", SensitiveDataMasker.maskEmail(email));
            return message;
        }

        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            ConsulosUserDetails user = requireAuthenticatedUser(accessor);
            authorizeFileTopicSubscribe(accessor.getDestination(), user.getOrganisationId());
        }

        return message;
    }

    private ConsulosUserDetails requireAuthenticatedUser(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        ConsulosUserDetails user = extractConsulosUser(principal);
        if (user == null || !user.isEnabled()) {
            throw new IllegalArgumentException("SUBSCRIBE non authentifié");
        }
        return user;
    }

    private static ConsulosUserDetails extractConsulosUser(Principal principal) {
        if (principal instanceof ConsulosUserDetails user) {
            return user;
        }
        if (principal instanceof Authentication authentication
                && authentication.getPrincipal() instanceof ConsulosUserDetails user) {
            return user;
        }
        return null;
    }

    /**
     * Seul {@code /topic/file.{organisationId}} est autorisé pour la file d'attente.
     * Tout autre {@code /topic/file.*} (autre org, UUID invalide, suffixe) est refusé.
     */
    void authorizeFileTopicSubscribe(String destination, UUID organisationId) {
        if (destination == null || !destination.startsWith(FILE_TOPIC_PREFIX)) {
            return;
        }
        String orgPart = destination.substring(FILE_TOPIC_PREFIX.length());
        if (!StringUtils.hasText(orgPart) || orgPart.indexOf('/') >= 0) {
            throw new IllegalArgumentException("SUBSCRIBE topic file refusé");
        }
        final UUID topicOrgId;
        try {
            topicOrgId = UUID.fromString(orgPart);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("SUBSCRIBE topic file refusé");
        }
        if (!organisationId.equals(topicOrgId)) {
            throw new IllegalArgumentException("SUBSCRIBE topic file refusé (organisation)");
        }
    }

    private String extractToken(StompHeaderAccessor accessor) {
        String authorization = accessor.getFirstNativeHeader("Authorization");
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        String accessToken = accessor.getFirstNativeHeader("access_token");
        if (StringUtils.hasText(accessToken)) {
            return accessToken.trim();
        }
        return null;
    }
}
