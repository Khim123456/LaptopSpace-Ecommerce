package com.laptopspace.controller;

import com.laptopspace.entity.Brand;
import com.laptopspace.entity.Category;
import com.laptopspace.repository.BrandRepository;
import com.laptopspace.repository.CategoryRepository;
import com.laptopspace.repository.LaptopRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminCategoryController {
	
    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private LaptopRepository laptopRepository;

    @GetMapping("/admin/categories")
    public String listCategoriesAndBrands(Model model) {
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("brands", brandRepository.findAll());
        return "admin/category/list";
    }

    // =========================================================
    // CÁC HÀM XỬ LÝ DANH MỤC (CATEGORY)
    // =========================================================

    @PostMapping("/admin/categories/save")
    public String saveCategory(@RequestParam("name") String name, RedirectAttributes redirectAttributes) {
        Category category = new Category();
        category.setName(name);
        categoryRepository.save(category);
        redirectAttributes.addFlashAttribute("successMsg", "Đã thêm Danh mục mới thành công!");
        return "redirect:/admin/categories";
    }

    @GetMapping("/admin/categories/delete/{id}")
    public String deleteCategory(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        // BƯỚC 1: Kiểm tra xem còn Laptop nào ĐANG HIỂN THỊ (active=true) dùng danh mục này không
        if (laptopRepository.existsByCategoryIdAndActiveTrue(id)) {
            redirectAttributes.addFlashAttribute("errorMsg", "CẢNH BÁO: Không thể xóa! Vẫn còn Laptop đang hiển thị dùng Danh mục này. Vui lòng xóa hoặc chuyển danh mục các Laptop đó trước.");
            return "redirect:/admin/categories";
        }
        
        // BƯỚC 2: Gỡ liên kết danh mục của những Laptop đã bị xóa mềm (để tránh lỗi sập DB)
        laptopRepository.nullifyCategoryReferences(id);
        
        // BƯỚC 3: Xóa danh mục an toàn
        categoryRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMsg", "Đã xóa Danh mục thành công!");
        return "redirect:/admin/categories";
    }

    // =========================================================
    // CÁC HÀM XỬ LÝ THƯƠNG HIỆU (BRAND)
    // =========================================================

    @PostMapping("/admin/brands/save")
    public String saveBrand(@RequestParam("name") String name, RedirectAttributes redirectAttributes) {
        Brand brand = new Brand();
        brand.setName(name);
        brandRepository.save(brand);
        redirectAttributes.addFlashAttribute("successMsg", "Đã thêm Thương hiệu mới thành công!");
        return "redirect:/admin/categories";
    }

    @GetMapping("/admin/brands/delete/{id}")
    public String deleteBrand(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        // BƯỚC 1: Kiểm tra xem còn Laptop nào ĐANG HIỂN THỊ (active=true) dùng Hãng này không
        if (laptopRepository.existsByBrandIdAndActiveTrue(id)) {
            redirectAttributes.addFlashAttribute("errorMsg", "CẢNH BÁO: Không thể xóa! Vẫn còn Laptop đang hiển thị dùng Hãng này. Vui lòng xóa hoặc chuyển hãng các Laptop đó trước.");
            return "redirect:/admin/categories";
        }

        // BƯỚC 2: Gỡ liên kết hãng của những Laptop đã bị xóa mềm
        laptopRepository.nullifyBrandReferences(id);

        // BƯỚC 3: Xóa hãng an toàn
        brandRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMsg", "Đã xóa Thương hiệu thành công!");
        return "redirect:/admin/categories";
    }
}