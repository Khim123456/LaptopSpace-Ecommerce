package com.laptopspace.controller;

import com.laptopspace.entity.Laptop;
import com.laptopspace.repository.BrandRepository;
import com.laptopspace.repository.CategoryRepository;
import com.laptopspace.repository.LaptopRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ShopController {

    @Autowired
    private LaptopRepository laptopRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    // ĐÃ THÊM: Repository của bảng Thương hiệu
    @Autowired
    private BrandRepository brandRepository; 

    @GetMapping("/shop")
    public String shop(
            @RequestParam(value = "keyword", required = false) String keyword, 
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "priceRange", required = false) String priceRange,
            @RequestParam(value = "brandId", required = false) Long brandId, // ĐÃ ĐỔI: TỪ String brand -> Long brandId
            @RequestParam(value = "ram", required = false) String ram,
            @RequestParam(value = "storage", required = false) String storage,
            @RequestParam(value = "sort", defaultValue = "newest") String sort,
            @RequestParam(value = "page", defaultValue = "0") int page, 
            @RequestParam(value = "size", defaultValue = "9") int size, 
            Model model) {

        // ==========================================================
        // 1. CHUẨN HÓA TỪ KHÓA TÌM KIẾM
        // ==========================================================
        String processedKeyword = keyword;
        if (processedKeyword != null && !processedKeyword.trim().isEmpty()) {
            processedKeyword = processedKeyword.toLowerCase().trim();
            processedKeyword = processedKeyword.replace("mỏng nhẹ", "nhẹ");
            if (!processedKeyword.equals("laptop") && !processedKeyword.equals("lap")) {
                processedKeyword = processedKeyword.replace("laptop", "").replace("lap", "").trim();
            }
            processedKeyword = processedKeyword.replaceAll("\\s+", " ");
        }

        // ==========================================================
        // 2. TÁCH KHOẢNG GIÁ
        // ==========================================================
        Double minPrice = null; Double maxPrice = null;
        if (priceRange != null && !priceRange.isEmpty()) {
            String[] parts = priceRange.split("-");
            minPrice = Double.parseDouble(parts[0]);
            maxPrice = Double.parseDouble(parts[1]);
        }

        // ==========================================================
        // 3. XỬ LÝ SẮP XẾP
        // ==========================================================
        Sort sortObj = Sort.by("id").descending(); 
        if ("price_asc".equals(sort)) {
            sortObj = Sort.by("price").ascending();
        } else if ("price_desc".equals(sort)) {
            sortObj = Sort.by("price").descending();
        }

        Pageable pageable = PageRequest.of(page, size, sortObj);

        // ==========================================================
        // 4. GỌI HÀM LỌC TỪ DATABASE (Truyền brandId vào)
        // ==========================================================
        Page<Laptop> laptopPage = laptopRepository.filterLaptops(processedKeyword, categoryId, minPrice, maxPrice, brandId, ram, storage, pageable);

        // ==========================================================
        // 5. TRẢ DỮ LIỆU RA VIEW
        // ==========================================================
        model.addAttribute("laptops", laptopPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", laptopPage.getTotalPages());
        
        // ĐỔ DỮ LIỆU ĐỘNG: Lấy từ DB đẩy ra thay vì gõ cứng ở HTML
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("brands", brandRepository.findAll()); 

        // Giữ lại các biến để hiển thị tick chọn trên màn hình
        model.addAttribute("keyword", keyword); 
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("selectedPriceRange", priceRange);
        model.addAttribute("selectedBrandId", brandId); // ĐÃ ĐỔI TÊN THÀNH selectedBrandId
        model.addAttribute("selectedRam", ram);
        model.addAttribute("selectedStorage", storage);
        model.addAttribute("selectedSort", sort);

        return "shop";
    }
}