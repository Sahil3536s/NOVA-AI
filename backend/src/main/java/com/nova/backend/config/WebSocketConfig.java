package com.nova.backend.config;

import com.nova.backend.android.AndroidConnectionManager;
import com.nova.backend.desktop.DesktopConnectionManager;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket configuration for Android Companion and Windows Desktop Agent connections.
 * - /ws/android : Android Companion WebSocket
 * - /ws/desktop : Windows Desktop Agent WebSocket
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final AndroidConnectionManager androidConnectionManager;
    private final DesktopConnectionManager desktopConnectionManager;

    public WebSocketConfig(AndroidConnectionManager androidConnectionManager, DesktopConnectionManager desktopConnectionManager) {
        this.androidConnectionManager = androidConnectionManager;
        this.desktopConnectionManager = desktopConnectionManager;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(androidConnectionManager, "/ws/android")
                .setAllowedOrigins("*");

        registry.addHandler(desktopConnectionManager, "/ws/desktop")
                .setAllowedOrigins("*");
    }
}

