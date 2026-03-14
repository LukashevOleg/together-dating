package com.together.dating.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

/**
 * WebSocket / STOMP конфигурация.
 *
 * Клиент:
 *   1. Подключается к  ws://host/ws  (или  http://host/ws  через SockJS)
 *   2. Подписывается на  /topic/chat/{eventId}  — получает новые сообщения
 *   3. Отправляет сообщения на  /app/chat/{eventId}/send
 *   4. Для авторизации передаёт JWT в STOMP-заголовке Authorization при CONNECT
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /** Эндпоинт для установки WS-соединения */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")   // продакшн: укажи конкретные домены
                .withSockJS();                    // SockJS fallback
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Топики для broadcast-рассылки клиентам
        registry.enableSimpleBroker("/topic");

        // Префикс для @MessageMapping методов
        registry.setApplicationDestinationPrefixes("/app");
    }
}