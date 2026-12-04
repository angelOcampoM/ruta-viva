package mx.utez.rutaviva.seguridad;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

/**
 * El navegador no deja mandar headers en el handshake del WebSocket,
 * por eso el token viaja en el CONNECT de STOMP. Los clientes solo escuchan:
 * todo lo que se publica sale del servidor.
 */
@Component
public class StompTokenInterceptor implements ChannelInterceptor {

    private final JwtDecoder decoder;
    private final UsuarioJwtConverter converter;

    public StompTokenInterceptor(JwtDecoder decoder, UsuarioJwtConverter converter) {
        this.decoder = decoder;
        this.converter = converter;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        if (StompCommand.CONNECT.equals(accessor.getCommand()) || StompCommand.STOMP.equals(accessor.getCommand())) {
            String header = accessor.getFirstNativeHeader("Authorization");
            if (header == null || !header.startsWith("Bearer ")) {
                throw new MessageDeliveryException("Falta el token");
            }
            try {
                accessor.setUser(converter.convert(decoder.decode(header.substring(7))));
            } catch (JwtException | AuthenticationException e) {
                throw new MessageDeliveryException("Token invalido");
            }
        } else if (StompCommand.SEND.equals(accessor.getCommand())) {
            throw new MessageDeliveryException("Este canal es solo de lectura");
        }
        return message;
    }
}
