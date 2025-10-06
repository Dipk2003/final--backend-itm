package com.itech.itech_backend.modules.shared.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/socket.io")
@Slf4j
@CrossOrigin(origins = {"http://localhost:3000", "http://127.0.0.1:3000"})
public class SocketCompatibilityController {

    /**
     * Handle Socket.io polling requests gracefully
     * This prevents 403 errors when frontend tries to connect to Socket.io
     */
    @GetMapping("/**")
    public ResponseEntity<Map<String, Object>> handleSocketIoGet() {
        log.info("🔌 Socket.io GET request received - redirecting to WebSocket");
        return ResponseEntity.ok(Map.of(
            "message", "This backend uses Spring WebSocket, not Socket.io",
            "websocket_endpoint", "/ws",
            "protocol", "STOMP",
            "documentation", "Use STOMP client to connect to /ws endpoint",
            "status", "websocket_available"
        ));
    }

    @PostMapping("/**")
    public ResponseEntity<Map<String, Object>> handleSocketIoPost() {
        log.info("🔌 Socket.io POST request received - redirecting to WebSocket");
        return ResponseEntity.ok(Map.of(
            "message", "This backend uses Spring WebSocket, not Socket.io",
            "websocket_endpoint", "/ws",
            "protocol", "STOMP",
            "documentation", "Use STOMP client to connect to /ws endpoint",
            "status", "websocket_available"
        ));
    }

    @RequestMapping(value = "/**", method = {RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.PATCH})
    public ResponseEntity<Map<String, Object>> handleSocketIoOther() {
        log.info("🔌 Socket.io request received - redirecting to WebSocket");
        return ResponseEntity.ok(Map.of(
            "message", "This backend uses Spring WebSocket, not Socket.io",
            "websocket_endpoint", "/ws",
            "protocol", "STOMP",
            "documentation", "Use STOMP client to connect to /ws endpoint",
            "status", "websocket_available"
        ));
    }

    /**
     * Provide WebSocket connection information
     */
    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> getWebSocketInfo() {
        return ResponseEntity.ok(Map.of(
            "websocket_endpoint", "/ws",
            "protocol", "STOMP",
            "supported_transports", new String[]{"websocket", "xhr-polling", "xhr-streaming"},
            "message_broker_prefixes", new String[]{"/topic", "/queue"},
            "application_destination_prefix", "/app",
            "user_destination_prefix", "/user",
            "connection_example", "Connect to ws://localhost:8080/ws using STOMP client",
            "documentation_url", "https://spring.io/guides/gs/messaging-stomp-websocket/"
        ));
    }
}