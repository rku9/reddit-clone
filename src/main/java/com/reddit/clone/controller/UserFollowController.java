package com.reddit.clone.controller;

import com.reddit.clone.entity.User;
import com.reddit.clone.service.UserService;
import com.reddit.clone.service.auth.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

public class UserFollowController {

    private final UserService userService;
    private final AuthService authService;

    public UserFollowController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @GetMapping("/{username}/follow")
    public String followUser(@PathVariable String username) {
        User loggedInUser = authService.getCurrentUser();
        User targetUser = userService.findByUsername(username);

        if (loggedInUser == null) {
            return "redirect:/login";
        }

        if (loggedInUser.getUsername().equals(username)) {
            return "redirect:/user/" + username;
        }

        userService.followUser(loggedInUser, targetUser);

        return "redirect:/user/" + username;
    }

    @GetMapping("/{username}/unfollow")
    public String unfollowUser(@PathVariable String username, RedirectAttributes redirectAttributes) {
        try {
            User loggedInUser = authService.getCurrentUser();
            User targetUser = userService.findByUsername(username);

            if (loggedInUser == null) {
                redirectAttributes.addFlashAttribute("error", "You must be logged in to unfollow users");
                return "redirect:/login";
            }

            userService.unfollowUser(loggedInUser, targetUser);
            redirectAttributes.addFlashAttribute("success", "You have unfollowed " + username);

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to unfollow user: " + e.getMessage());
        }

        return "redirect:/user/" + username;
    }
}
