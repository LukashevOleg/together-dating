package com.together.dating.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * Перехватчик STOMP-сообщений.
 *
 * При CONNECT извлекает X-User-Id из заголовков и кладёт в сессию,
 * чтобы ChatWsController мог читать userId без повторного разбора токена.
 *
 * В нашей архитектуре JWT валидируется на Gateway, поэтому здесь
 * мы доверяем заголовку X-User-Id (так же, как REST-контроллеры).
 * При прямом WS-соединении (без Gateway) клиент должен передавать
 * X-User-Id в STOMP CONNECT headers.
 */
@Slf4j
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    public static final String USER_ID_SESSION_KEY = "userId";

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null) return message;

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String userIdHeader = accessor.getFirstNativeHeader("X-User-Id");
            if (userIdHeader != null) {
                try {
                    Long userId = Long.parseLong(userIdHeader);
                    accessor.getSessionAttributes().put(USER_ID_SESSION_KEY, userId);
                    log.debug("WS CONNECT: userId={}", userId);
                } catch (NumberFormatException e) {
                    log.warn("Invalid X-User-Id in STOMP CONNECT: {}", userIdHeader);
                }
            }
        }
        return message;
    }
}