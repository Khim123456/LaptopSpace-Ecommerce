package com.laptopspace.controller;

import com.laptopspace.entity.Order;
import com.laptopspace.entity.User;
import com.laptopspace.repository.OrderRepository;
import com.laptopspace.repository.ReviewRepository;
import com.laptopspace.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/user/orders")
public class UserOrderController {
    
    @Autowired
    private ReviewRepository reviewRepository; 

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    // ==========================================================
    // 1. XEM DANH SÁCH LỊCH SỬ ĐƠN HÀNG (Cho cả User & Guest)
    // ==========================================================
    @GetMapping
    public String myOrders(Principal principal, HttpSession session, Model model) {
        List<Order> orders = new ArrayList<>();

        if (principal != null) {
            // TÀI KHOẢN ĐĂNG NHẬP
            User user = userRepository.findByUsernameOrEmailOrPhone(principal.getName());
            if (user != null) {
                orders = orderRepository.findByUserIdOrderByOrderDateDesc(user.getId());
            }
        } else {
            // KHÁCH VÃNG LAI
            List<Long> guestOrderIds = (List<Long>) session.getAttribute("guestOrderIds");
            if (guestOrderIds != null && !guestOrderIds.isEmpty()) {
                orders = orderRepository.findAllById(guestOrderIds);
                // Ép danh sách hiển thị đơn mới nhất lên đầu
                orders.sort((o1, o2) -> o2.getOrderDate().compareTo(o1.getOrderDate()));
            }
        }
        
        model.addAttribute("orders", orders);
        return "user/orders";
    }

    // ==========================================================
    // 2. XEM CHI TIẾT 1 ĐƠN HÀNG
    // ==========================================================
    @GetMapping("/{id}")
    public String orderDetail(@PathVariable("id") Long id, Principal principal, HttpSession session, Model model) {
        Order order = orderRepository.findById(id).orElse(null);
        if (order == null) return "redirect:/user/orders";

        List<Long> reviewedLaptopIds = new ArrayList<>();

        if (principal != null) {
            // BẢO MẬT USER: Check đúng chính chủ
            User user = userRepository.findByUsernameOrEmailOrPhone(principal.getName());
            if (order.getUser() == null || !order.getUser().getId().equals(user.getId())) {
                return "redirect:/user/orders";
            }
            // Kéo danh sách đã đánh giá
            reviewedLaptopIds = reviewRepository.findReviewedLaptopIdsByUserId(user.getId());
        } else {
            // BẢO MẬT GUEST: Check ID đơn có trong Session không
            List<Long> guestOrderIds = (List<Long>) session.getAttribute("guestOrderIds");
            if (guestOrderIds == null || !guestOrderIds.contains(id)) {
                return "redirect:/user/orders"; // Cấm soi đơn người khác
            }
        }
        
        model.addAttribute("reviewedLaptopIds", reviewedLaptopIds);
        model.addAttribute("order", order);
        
        return "user/order-detail";
    }

    // ==========================================================
    // 3. XỬ LÝ HỦY ĐƠN HÀNG
    // ==========================================================
    @PostMapping("/{id}/cancel")
    public String cancelOrder(@PathVariable("id") Long id, Principal principal, HttpSession session) {
        Order order = orderRepository.findById(id).orElse(null);
        boolean isOwner = false;
        
        if (order != null) {
            // Xác thực quyền sở hữu
            if (principal != null) {
                User user = userRepository.findByUsernameOrEmailOrPhone(principal.getName());
                if (order.getUser() != null && order.getUser().getId().equals(user.getId())) {
                    isOwner = true;
                }
            } else {
                List<Long> guestOrderIds = (List<Long>) session.getAttribute("guestOrderIds");
                if (guestOrderIds != null && guestOrderIds.contains(id)) {
                    isOwner = true;
                }
            }

            // Nếu đúng chủ và đơn đang "Chờ xác nhận" thì tiến hành Hủy
            if (isOwner && ("Chờ xác nhận".equalsIgnoreCase(order.getStatus()) || "CHỜ XÁC NHẬN".equalsIgnoreCase(order.getStatus()))) {
                order.setStatus("Đã hủy");
                orderRepository.save(order);
            }
        }
        
        return "redirect:/user/orders/" + id; 
    }
}