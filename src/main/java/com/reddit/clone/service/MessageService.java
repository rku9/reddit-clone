package com.reddit.clone.service;

import com.reddit.clone.dto.chat.ChatMessageDto;
import com.reddit.clone.dto.chat.ConversationDto;
import com.reddit.clone.entity.Message;
import com.reddit.clone.entity.MessageType;
import com.reddit.clone.entity.User;
import com.reddit.clone.repository.MessageRepository;
import com.reddit.clone.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    public List<Message> getConversation(Long userId1, Long userId2) {
        User u1 = userRepository.findById(userId1).orElseThrow();
        User u2 = userRepository.findById(userId2).orElseThrow();
        List<Message> messages = messageRepository.findConversationBetweenUsers(u1.getId(), u2.getId());
        messages.stream()
                .filter(m -> m.getReceiver().getId().equals(userId1) && !m.isRead())
                .forEach(m -> m.setRead(true));
        return  messageRepository.saveAll(messages);
    }

    public void sendMessage(Long senderId, Long receiverId, String content) {
        User sender = userRepository.findById(senderId).orElseThrow();
        User receiver = userRepository.findById(receiverId).orElseThrow();

        Message message = new Message();
        message.setSender(sender);
        message.setReceiver(receiver);
        message.setContent(content);
        message.setRead(false);
        message.setSentAt(Instant.now());
        messageRepository.save(message);
    }

    public List<Message> receivedMessages(Long userId){
        return messageRepository.findLatestMessagesFromEachSender(userId);
    }

    public int countUnreadMessages(Long id){
        return messageRepository.countByReceiverIdAndIsReadFalse(id);
    }

    public Message saveChatMessage(ChatMessageDto dto) {
        User sender = userRepository.findByUsername(dto.getSenderUsername())
                .orElseThrow(() -> new RuntimeException("Sender not found: " + dto.getSenderUsername()));
        
        User receiver = null;
        if (dto.getReceiverUsername() != null) {
            receiver = userRepository.findByUsername(dto.getReceiverUsername())
                    .orElse(null);
        }

        Message message = Message.builder()
                .sender(sender)
                .receiver(receiver)
                .content(dto.getContent())
                .type(dto.getType())
                .isRead(false)
                .build();

        return messageRepository.save(message);
    }

    public ChatMessageDto convertToDto(Message message) {
        return ChatMessageDto.builder()
                .id(message.getId())
                .senderUsername(message.getSender().getUsername())
                .receiverUsername(message.getReceiver() != null ? message.getReceiver().getUsername() : null)
                .content(message.getContent())
                .type(message.getType())
                .sentAt(message.getSentAt())
                .isRead(message.isRead())
                .build();
    }

    public List<Message> getConversationByUsernames(String username1, String username2) {
        User user1 = userRepository.findByUsername(username1)
                .orElseThrow(() -> new RuntimeException("User not found: " + username1));
        User user2 = userRepository.findByUsername(username2)
                .orElseThrow(() -> new RuntimeException("User not found: " + username2));
        
        List<Message> messages = messageRepository.findConversationBetweenUsers(user1.getId(), user2.getId());
        
        // Mark messages as read for the current user (user1)
        messages.stream()
                .filter(m -> m.getReceiver() != null && m.getReceiver().getId().equals(user1.getId()) && !m.isRead())
                .forEach(m -> m.setRead(true));
        
        return messageRepository.saveAll(messages);
    }

    public List<ConversationDto> getUserConversations(String username) {
        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
        
        // Get all messages where user is sender or receiver (excluding public messages)
        List<Message> allMessages = messageRepository.findAllReceivedMessages(currentUser.getId());
        List<Message> sentMessages = messageRepository.findAll().stream()
                .filter(m -> m.getSender().getId().equals(currentUser.getId()) && m.getReceiver() != null)
                .collect(Collectors.toList());
        
        // Combine and group by conversation partner
        Map<String, List<Message>> conversationMap = new HashMap<>();
        
        for (Message msg : allMessages) {
            if (msg.getReceiver() != null) {
                String otherUsername = msg.getSender().getUsername();
                conversationMap.computeIfAbsent(otherUsername, k -> new ArrayList<>()).add(msg);
            }
        }
        
        for (Message msg : sentMessages) {
            String otherUsername = msg.getReceiver().getUsername();
            conversationMap.computeIfAbsent(otherUsername, k -> new ArrayList<>()).add(msg);
        }
        
        // Create ConversationDto for each conversation
        List<ConversationDto> conversations = new ArrayList<>();
        
        for (Map.Entry<String, List<Message>> entry : conversationMap.entrySet()) {
            String otherUsername = entry.getKey();
            List<Message> messages = entry.getValue();
            
            // Sort by date to get latest message
            messages.sort(Comparator.comparing(Message::getSentAt).reversed());
            Message lastMessage = messages.get(0);
            
            // Count unread messages
            int unreadCount = (int) messages.stream()
                    .filter(m -> m.getReceiver() != null && 
                            m.getReceiver().getUsername().equals(username) && 
                            !m.isRead())
                    .count();
            
            // Get other user info
            User otherUser = userRepository.findByUsername(otherUsername).orElse(null);
            if (otherUser == null) continue;
            
            String displayName = otherUser.getProfile() != null && otherUser.getProfile().getDisplayName() != null
                    ? otherUser.getProfile().getDisplayName()
                    : otherUsername;
            
            String avatar = otherUser.getProfile() != null && otherUser.getProfile().getProfileImageUrl() != null
                    ? otherUser.getProfile().getProfileImageUrl()
                    : "https://www.redditstatic.com/avatars/defaults/v2/avatar_default_1.png";
            
            ConversationDto conv = ConversationDto.builder()
                    .otherUsername(otherUsername)
                    .otherUserDisplayName(displayName)
                    .otherUserAvatar(avatar)
                    .lastMessagePreview(truncate(lastMessage.getContent(), 60))
                    .lastMessageSender(lastMessage.getSender().getUsername())
                    .lastMessageTime(formatTimeAgo(lastMessage.getSentAt()))
                    .unreadCount(unreadCount)
                    .build();
            
            conversations.add(conv);
        }
        
        // Sort by last message time (most recent first)
        conversations.sort((a, b) -> b.getLastMessageTime().compareTo(a.getLastMessageTime()));
        
        return conversations;
    }
    
    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        return text.length() > maxLength ? text.substring(0, maxLength) + "..." : text;
    }
    
    private String formatTimeAgo(Instant instant) {
        Duration duration = Duration.between(instant, Instant.now());
        
        long seconds = duration.getSeconds();
        if (seconds < 60) return seconds + "s ago";
        
        long minutes = seconds / 60;
        if (minutes < 60) return minutes + "m ago";
        
        long hours = minutes / 60;
        if (hours < 24) return hours + "h ago";
        
        long days = hours / 24;
        if (days < 7) return days + "d ago";
        
        long weeks = days / 7;
        if (weeks < 4) return weeks + "w ago";
        
        long months = days / 30;
        if (months < 12) return months + "mo ago";
        
        long years = days / 365;
        return years + "y ago";
    }
}
