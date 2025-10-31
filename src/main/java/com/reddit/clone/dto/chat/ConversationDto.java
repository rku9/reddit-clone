package com.reddit.clone.dto.chat;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConversationDto {
    private String otherUsername;
    private String otherUserDisplayName;
    private String otherUserAvatar;
    private String lastMessagePreview;
    private String lastMessageSender;
    private String lastMessageTime;
    private int unreadCount;
}
