package com.laptopspace.controller;

import com.laptopspace.entity.CartItem;
import com.laptopspace.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes; // ĐÃ THÊM IMPORT NÀY

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @GetMapping
    public String viewCart(Principal principal, Model model) {
        List<CartItem> cartItems = cartService.getCartItems(principal);
        double totalAmount = cartItems.stream()
            .mapToDouble(item -> (item.getLaptop().getDiscountPrice() != null ? 
                                  item.getLaptop().getDiscountPrice() : item.getLaptop().getPrice()) * item.getQuantity())
            .sum();

        model.addAttribute("cartItems", cartItems);
        model.addAttribute("totalAmount", totalAmount);
        return "cart"; 
    }

    // HÀM CŨ: Chạy kiểu nhảy trang (Redirect)
    @GetMapping("/add/{id}")
    public String addToCart(@PathVariable("id") Long laptopId, Principal principal, HttpServletRequest request) {
        cartService.addToCart(principal, laptopId, 1);
        
        // MẸO: Lấy link của trang hiện tại để đá về lại đúng chỗ đó (không bị văng ra /cart nữa)
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/cart");
    }

    // =========================================================================
    // HÀM MỚI BỔ SUNG: Chạy ngầm (AJAX) không load lại trang
    // =========================================================================
    @PostMapping("/add/api/{id}")
    @ResponseBody // Bắt buộc có để Spring Boot biết là trả về cục dữ liệu JSON chứ không phải giao diện HTML
    public ResponseEntity<?> addToCartAsync(@PathVariable("id") Long laptopId, Principal principal) {
        try {
            // 1. Lưu sản phẩm vào giỏ
            cartService.addToCart(principal, laptopId, 1);
            
            // 2. Tính lại tổng số lượng để trả về cho Frontend cập nhật lên cái chuông Header
            List<CartItem> cartItems = cartService.getCartItems(principal);
            int totalQuantity = cartItems.stream().mapToInt(CartItem::getQuantity).sum();
            
            // 3. Trả về kết quả thành công kèm con số
            return ResponseEntity.ok(Map.of("success", true, "cartCount", totalQuantity));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Đã xảy ra lỗi khi thêm vào giỏ."));
        }
    }

    // Hàm cho nút "Mua ngay" (Bypass giỏ hàng)
    @GetMapping("/buynow/{id}")
    public String buyNow(@PathVariable("id") Long laptopId) {
        // KHÔNG lưu vào giỏ hàng, mà đẩy thẳng ID sản phẩm sang trang thanh toán
        return "redirect:/checkout?buyNowId=" + laptopId; 
    }

    // =========================================================================
    // ĐÃ CẬP NHẬT: Hứng chuỗi thông báo lỗi khi cập nhật số lượng vượt kho
    // =========================================================================
    @PostMapping("/update")
    public String updateCart(@RequestParam("itemId") Long itemId, 
                             @RequestParam("quantity") int quantity, 
                             Principal principal,
                             RedirectAttributes redirectAttributes) { // ĐÃ THÊM THAM SỐ NÀY
        
        // Gọi hàm update trong Service và hứng kết quả trả về
        String errorMsg = cartService.updateQuantity(principal, itemId, quantity);
        
        // Nếu có thông báo lỗi (ví dụ: Vượt quá số lượng tồn kho), đẩy ra ngoài giao diện gánh
        if (errorMsg != null) {
            redirectAttributes.addFlashAttribute("errorMsg", errorMsg);
        }
        
        return "redirect:/cart";
    }

    @GetMapping("/remove/{itemId}")
    public String removeFromCart(@PathVariable("itemId") Long itemId, Principal principal) {
        cartService.removeCartItem(principal, itemId);
        return "redirect:/cart";
    }
    
 // =========================================================================
    // ĐÃ THÊM: Cổng API để XÓA TOÀN BỘ giỏ hàng
    // =========================================================================
    @GetMapping("/clear")
    public String clearEntireCart(Principal principal, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        cartService.clearCart(principal);
        redirectAttributes.addFlashAttribute("successMsg", "Đã xóa toàn bộ sản phẩm khỏi giỏ hàng!");
        return "redirect:/cart";
    }

    // =========================================================================
    // ĐÃ THÊM: Cổng API để DỌN DẸP SẢN PHẨM LỖI
    // =========================================================================
    @GetMapping("/cleanup")
    public String cleanupCartItems(Principal principal, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        cartService.cleanupCart(principal);
        redirectAttributes.addFlashAttribute("successMsg", "Đã dọn dẹp các sản phẩm hết hàng và ngừng kinh doanh!");
        return "redirect:/cart";
    }
}