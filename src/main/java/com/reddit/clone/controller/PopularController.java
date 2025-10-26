package com.reddit.clone.controller;

import com.reddit.clone.entity.Post;
import com.reddit.clone.service.PostService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PopularController {
    private PostService postService;

    @Autowired
    public PopularController(PostService postService){
        this.postService = postService;
    }

    @GetMapping("/popular")
    public String getPopularPosts(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size,
                                  Model model){
        Pageable pageable = PageRequest.of(page, size);
        Page<Post> popularPosts = postService.findPostsByPopularity(pageable);
        model.addAttribute("posts",popularPosts);
        model.addAttribute("currentPage", popularPosts.getNumber());
        model.addAttribute("totalPages", popularPosts.getTotalPages());
        return "post/popularList";
    }
}
