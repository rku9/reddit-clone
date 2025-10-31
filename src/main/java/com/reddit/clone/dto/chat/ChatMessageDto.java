package com.reddit.clone.dto.chat;

import com.reddit.clone.entity.MessageType;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessageDto {
    private Long id;
    private String senderUsername;
    private String receiverUsername;
    private String content;
    private MessageType type;
    private Instant sentAt;
    private boolean isRead;
}
