package com.reddit.clone.controller;

import com.reddit.clone.dto.chat.ChatMessageDto;
import com.reddit.clone.entity.Message;
import com.reddit.clone.entity.User;
import com.reddit.clone.service.MessageService;
import com.reddit.clone.service.UserService;
import com.reddit.clone.service.auth.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class ChatController {

    private final MessageService messageService;
    private final UserService userService;
    private final AuthService authService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat.sendMessage")
    @SendTo("/topic/public")
    public ChatMessageDto sendMessage(@Payload ChatMessageDto chatMessage){
        Message savedMessage = messageService.saveChatMessage(chatMessage);
        return messageService.convertToDto(savedMessage);
    }

    @MessageMapping("/chat.addUser")
    @SendTo("/topic/public")
    public ChatMessageDto addUser(@Payload ChatMessageDto chatMessage,
                           SimpMessageHeaderAccessor headerAccessor) {
        headerAccessor.getSessionAttributes().put("username", chatMessage.getSenderUsername());
        return chatMessage;
    }

    @GetMapping("/chat/room")
    public String chatRoom() {
        return "chat/room";
    }

    @GetMapping("/chat/list")
    public String chatList(Model model) {
        User currentUser = authService.getCurrentUser();
        var conversations = messageService.getUserConversations(currentUser.getUsername());
        
        model.addAttribute("conversations", conversations);
        model.addAttribute("currentUsername", currentUser.getUsername());
        
        return "chat/list";
    }

    @GetMapping("/chat/private/{username}")
    public String privateChat(@PathVariable String username, Model model) {
        User currentUser = authService.getCurrentUser();
        User recipient = userService.findByUsername(username);
        
        if (recipient == null) {
            throw new RuntimeException("User not found: " + username);
        }
        
        // Load existing conversation
        List<Message> messages = messageService.getConversationByUsernames(
            currentUser.getUsername(), 
            username
        );
        
        model.addAttribute("messages", messages);
        model.addAttribute("currentUsername", currentUser.getUsername());
        model.addAttribute("recipientUsername", username);
        
        return "chat/private";
    }

    @MessageMapping("/chat.sendPrivateMessage")
    public void sendPrivateMessage(@Payload ChatMessageDto chatMessage) {
        // Save message to database
        Message savedMessage = messageService.saveChatMessage(chatMessage);
        ChatMessageDto dto = messageService.convertToDto(savedMessage);
        
        // Send to recipient's private queue
        messagingTemplate.convertAndSendToUser(
            chatMessage.getReceiverUsername(),
            "/queue/messages",
            dto
        );
        
        // Also send to sender for confirmation (their own message)
        messagingTemplate.convertAndSendToUser(
            chatMessage.getSenderUsername(),
            "/queue/messages",
            dto
        );
    }

    @MessageMapping("/chat.typing")
    public void handleTyping(@Payload TypingIndicator typingIndicator) {
        // Send typing indicator to recipient
        messagingTemplate.convertAndSendToUser(
            typingIndicator.getReceiverUsername(),
            "/queue/typing",
            typingIndicator
        );
    }

    // Inner class for typing indicator
    public static class TypingIndicator {
        private String senderUsername;
        private String receiverUsername;
        private boolean typing;

        public String getSenderUsername() {
            return senderUsername;
        }

        public void setSenderUsername(String senderUsername) {
            this.senderUsername = senderUsername;
        }

        public String getReceiverUsername() {
            return receiverUsername;
        }

        public void setReceiverUsername(String receiverUsername) {
            this.receiverUsername = receiverUsername;
        }

        public boolean isTyping() {
            return typing;
        }

        public void setTyping(boolean typing) {
            this.typing = typing;
        }
    }
}
