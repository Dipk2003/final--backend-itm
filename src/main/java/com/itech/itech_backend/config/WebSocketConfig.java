package com.itech.itech_backend.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
@Slf4j
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                
                if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                    try {
                        // Extract token from headers
                        String authToken = accessor.getFirstNativeHeader("Authorization");
                        
                        if (authToken != null && authToken.startsWith("Bearer ")) {
                            String token = authToken.substring(7);
                            
                            // Here you would validate the JWT token and extract user info
                            // For now, we'll extract the username from the token (you'll need to implement JWT validation)
                            String username = extractUsernameFromToken(token);
                            
                            if (username != null) {
                                // Create authentication object
                                Authentication authentication = new UsernamePasswordAuthenticationToken(
                                    username, null, null
                                );
                                
                                // Set user in the accessor
                                accessor.setUser(authentication);
                                log.info("\ud83d\udd17 WebSocket authenticated user: {}", username);
                            } else {
                                log.warn("\u26a0\ufe0f WebSocket connection with invalid token");
                            }
                        } else {
                            log.warn("\u26a0\ufe0f WebSocket connection without auth token");
                        }
                    } catch (Exception e) {
                        log.error("\u274c Error processing WebSocket authentication: {}", e.getMessage());
                    }
                }
                
                return message;
            }
        });
    }
    
    // TODO: Implement proper JWT token validation
    private String extractUsernameFromToken(String token) {
        try {
            // This is a placeholder - you'll need to implement actual JWT validation
            // For now, let's assume a basic implementation
            log.debug("\ud83d\udd0d Extracting username from WebSocket token");
            // You would use your JWT service here to validate and extract username
            return "testuser"; // Placeholder - replace with actual JWT parsing
        } catch (Exception e) {
            log.error("\u274c Failed to extract username from WebSocket token: {}", e.getMessage());
            return null;
        }
    }
}
