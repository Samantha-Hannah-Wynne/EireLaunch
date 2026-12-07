package com.example.eirelaunch.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// A Controller returns an HTML template name instead of plain text.
@Controller
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "home";
    }
}
