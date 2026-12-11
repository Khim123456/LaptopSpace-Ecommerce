package com.laptopspace.controller;

import com.laptopspace.entity.Order;
import com.laptopspace.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/admin/orders")
public class AdminOrderController {

    @Autowired
    private OrderRepository orderRepository;

    // ==========================================================
    // 1. Hiển thị danh sách đơn hàng (NÂNG CẤP BỘ LỌC VÀ PHÂN TRANG)
    // ==========================================================
    @GetMapping
    public String listOrders(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate,
            @RequestParam(value = "sort", defaultValue = "newest") String sort,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            Model model) {

        // Xử lý rác khoảng trắng từ khóa
        String processedKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        String processedStatus = (status != null && !status.trim().isEmpty()) ? status.trim() : null;

        // Ép kiểu Ngày tháng từ String sang LocalDateTime
        LocalDateTime start = null;
        LocalDateTime end = null;
        try {
            if (startDate != null && !startDate.isEmpty()) {
                start = LocalDate.parse(startDate).atStartOfDay(); // Lấy từ 00:00:00
            }
            if (endDate != null && !endDate.isEmpty()) {
                end = LocalDate.parse(endDate).atTime(23, 59, 59); // Lấy đến 23:59:59
            }
        } catch (Exception e) {
            System.out.println("Lỗi parse ngày tháng: " + e.getMessage());
        }

        // Xử lý logic sắp xếp
        Sort sortObj = Sort.by("id").descending(); // Mặc định là Mới nhất
        if ("oldest".equals(sort)) {
            sortObj = Sort.by("id").ascending(); // Cũ nhất
        }

        Pageable pageable = PageRequest.of(page, size, sortObj);

        // Gọi hàm lọc (Hàm này ông phải viết thêm trong OrderRepository nhé)
        Page<Order> orderPage = orderRepository.filterOrdersForAdmin(processedKeyword, processedStatus, start, end, pageable);

        // Trả dữ liệu ra HTML
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", orderPage.getTotalPages());

        // Giữ lại trạng thái trên thanh công cụ lọc
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("sort", sort);

        return "admin/order/list";
    }

    // ==========================================================
    // 2. Cập nhật trạng thái đơn hàng (GIỮ NGUYÊN)
    // ==========================================================
    @PostMapping("/update-status/{id}")
    public String updateOrderStatus(@PathVariable("id") Long id, @RequestParam("status") String status) {
        Order order = orderRepository.findById(id).orElse(null);
        
        if (order != null) {
            // Chặn đứng: Đơn đã hủy hoặc đã hoàn thành thì cấm đổi trạng thái
            if ("Đã hủy".equalsIgnoreCase(order.getStatus()) || "Hoàn thành".equalsIgnoreCase(order.getStatus())) {
                return "redirect:/admin/orders?error=locked";
            }
            
            // Cập nhật trạng thái mới
            order.setStatus(status);
            orderRepository.save(order);
        }
        
        return "redirect:/admin/orders";
    }
    
    // ==========================================================
    // 3. Xem chi tiết một đơn hàng (GIỮ NGUYÊN)
    // ==========================================================
    @GetMapping("/{id}")
    public String viewOrderDetail(@PathVariable("id") Long id, Model model) {
        Order order = orderRepository.findById(id).orElse(null);
        
        if (order == null) {
            return "redirect:/admin/orders";
        }
        
        model.addAttribute("order", order);
        return "admin/order/detail"; 
    }
}