package com.laptopspace.controller;

import com.laptopspace.entity.Laptop;
import com.laptopspace.repository.LaptopRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.stream.Collectors; // Chú ý có import này

@Controller
public class HomeController {

    @Autowired
    private LaptopRepository laptopRepository;

    @GetMapping("/")
    public String home(Model model, 
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "categoryId", required = false) Long categoryId) {
        
        if ((keyword != null && !keyword.trim().isEmpty()) || categoryId != null) {
            String redirectUrl = "redirect:/shop?";
            if (keyword != null && !keyword.trim().isEmpty()) redirectUrl += "keyword=" + keyword + "&";
            if (categoryId != null) redirectUrl += "categoryId=" + categoryId;
            return redirectUrl;
        }

        // 1. Lấy 8 máy mới nhất (Bất kể có Sale hay không)
        List<Laptop> newLaptops = laptopRepository.findTop8ByActiveTrueAndStockQuantityGreaterThanOrderByIdDesc(0);

        // 2. Lấy máy Flash Sale (Rẻ nhất) và LỌC BỎ CÁC MÁY ĐÃ HIỂN THỊ Ở MỤC "MỚI VỀ"
        List<Laptop> rawSaleLaptops = laptopRepository.findTop20ByDiscountPriceIsNotNullAndActiveTrueAndStockQuantityGreaterThanOrderByDiscountPriceAsc(0);
        
        List<Laptop> saleLaptops = rawSaleLaptops.stream()
                .filter(saleLaptop -> newLaptops.stream().noneMatch(newLaptop -> newLaptop.getId().equals(saleLaptop.getId())))
                .limit(8) // Lọc xong thì chỉ lấy đúng 8 cái
                .collect(Collectors.toList());
        
        // 3. Gaming (ID = 1L)
        List<Laptop> gamingLaptops = laptopRepository.findTop8ByCategoryIdAndActiveTrueAndStockQuantityGreaterThanOrderByIdDesc(1L, 0);
        
        // 4. Văn Phòng (ID = 5L)
        List<Laptop> officeLaptops = laptopRepository.findTop8ByCategoryIdAndActiveTrueAndStockQuantityGreaterThanOrderByIdDesc(5L, 0);

        // 5. Đồ Họa (ID = 6L)
        List<Laptop> graphicLaptops = laptopRepository.findTop8ByCategoryIdAndActiveTrueAndStockQuantityGreaterThanOrderByIdDesc(6L, 0);

        model.addAttribute("newLaptops", newLaptops);
        model.addAttribute("saleLaptops", saleLaptops);
        model.addAttribute("gamingLaptops", gamingLaptops);
        model.addAttribute("officeLaptops", officeLaptops);
        model.addAttribute("graphicLaptops", graphicLaptops);
        
        return "index";
    }
}