package com.laptopspace.controller;

import com.laptopspace.entity.CartItem;
import com.laptopspace.entity.Laptop;
import com.laptopspace.entity.Order;
import com.laptopspace.entity.OrderDetail;
import com.laptopspace.entity.User;
import com.laptopspace.repository.LaptopRepository;
import com.laptopspace.repository.OrderRepository;
import com.laptopspace.repository.UserRepository;
import com.laptopspace.service.CartService;
import jakarta.servlet.http.HttpSession; 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Controller
public class CheckoutController {

    @Autowired private CartService cartService;
    @Autowired private OrderRepository orderRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private LaptopRepository laptopRepository;

    @GetMapping("/checkout")
    public String showCheckoutPage(@RequestParam(value = "buyNowId", required = false) Long buyNowId, 
                                   @RequestParam(value = "selectedIds", required = false) List<Long> selectedIds,
                                   Model model, Principal principal,
                                   RedirectAttributes redirectAttributes) { 
        
        List<CartItem> checkoutItems = new ArrayList<>();

        // Kịch bản Mua Ngay
        if (buyNowId != null) {
            Laptop laptop = laptopRepository.findById(buyNowId).orElse(null);
            if (laptop != null && laptop.isActive() && laptop.getStockQuantity() > 0) {
                CartItem item = new CartItem();
                item.setLaptop(laptop);
                item.setQuantity(1);
                checkoutItems.add(item);
                model.addAttribute("buyNowId", buyNowId); 
            } else {
                redirectAttributes.addFlashAttribute("errorMsg", "Sản phẩm này hiện đã hết hàng hoặc ngừng kinh doanh.");
                return "redirect:/cart"; 
            }
        } 
        // Kịch bản Mua từ Giỏ Hàng
        else if (selectedIds != null && !selectedIds.isEmpty()) {
            checkoutItems = cartService.getCartItems(principal).stream()
                    .filter(item -> selectedIds.contains(item.getId()))
                    .toList();
            model.addAttribute("selectedIds", selectedIds);
        } else {
            checkoutItems = cartService.getCartItems(principal);
        }

        if (checkoutItems.isEmpty()) {
            return "redirect:/cart";
        }

        // ========================================================
        // ĐÃ THÊM: CHỐT CHẶN AN NINH KIỂM TRA SẢN PHẨM LỖI
        // ========================================================
        for (CartItem item : checkoutItems) {
            Laptop lap = item.getLaptop();
            if (lap == null || !lap.isActive() || lap.getStockQuantity() <= 0) {
                redirectAttributes.addFlashAttribute("errorMsg", "Phát hiện sản phẩm ngừng kinh doanh hoặc hết hàng trong danh sách thanh toán. Vui lòng kiểm tra lại giỏ hàng.");
                return "redirect:/cart";
            }
            if (item.getQuantity() > lap.getStockQuantity()) {
                redirectAttributes.addFlashAttribute("errorMsg", "Sản phẩm " + lap.getName() + " chỉ còn " + lap.getStockQuantity() + " máy trong kho. Vui lòng giảm số lượng.");
                return "redirect:/cart";
            }
        }

        Order order = new Order();
        order.setPaymentMethod("COD"); 
        
        if (principal != null) {
            User user = userRepository.findByUsernameOrEmailOrPhone(principal.getName());
            if (user != null) {
                order.setCustomerName(user.getFullName());
                order.setCustomerPhone(user.getPhone());
                order.setShippingAddress(user.getAddress());
            }
        }

        double totalAmount = checkoutItems.stream()
            .mapToDouble(item -> (item.getLaptop().getDiscountPrice() != null ? 
                                  item.getLaptop().getDiscountPrice() : item.getLaptop().getPrice()) * item.getQuantity())
            .sum();

        model.addAttribute("order", order);
        model.addAttribute("cartItems", checkoutItems);
        model.addAttribute("totalAmount", totalAmount);
        
        return "checkout"; 
    }

