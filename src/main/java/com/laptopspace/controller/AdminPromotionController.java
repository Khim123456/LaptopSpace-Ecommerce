package com.laptopspace.controller;

import com.laptopspace.entity.Laptop;
import com.laptopspace.repository.CategoryRepository;
import com.laptopspace.repository.LaptopRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/admin/promotions")
public class AdminPromotionController {

    @Autowired
    private LaptopRepository laptopRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    // =========================================================
    // 1. Hiển thị trang Quản lý Khuyến mãi
    // =========================================================
    @GetMapping
    public String showPromotionPage(Model model) {
        model.addAttribute("categories", categoryRepository.findAll());
        return "admin/promotion/index";
    }

    // =========================================================
    // 2. Xử lý Áp dụng giảm giá (Nâng cấp: Hỗ trợ TOÀN SÀN)
    // =========================================================
    @PostMapping("/apply-category")
    public String applyDiscountToCategory(@RequestParam("categoryId") String categoryIdStr, 
                                          @RequestParam("discountPercent") Double discountPercent) {
        List<Laptop> laptops;

        // Bắt sự kiện nếu Admin chọn "Áp dụng cho TẤT CẢ sản phẩm"
        if ("ALL".equals(categoryIdStr)) {
            laptops = laptopRepository.findAll();
        } else {
            // Nếu chọn danh mục cụ thể thì ép kiểu String về lại Long
            Long categoryId = Long.parseLong(categoryIdStr);
            laptops = laptopRepository.findByCategoryId(categoryId);
        }
        
        for (Laptop laptop : laptops) {
            if (laptop.getPrice() != null) {
                // Công thức tính giá chuẩn: Giá gốc * (1 - % giảm)
                double newPrice = laptop.getPrice() * (1 - (discountPercent / 100.0));
                
                // Mẹo nhỏ: Dùng Math.round để làm tròn số đuôi, tránh lỗi hiển thị thập phân lẻ tẻ của Java
                laptop.setDiscountPrice((double) Math.round(newPrice));
            }
        }
        
        // Lưu hàng loạt xuống DB
        laptopRepository.saveAll(laptops);
        return "redirect:/admin/promotions?success=true";
    }

    // =========================================================
    // 3. Xử lý Hủy Sale (Nâng cấp: Hỗ trợ TOÀN SÀN)
    // =========================================================
    @PostMapping("/clear-category")
    public String clearDiscountCategory(@RequestParam("categoryId") String categoryIdStr) {
        List<Laptop> laptops;

        // Bắt sự kiện nếu Admin chọn "Gỡ Sale toàn bộ Website"
        if ("ALL".equals(categoryIdStr)) {
            laptops = laptopRepository.findAll();
        } else {
            Long categoryId = Long.parseLong(categoryIdStr);
            laptops = laptopRepository.findByCategoryId(categoryId);
        }

        for (Laptop laptop : laptops) {
            // Đỉnh cao an toàn: Chỉ cần set Discount về NULL
            // Giao diện sẽ tự động hiển thị lại cột Price gốc nguyên vẹn!
            laptop.setDiscountPrice(null); 
        }
        
        laptopRepository.saveAll(laptops);
        return "redirect:/admin/promotions?cleared=true";
    }
}