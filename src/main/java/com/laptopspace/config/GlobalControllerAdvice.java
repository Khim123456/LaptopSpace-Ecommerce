package com.laptopspace.config;

import com.laptopspace.entity.CartItem;
import com.laptopspace.entity.Order;
import com.laptopspace.entity.User;
import com.laptopspace.repository.OrderRepository;
import com.laptopspace.repository.UserRepository;
import com.laptopspace.service.CartService;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;
import java.util.Arrays;
import java.util.List;

@ControllerAdvice
public class GlobalControllerAdvice {

    @Autowired
    private CartService cartService;

    // Biến này sẽ tự động được inject vào mọi thẻ th:text="${cartCount}" trên Header
    @ModelAttribute("cartCount")
    public int getCartCount(Principal principal) {
        // Lấy danh sách item từ CartService (Thằng này giờ đã thông minh, tự biết check Session hay DB)
        List<CartItem> items = cartService.getCartItems(principal);
        
        // Trả về 0 nếu giỏ trống, ngược lại thì cộng dồn số lượng
        if (items == null || items.isEmpty()) {
            return 0;
        }
        return items.stream().mapToInt(CartItem::getQuantity).sum();
    }
    
    @Autowired
    private UserRepository userRepository;

    @ModelAttribute("userFullName")
    public String getUserFullName(Principal principal) {
        if (principal != null) {
            // Lấy user từ DB dựa vào email/username đang đăng nhập
            User user = userRepository.findByUsernameOrEmailOrPhone(principal.getName());
            if (user != null && user.getFullName() != null) {
                return user.getFullName(); // Trả về tên thật
            }
            return principal.getName(); // Backup: nếu không có tên thì trả về email
        }
        return null;
    }
    
    @Autowired
    private OrderRepository orderRepository; // Đảm bảo đã import OrderRepository

    @ModelAttribute("activeOrderCount")
    public int getActiveOrderCount(Principal principal, HttpSession session) {
        int count = 0;
        List<String> ignoredStatuses = Arrays.asList("Hoàn thành", "HOÀN THÀNH", "Đã hủy", "ĐÃ HỦY");

        if (principal != null) {
            // NẾU ĐÃ ĐĂNG NHẬP: Lấy hết đơn của User, lọc bằng Java cho lẹ (nếu muốn tối ưu thì viết Query trong Repository)
            User user = userRepository.findByUsernameOrEmailOrPhone(principal.getName());
            if (user != null) {
                List<Order> userOrders = orderRepository.findByUserIdOrderByOrderDateDesc(user.getId());
                for (Order o : userOrders) {
                    if (!ignoredStatuses.contains(o.getStatus())) count++;
                }
            }
        } else {
            // NẾU LÀ KHÁCH VÃNG LAI: Kiểm tra danh sách ID trong Session
            List<Long> guestOrderIds = (List<Long>) session.getAttribute("guestOrderIds");
            if (guestOrderIds != null && !guestOrderIds.isEmpty()) {
                List<Order> guestOrders = orderRepository.findAllById(guestOrderIds);
                for (Order o : guestOrders) {
                    if (!ignoredStatuses.contains(o.getStatus())) count++;
                }
            }
        }
        return count;
    }
}