    @PostMapping("/checkout")
    public String processOrder(@RequestParam(value = "buyNowId", required = false) Long buyNowId,
                               @RequestParam(value = "selectedIds", required = false) List<Long> selectedIds, 
                               @ModelAttribute("order") Order order, Principal principal,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) { 
        
        List<CartItem> checkoutItems = new ArrayList<>();

        if (buyNowId != null) {
            Laptop laptop = laptopRepository.findById(buyNowId).orElse(null);
            if (laptop != null && laptop.isActive() && laptop.getStockQuantity() > 0) {
                CartItem item = new CartItem();
                item.setLaptop(laptop);
                item.setQuantity(1);
                checkoutItems.add(item);
            }
        } else if (selectedIds != null && !selectedIds.isEmpty()) {
            checkoutItems = cartService.getCartItems(principal).stream()
                    .filter(item -> selectedIds.contains(item.getId()))
                    .toList();
        } else {
            checkoutItems = cartService.getCartItems(principal);
        }

        if (checkoutItems.isEmpty()) return "redirect:/cart";

        // ========================================================
        // ĐÃ THÊM: CHỐT CHẶN CUỐI CÙNG TRƯỚC KHI TRỪ KHO
        // ========================================================
        for (CartItem item : checkoutItems) {
            Laptop lap = item.getLaptop();
            if (lap == null || !lap.isActive() || lap.getStockQuantity() <= 0) {
                redirectAttributes.addFlashAttribute("errorMsg", "Giao dịch thất bại! Sản phẩm " + lap.getName() + " vừa mới hết hàng.");
                return "redirect:/cart";
            }
            if (item.getQuantity() > lap.getStockQuantity()) {
                redirectAttributes.addFlashAttribute("errorMsg", "Giao dịch thất bại! Sản phẩm " + lap.getName() + " không đủ số lượng trong kho.");
                return "redirect:/cart";
            }
        }

        order.setOrderDate(LocalDateTime.now());
        order.setStatus("CHỜ XÁC NHẬN");
        order.setPaymentStatus("CHƯA THANH TOÁN");
        
        if (principal != null) {
            order.setUser(userRepository.findByUsernameOrEmailOrPhone(principal.getName()));
        }

        double totalAmount = 0;
        for (CartItem item : checkoutItems) {
            OrderDetail detail = new OrderDetail();
            detail.setOrder(order);
            detail.setLaptop(item.getLaptop());
            detail.setQuantity(item.getQuantity());
            
            double finalPrice = (item.getLaptop().getDiscountPrice() != null) ? 
                                item.getLaptop().getDiscountPrice() : item.getLaptop().getPrice();
            detail.setPrice(finalPrice);
            totalAmount += (finalPrice * item.getQuantity());
            
            order.getOrderDetails().add(detail);

            // Trừ số lượng kho an toàn
            Laptop laptop = item.getLaptop();
            laptop.setStockQuantity(Math.max(laptop.getStockQuantity() - item.getQuantity(), 0));
            laptopRepository.save(laptop);
        }

        order.setTotalAmount(totalAmount);
        orderRepository.save(order);

        if (principal == null) {
            List<Long> guestOrderIds = (List<Long>) session.getAttribute("guestOrderIds");
            if (guestOrderIds == null) {
                guestOrderIds = new ArrayList<>();
            }
            guestOrderIds.add(order.getId());
            session.setAttribute("guestOrderIds", guestOrderIds);
        }

        if (buyNowId == null) {
            if (selectedIds != null && !selectedIds.isEmpty()) {
                for (Long id : selectedIds) {
                    cartService.removeCartItem(principal, id);
                }
            } else {
                cartService.clearCart(principal);
            }
        }

        if ("ONLINE".equals(order.getPaymentMethod())) {
            return "redirect:/payment/qr/" + order.getId();
        }
        return "redirect:/payment/done";
    }
}