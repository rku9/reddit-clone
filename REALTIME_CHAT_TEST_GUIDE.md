# Real-time Chat Testing Guide

## Changes Made

✅ **Real-time message updates** - Messages now appear instantly without page reload
✅ **Message filtering** - Only shows messages from the current conversation
✅ **Visual feedback** - Smooth slide-in animation for new messages
✅ **Notifications** - Browser tab title changes when receiving messages
✅ **Debug logging** - Console logs to help troubleshoot issues
✅ **Auto-reconnect** - Automatically reconnects if WebSocket connection drops

## How to Test

### Setup (2 Users Required)

1. **Start your Spring Boot application**
   ```bash
   ./mvnw spring-boot:run
   ```
   OR if you have environment variables:
   ```bash
   DB_URL=your_db_url DB_USER=your_user DB_PASSWORD=your_password ./mvnw spring-boot:run
   ```

2. **Open two different browsers** (or one normal + one incognito window):
   - Browser 1: Login as User A
   - Browser 2: Login as User B

### Test Real-time Messaging

1. **Browser 1 (User A)**:
   - Go to `/chat/private/{userB-username}`
   - Open browser console (F12) to see WebSocket logs
   - Look for: `✅ Connected to WebSocket` and `✅ Subscribed successfully`

2. **Browser 2 (User B)**:
   - Go to `/chat/private/{userA-username}`
   - Open browser console (F12)
   - Verify WebSocket connection

3. **Send Messages**:
   - Type a message in Browser 1 and hit Send
   - **Without refreshing**, the message should appear in **both** browsers instantly
   - You should see a slide-in animation
   - Browser 2 tab title should briefly show "💬 New Message"

4. **Reply**:
   - Type a message in Browser 2
   - It should appear instantly in Browser 1
   - No page reload required!

### Expected Console Logs

When sending a message:
```
📤 Sending message: {senderUsername: "user1", receiverUsername: "user2", content: "Hello!", type: "CHAT"}
```

When receiving a message:
```
📨 Message received: {"id":123,"senderUsername":"user2",...}
Processing received message: {id: 123, senderUsername: "user2",...}
✅ Displaying message in chat
```

### Troubleshooting

#### Messages not appearing?

1. **Check Console Logs**:
   - Do you see `✅ Connected to WebSocket`?
   - Do you see `✅ Subscribed successfully`?
   - Any error messages?

2. **WebSocket Connection Failed**:
   - Ensure Spring Boot is running
   - Check if `/ws` endpoint is accessible
   - Look for CORS or firewall issues

3. **Messages sent but not received**:
   - Check if both users are on the chat page
   - Verify usernames are correct
   - Look for filtering messages in console: `⚠️ Message not for this conversation`

4. **Database Connection**:
   - Ensure your environment variables are set:
     - `DB_URL`
     - `DB_USER`
     - `DB_PASSWORD`
   - Messages are still saved to database even if WebSocket delivery fails

## Features Included

### Real-time Features
- ✅ Instant message delivery
- ✅ Typing indicators
- ✅ Online/offline status indicator
- ✅ Message read status tracking
- ✅ Auto-scroll to latest message

### Persistence
- ✅ All messages saved to database
- ✅ Message history loads on page load
- ✅ Offline messages delivered when user logs in
- ✅ Unread message counts

### User Experience
- ✅ Smooth animations
- ✅ Browser tab notifications
- ✅ Mobile-responsive design
- ✅ Emoji support in messages

## Architecture

```
User A → Frontend (JS) → WebSocket (STOMP) → Spring Boot → Database
                                            ↓
                                     WebSocket (STOMP)
                                            ↓
User B ← Frontend (JS) ← WebSocket (STOMP) ← Spring Boot
```

**Message Flow:**
1. User A types message and clicks Send
2. JavaScript sends via WebSocket to `/app/chat.sendPrivateMessage`
3. `ChatController.sendPrivateMessage()` receives and saves to database
4. Message sent to User B via `/user/{username}/queue/messages`
5. User B's browser receives and displays message instantly
6. Message also sent back to User A for confirmation

## Next Steps (Optional Enhancements)

- [ ] Add sound notification for new messages
- [ ] Add desktop notifications (requires user permission)
- [ ] Add message reactions (emoji reactions)
- [ ] Add "seen by" indicators
- [ ] Add message deletion
- [ ] Add file/image sharing
- [ ] Add group chat support
