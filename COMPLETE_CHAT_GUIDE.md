# Complete Chat System Guide - Reddit Clone

## 📋 Table of Contents
1. [Overview](#overview)
2. [Features](#features)
3. [Quick Start](#quick-start)
4. [Public Chat Room](#public-chat-room)
5. [Private User-to-User Chat](#private-user-to-user-chat)
6. [Architecture](#architecture)
7. [API Reference](#api-reference)
8. [Testing Guide](#testing-guide)
9. [Troubleshooting](#troubleshooting)

---

## Overview

The Reddit Clone application now includes a complete real-time chat system with two main features:
- **Public Chat Room**: Group chat for all users
- **Private Messaging**: One-on-one conversations between users

Both features use WebSocket (STOMP over SockJS) for real-time bidirectional communication with message persistence.

---

## Features

### ✅ Public Chat Room
- Real-time group messaging
- Join/Leave notifications
- User session management
- Message persistence
- Reddit-themed UI

### ✅ Private Messaging
- One-on-one conversations
- Real-time message delivery
- Typing indicators
- Message history loading
- Read/unread tracking
- User-specific secure channels

### ✅ Common Features
- WebSocket with SockJS fallback
- Database persistence (JPA/Hibernate)
- Authentication required
- Responsive design
- Automatic reconnection

---

## Quick Start

### 1. Start the Application
```bash
./mvnw clean spring-boot:run
```

### 2. Access Chat Features

**Public Chat Room:**
```
http://localhost:8080/chat/room
```
- Or click chat icon (💬) in navigation bar

**Private Chat:**
1. Go to any user profile: `/user/{username}`
2. Click "Start Chat" button
3. Or directly: `http://localhost:8080/chat/private/{username}`

---

## Public Chat Room

### Access
- **URL**: `http://localhost:8080/chat/room`
- **Navigation**: Click chat icon in top menu (when logged in)

### Features
- Multi-user real-time chat
- Username entry on join
- Join/Leave notifications
- Message broadcasting to all users
- Persistent storage of all messages

### WebSocket Endpoints
```
Connection:  /ws
Subscribe:   /topic/public
Send:        /app/chat.sendMessage
Add User:    /app/chat.addUser
```

### Message Types
- `CHAT`: Regular messages
- `JOIN`: User joined notification
- `LEAVE`: User left notification
- `DISCONNECT`: User disconnected unexpectedly

### Example Usage
```javascript
// Connect
const socket = new SockJS('/ws');
const stompClient = Stomp.over(socket);

// Subscribe to public channel
stompClient.subscribe('/topic/public', function(message) {
    console.log(JSON.parse(message.body));
});

// Send message
stompClient.send("/app/chat.sendMessage", {}, JSON.stringify({
    senderUsername: 'john',
    content: 'Hello everyone!',
    type: 'CHAT'
}));
```

---

## Private User-to-User Chat

### Access
1. **Via User Profile**:
   - Navigate to `/user/{username}`
   - Click "Start Chat" button

2. **Direct URL**:
   ```
   http://localhost:8080/chat/private/{username}
   ```

### Features
- Point-to-point messaging
- Real-time delivery to both users
- Message history loads automatically
- Typing indicators (debounced)
- Online status indicator
- Read receipts

### WebSocket Endpoints
```
Connection:         /ws
Send Message:       /app/chat.sendPrivateMessage
Typing Indicator:   /app/chat.typing
Receive Messages:   /user/{username}/queue/messages
Receive Typing:     /user/{username}/queue/typing
```

### Example Usage
```javascript
// Subscribe to private channel
stompClient.subscribe('/user/' + currentUsername + '/queue/messages', 
    function(message) {
        displayMessage(JSON.parse(message.body));
    }
);

// Send private message
stompClient.send("/app/chat.sendPrivateMessage", {}, JSON.stringify({
    senderUsername: 'john',
    receiverUsername: 'jane',
    content: 'Hi Jane!',
    type: 'CHAT'
}));

// Send typing indicator
stompClient.send("/app/chat.typing", {}, JSON.stringify({
    senderUsername: 'john',
    receiverUsername: 'jane',
    typing: true
}));
```

---

## Architecture

### Technology Stack
- **Backend**: Spring Boot 3.5.6, Spring WebSocket
- **Protocol**: STOMP over SockJS
- **Database**: JPA/Hibernate (PostgreSQL/MySQL/H2)
- **Frontend**: Vanilla JavaScript, Bootstrap 5
- **Security**: Spring Security (Session-based)

### Message Flow Diagram

#### Public Chat
```
User A → WebSocket → /app/chat.sendMessage
         ↓
    ChatController
         ↓
    MessageService (Save to DB)
         ↓
    Broadcast → /topic/public
         ↓
    All Connected Users
```

#### Private Chat
```
User A → WebSocket → /app/chat.sendPrivateMessage
         ↓
    ChatController
         ↓
    MessageService (Save to DB)
         ↓
    SimpMessagingTemplate
         ├→ /user/userB/queue/messages (User B)
         └→ /user/userA/queue/messages (User A confirmation)
```

### Database Schema

```sql
CREATE TABLE messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sender_id BIGINT NOT NULL,
    receiver_id BIGINT NULL,  -- NULL = public, NOT NULL = private
    content TEXT NOT NULL,
    type VARCHAR(20) NOT NULL,
    is_read BOOLEAN DEFAULT FALSE,
    sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    FOREIGN KEY (sender_id) REFERENCES users(id),
    FOREIGN KEY (receiver_id) REFERENCES users(id),
    
    INDEX idx_conversation (sender_id, receiver_id),
    INDEX idx_receiver_unread (receiver_id, is_read)
);
```

### Key Components

**Backend:**
- `ChatController.java` - WebSocket & HTTP endpoints
- `MessageService.java` - Business logic & DB operations
- `MessageRepository.java` - Data access layer
- `WebSocketConfig.java` - WebSocket configuration
- `WebSocketEventListener.java` - Connection lifecycle
- `SecurityConfig.java` - Security & CSRF config

**Frontend:**
- `chat/room.html` - Public chat UI
- `chat/private.html` - Private chat UI
- SockJS & STOMP.js libraries

**DTOs:**
- `ChatMessageDto.java` - Message transfer object
- `MessageType.java` - Enum (CHAT, JOIN, LEAVE, DISCONNECT)

---

## API Reference

### HTTP Endpoints

#### GET /chat/room
Open public chat room page.
- **Auth**: Required
- **Returns**: HTML page

#### GET /chat/private/{username}
Open private chat with specific user.
- **Auth**: Required
- **Path Param**: `username` - Target user's username
- **Returns**: HTML page with message history

### WebSocket Endpoints

#### /app/chat.sendMessage
Send message to public chat.
- **Payload**: `ChatMessageDto`
- **Broadcast**: `/topic/public`

```json
{
  "senderUsername": "john",
  "content": "Hello!",
  "type": "CHAT"
}
```

#### /app/chat.addUser
Add user to public chat.
- **Payload**: `ChatMessageDto`
- **Broadcast**: `/topic/public`

```json
{
  "senderUsername": "john",
  "type": "JOIN"
}
```

#### /app/chat.sendPrivateMessage
Send private message to specific user.
- **Payload**: `ChatMessageDto`
- **Send To**: `/user/{receiver}/queue/messages`

```json
{
  "senderUsername": "john",
  "receiverUsername": "jane",
  "content": "Private message",
  "type": "CHAT"
}
```

#### /app/chat.typing
Send typing indicator.
- **Payload**: `TypingIndicator`
- **Send To**: `/user/{receiver}/queue/typing`

```json
{
  "senderUsername": "john",
  "receiverUsername": "jane",
  "typing": true
}
```

---

## Testing Guide

### Manual Testing Checklist

#### Public Chat Room
- [ ] Open `/chat/room` in two different browsers
- [ ] Enter different usernames
- [ ] Send messages and verify both users see them
- [ ] Close one browser and verify "left" notification
- [ ] Refresh page and verify reconnection works

#### Private Chat
- [ ] Login as User A, go to User B's profile
- [ ] Click "Start Chat" button
- [ ] Send message: "Hello from A"
- [ ] Open incognito/different browser, login as User B
- [ ] Go to User A's profile, click "Start Chat"
- [ ] Verify "Hello from A" is visible
- [ ] Send reply: "Hi from B"
- [ ] Switch to User A browser, verify reply appears instantly
- [ ] Type in message box, verify User B sees typing indicator
- [ ] Stop typing, verify indicator disappears after 2 seconds

#### Message Persistence
- [ ] Send messages between users
- [ ] Close browsers/logout
- [ ] Login again and open same chat
- [ ] Verify all messages are still there
- [ ] Check database to confirm messages are saved

#### Error Handling
- [ ] Try accessing `/chat/private/nonexistentuser`
- [ ] Verify error handling works
- [ ] Disconnect internet, verify reconnection
- [ ] Test with slow network connection

---

## Troubleshooting

### Issue: WebSocket Connection Failed

**Symptoms:**
- Messages not sending
- "Connection error" in console

**Solutions:**
1. Check CSRF is disabled for `/ws/**` in `SecurityConfig`
2. Verify WebSocket endpoint is accessible
3. Check browser console for specific errors
4. Try without proxy/firewall

### Issue: Messages Not Appearing

**Public Chat:**
- Verify subscription to `/topic/public`
- Check `stompClient.connected` is `true`
- Look for JavaScript errors in console

**Private Chat:**
- Verify correct username in subscription
- Check `/user/{username}/queue/messages` format
- Ensure both users are connected

### Issue: Typing Indicator Not Working

**Solutions:**
1. Check subscription to `/user/{username}/queue/typing`
2. Verify debounce timeout is set (2 seconds)
3. Check input event listener is attached
4. Look for errors in `handleTyping()` method

### Issue: Old Messages Not Loading

**Solutions:**
1. Check `MessageRepository.findConversationBetweenUsers()` query
2. Verify users exist in database
3. Check Spring Security authentication
4. Review server logs for SQL errors

### Issue: Can't Send to Specific User

**Solutions:**
1. Verify `SimpMessagingTemplate` is injected
2. Check username is correct (case-sensitive)
3. Ensure `/queue` is enabled in broker config
4. Review `convertAndSendToUser()` parameters

### Common Errors

**"User not found" error:**
- Username doesn't exist in database
- Check spelling and case sensitivity

**"Authentication required" error:**
- User not logged in
- Session expired
- Redirect to `/login`

**Messages duplicating:**
- Multiple subscriptions to same channel
- Check subscription cleanup on disconnect

---

## Performance Considerations

### Scalability
- **Current Setup**: In-memory broker (dev/small apps)
- **Production**: Use RabbitMQ or Apache ActiveMQ
- **Load Balancing**: Need session affinity or external broker

### Optimization Tips
1. **Message Pagination**: Load older messages on demand
2. **Connection Pooling**: Reuse WebSocket connections
3. **Debouncing**: Typing indicators already debounced
4. **Lazy Loading**: Don't load all conversations at once
5. **Caching**: Cache recent messages in Redis
6. **Compression**: Enable WebSocket compression
7. **CDN**: Serve static assets from CDN

### Database Indexes
```sql
-- Speed up conversation queries
CREATE INDEX idx_conversation ON messages(sender_id, receiver_id, sent_at);

-- Speed up unread count
CREATE INDEX idx_unread ON messages(receiver_id, is_read);

-- Speed up user lookup
CREATE INDEX idx_username ON users(username);
```

---

## Security Best Practices

### ✅ Implemented
- Authentication required for all chat features
- User validation before chat creation
- CSRF disabled only for WebSocket endpoints
- User-specific message queues
- Session-based user tracking

### 🔒 Additional Recommendations
1. **Rate Limiting**: Prevent spam/abuse
2. **Input Sanitization**: XSS protection (partially done)
3. **Message Encryption**: End-to-end encryption
4. **Profanity Filter**: Content moderation
5. **Block/Report**: User blocking feature
6. **Message Size Limits**: Prevent large payloads
7. **Connection Limits**: Max connections per user

---

## Future Enhancements

### High Priority
- [ ] Message editing/deletion
- [ ] File attachments (images, documents)
- [ ] Message reactions (emojis)
- [ ] Read receipts
- [ ] Conversation list view

### Medium Priority
- [ ] Message search functionality
- [ ] Push notifications
- [ ] Pagination for message history
- [ ] Presence system (accurate online status)
- [ ] Group chats (3+ users)

### Low Priority
- [ ] Voice/video calls (WebRTC)
- [ ] Screen sharing
- [ ] Message formatting (markdown)
- [ ] Giphy integration
- [ ] Chat themes

---

## Production Deployment

### Environment Variables
```properties
# WebSocket
spring.websocket.allowed-origins=https://yourdomain.com

# Database
spring.datasource.url=jdbc:postgresql://localhost:5432/reddit_db
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}

# Security
server.session.timeout=1800
```

### Nginx Configuration
```nginx
location /ws {
    proxy_pass http://localhost:8080/ws;
    proxy_http_version 1.1;
    proxy_set_header Upgrade $http_upgrade;
    proxy_set_header Connection "upgrade";
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_read_timeout 86400;
}
```

### Docker Setup
```dockerfile
FROM openjdk:21-jdk-slim
COPY target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

---

## Support & Documentation

### Additional Resources
- [Spring WebSocket Docs](https://docs.spring.io/spring-framework/docs/current/reference/html/web.html#websocket)
- [STOMP Protocol](https://stomp.github.io/)
- [SockJS](https://github.com/sockjs/sockjs-client)

### Getting Help
1. Check browser console for errors
2. Review server logs (`logs/spring.log`)
3. Verify WebSocket connection in Network tab
4. Test with simple message first
5. Check database for persisted messages

---

## ✅ Summary

### What's Working
- ✅ Public chat room with broadcasting
- ✅ Private user-to-user messaging
- ✅ Real-time message delivery
- ✅ Message persistence
- ✅ Typing indicators
- ✅ User authentication
- ✅ Read/unread tracking
- ✅ Message history loading
- ✅ Automatic reconnection

### File Structure
```
reddit-clone/
├── src/main/java/com/reddit/clone/
│   ├── config/
│   │   ├── WebSocketConfig.java
│   │   ├── WebSocketEventListener.java
│   │   └── SecurityConfig.java
│   ├── controller/
│   │   └── ChatController.java
│   ├── service/
│   │   └── MessageService.java
│   ├── repository/
│   │   └── MessageRepository.java
│   ├── entity/
│   │   ├── Message.java
│   │   └── MessageType.java
│   └── dto/chat/
│       └── ChatMessageDto.java
├── src/main/resources/
│   └── templates/
│       └── chat/
│           ├── room.html
│           └── private.html
└── documentation/
    ├── CHAT_SETUP.md
    ├── PRIVATE_CHAT_SETUP.md
    └── COMPLETE_CHAT_GUIDE.md
```

---

**🎉 The chat system is fully functional and ready for use!**

Start the application and enjoy real-time messaging! 💬
