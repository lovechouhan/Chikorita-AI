package com.memex.jarvi.Services.user;

import com.memex.jarvi.Entities.ChatMessage;
import com.memex.jarvi.Entities.ChatSession;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Repository.ChatMessageRepository;
import com.memex.jarvi.Repository.ChatSessionRepository;
import com.memex.jarvi.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserServices {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatSessionRepository chatSessionRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    public User getUserById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    public User findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElse(null);
    }

    public List<ChatSession> getUserChatSessions(Long userId) {
        return chatSessionRepository.findChatSessionByUserId(userId);
    }

    public List<ChatMessage> getMessageByUserIdAndChatSessionId(Long userId, Long chatSessionId) {
        return chatMessageRepository.findByUserIdAndSessionId(userId, chatSessionId);
    }

    /**
     * Resolves the caller to a STABLE user row.
     *
     * This replaces the old createUser(), which always inserted - so every
     * /user/login call handed back a brand new userId and the caller silently
     * lost access to every Memory stored under their previous id. Memory rows
     * are linked by userId, so a duplicate user row orphans all of them.
     *
     * The id on the incoming body is deliberately ignored: until real auth
     * exists, trusting it would let any caller claim another user's account.
     */
    @Transactional
    public User loginOrRegister(User user) {

        if (user == null
                || user.getEmail() == null
                || user.getEmail().isBlank()) {
            throw new IllegalArgumentException("Email is required to sign in.");
        }

        String email = user.getEmail().trim();
        String name = user.getName() == null ? null : user.getName().trim();

        Optional<User> existing =
                userRepository.findByEmailIgnoreCase(email);

        if (existing.isPresent()) {
            User found = existing.get();

            // Refresh the display name if the client sent a newer one,
            // but never touch the id.
            if (name != null && !name.isBlank()
                    && !name.equals(found.getName())) {
                found.setName(name);
                return userRepository.save(found);
            }
            return found;
        }

        User created = new User();
        created.setEmail(email);
        created.setName(name);

        try {
            return userRepository.save(created);
        } catch (DataIntegrityViolationException e) {
            // Two concurrent logins for the same email can both pass the
            // lookup above; the unique index rejects the loser. Re-read rather
            // than surfacing a 500 - the other request just created the row.
            return userRepository.findByEmailIgnoreCase(email)
                    .orElseThrow(() -> e);
        }
    }


    public void saveUser(User user) {
        userRepository.save(user);
    }
}
