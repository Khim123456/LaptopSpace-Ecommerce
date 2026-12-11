package com.laptopspace.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.laptopspace.entity.Laptop;
import com.laptopspace.entity.LaptopImage;
import com.laptopspace.service.CategoryService;
import com.laptopspace.service.LaptopService;
import com.laptopspace.repository.LaptopRepository;
import com.laptopspace.repository.LaptopImageRepository;
import com.laptopspace.repository.BrandRepository; // ĐÃ THÊM

@Controller
@RequestMapping("/admin/laptops")
public class AdminLaptopController {

    @Autowired
    private LaptopService laptopService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private LaptopRepository laptopRepository;

    @Autowired
    private LaptopImageRepository laptopImageRepository;

    @Autowired
    private BrandRepository brandRepository; // ĐÃ THÊM

    // ==========================================================
    // HÀM HIỂN THỊ DANH SÁCH
    // ==========================================================
    @GetMapping
    public String listLaptops(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "brandId", required = false) Long brandId, // SỬA: Đổi sang brandId
            @RequestParam(value = "ram", required = false) String ram,
            @RequestParam(value = "storage", required = false) String storage,
            @RequestParam(value = "sort", defaultValue = "newest") String sort,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size, 
            Model model) {

        String processedKeyword = keyword;
        if (processedKeyword != null && !processedKeyword.trim().isEmpty()) {
            processedKeyword = processedKeyword.toLowerCase().trim();
            processedKeyword = processedKeyword.replace("mỏng nhẹ", "nhẹ");
            
            if (!processedKeyword.equals("laptop") && !processedKeyword.equals("lap")) {
                processedKeyword = processedKeyword.replace("laptop", "").replace("lap", "").trim();
            }
            processedKeyword = processedKeyword.replaceAll("\\s+", " ");
        }

        Sort sortObj = Sort.by("id").descending();
        if ("oldest".equals(sort)) {
            sortObj = Sort.by("id").ascending();
        } else if ("price_asc".equals(sort)) {
            sortObj = Sort.by("price").ascending();
        } else if ("price_desc".equals(sort)) {
            sortObj = Sort.by("price").descending();
        }

        Pageable pageable = PageRequest.of(page, size, sortObj);

        // ĐÃ SỬA: Chuyển tham số brandId vào
     // ĐÃ SỬA: Dùng hàm filterLaptopsForAdmin (Cho phép hiển thị máy hết hàng)
        Page<Laptop> laptopPage = laptopRepository.filterLaptopsForAdmin(processedKeyword, categoryId, null, null, brandId, ram, storage, pageable);

        model.addAttribute("laptops", laptopPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", laptopPage.getTotalPages());
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("brands", brandRepository.findAll()); // Truyền thêm mảng hãng ra View

        model.addAttribute("keyword", keyword); 
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("brandId", brandId); // Cập nhật tên biến
        model.addAttribute("ram", ram);
        model.addAttribute("storage", storage);
        model.addAttribute("sort", sort);

        return "admin/laptop/list"; 
    }

    // ==========================================================
    // CÁC HÀM THÊM, SỬA, XÓA
    // ==========================================================

    @GetMapping("/add")
    public String showAddForm(Model model) {
        model.addAttribute("laptop", new Laptop());
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("brands", brandRepository.findAll()); // ĐÃ THÊM: Truyền hãng ra Form
        return "admin/laptop/add";
    }

    @PostMapping("/save")
    public String saveLaptop(@ModelAttribute("laptop") Laptop laptop, 
                             @RequestParam("mainImage") MultipartFile mainImage,
                             @RequestParam("extraImages") MultipartFile[] extraImages) throws IOException {
        
        String uploadDir = "uploads/laptops/";
        java.nio.file.Path uploadPath = java.nio.file.Paths.get(uploadDir);
        
        if (!java.nio.file.Files.exists(uploadPath)) {
            java.nio.file.Files.createDirectories(uploadPath);
        }
        
        if (!mainImage.isEmpty()) {
            String fileName = System.currentTimeMillis() + "_" + mainImage.getOriginalFilename();
            java.nio.file.Path filePath = uploadPath.resolve(fileName);
            java.nio.file.Files.copy(mainImage.getInputStream(), filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            laptop.setImageUrl("/uploads/laptops/" + fileName);
        }

        if (extraImages != null && extraImages.length > 0) {
            for (MultipartFile file : extraImages) {
                if (!file.isEmpty()) {
                    String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
                    java.nio.file.Path filePath = uploadPath.resolve(fileName);
                    java.nio.file.Files.copy(file.getInputStream(), filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    
                    LaptopImage img = new LaptopImage();
                    img.setImageUrl("/uploads/laptops/" + fileName);
                    img.setLaptop(laptop);
                    laptop.getImages().add(img);
                }
            }
        }

        // ĐÃ THÊM: Tiêu diệt Brand "bóng ma" nếu Admin không chọn hãng
        if (laptop.getBrand() != null && laptop.getBrand().getId() == null) {
            laptop.setBrand(null);
        }

        laptopService.saveLaptop(laptop);
        return "redirect:/admin/laptops";
    }
    
    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable("id") Long id, Model model) {
        Laptop laptop = laptopService.getLaptopById(id);
        if (laptop != null) {
            model.addAttribute("laptop", laptop);
            model.addAttribute("categories", categoryService.getAllCategories()); 
            model.addAttribute("brands", brandRepository.findAll()); // ĐÃ THÊM: Truyền hãng ra Form sửa
            return "admin/laptop/edit"; 
        }
        return "redirect:/admin/laptops";
    }

    @PostMapping("/edit/{id}")
    public String updateLaptop(@PathVariable("id") Long id, 
                               @ModelAttribute("laptop") Laptop laptop,
                               @RequestParam(value = "mainImage", required = false) MultipartFile mainImage,
                               @RequestParam(value = "extraImages", required = false) MultipartFile[] extraImages,
                               @RequestParam(value = "removeImageIds", required = false) List<Long> removeImageIds) throws IOException {
        
        Laptop existingLaptop = laptopService.getLaptopById(id);
        if (existingLaptop != null) {
            laptop.setImageUrl(existingLaptop.getImageUrl());
            laptop.setImages(existingLaptop.getImages()); 
            laptop.setActive(existingLaptop.isActive());
        }

        if (removeImageIds != null && !removeImageIds.isEmpty()) {
            laptopImageRepository.deleteAllById(removeImageIds);
            laptop.getImages().removeIf(img -> removeImageIds.contains(img.getId()));
        }

        String uploadDir = "uploads/laptops/";
        java.nio.file.Path uploadPath = java.nio.file.Paths.get(uploadDir);
        if (!java.nio.file.Files.exists(uploadPath)) {
            java.nio.file.Files.createDirectories(uploadPath);
        }

        if (mainImage != null && !mainImage.isEmpty()) {
            String fileName = System.currentTimeMillis() + "_" + mainImage.getOriginalFilename();
            java.nio.file.Path filePath = uploadPath.resolve(fileName);
            java.nio.file.Files.copy(mainImage.getInputStream(), filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            laptop.setImageUrl("/uploads/laptops/" + fileName);
        }

        if (extraImages != null && extraImages.length > 0) {
            for (MultipartFile file : extraImages) {
                if (!file.isEmpty()) {
                    String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
                    java.nio.file.Path filePath = uploadPath.resolve(fileName);
                    java.nio.file.Files.copy(file.getInputStream(), filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    
                    LaptopImage img = new LaptopImage();
                    img.setImageUrl("/uploads/laptops/" + fileName);
                    img.setLaptop(laptop);
                    laptop.getImages().add(img);
                }
            }
        }

        laptop.setId(id);

        // ĐÃ THÊM: Tiêu diệt Brand "bóng ma" nếu Admin cố tình gỡ hãng lúc cập nhật
        if (laptop.getBrand() != null && laptop.getBrand().getId() == null) {
            laptop.setBrand(null);
        }

        laptopService.saveLaptop(laptop);
        return "redirect:/admin/laptops";
    }

    @GetMapping("/delete/{id}")
    public String deleteLaptop(@PathVariable("id") Long id) {
        Laptop laptop = laptopService.getLaptopById(id);
        if (laptop != null) {
            laptop.setActive(false);
            laptopService.saveLaptop(laptop);
        }
        return "redirect:/admin/laptops";
    }
}