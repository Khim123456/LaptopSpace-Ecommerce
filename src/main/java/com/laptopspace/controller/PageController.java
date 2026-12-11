package com.laptopspace.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    // 1. Điều hướng sang trang Giới thiệu
    @GetMapping("/about")
    public String showAboutPage() {
        return "about"; // Trỏ đúng về file about.html trong thư mục templates
    }

    // 2. Điều hướng sang trang Liên hệ
    @GetMapping("/contact")
    public String showContactPage() {
        return "contact"; // Trỏ đúng về file contact.html trong thư mục templates
    }
}