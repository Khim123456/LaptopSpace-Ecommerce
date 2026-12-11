package com.laptopspace.service;

import com.laptopspace.entity.Cart;
import com.laptopspace.entity.CartItem;
import com.laptopspace.entity.Laptop;
import com.laptopspace.entity.User;
import com.laptopspace.repository.CartItemRepository;
import com.laptopspace.repository.CartRepository;
import com.laptopspace.repository.LaptopRepository;
import com.laptopspace.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Comparator; // ĐÃ THÊM THƯ VIỆN NÀY ĐỂ SẮP XẾP

@Service
public class CartService {

    @Autowired private CartRepository cartRepository;
    @Autowired private CartItemRepository cartItemRepository;
    @Autowired private LaptopRepository laptopRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private HttpSession session;

    private User getUser(Principal principal) {
        if (principal == null) return null;
        return userRepository.findByUsernameOrEmailOrPhone(principal.getName());
    }

    public Cart getCartByUser(User user) {
        Cart cart = cartRepository.findByUserId(user.getId());
        if (cart == null) {
            cart = new Cart();
            cart.setUser(user);
            cart = cartRepository.save(cart);
        }
        return cart;
    }

    // ==========================================
    // ĐÃ SỬA: Lấy toàn bộ sản phẩm VÀ SẮP XẾP THÔNG MINH
    // ==========================================
    public List<CartItem> getCartItems(Principal principal) {
        if (principal != null) {
            return getCartByUser(getUser(principal)).getItems().stream()
                    .sorted((item1, item2) -> {
                        // 1. Phân loại: Xem máy có đang bán & còn hàng không
                        boolean isItem1Available = item1.getLaptop().isActive() && item1.getLaptop().getStockQuantity() > 0;
                        boolean isItem2Available = item2.getLaptop().isActive() && item2.getLaptop().getStockQuantity() > 0;

                        // Nếu 1 cái còn hàng, 1 cái hết hàng -> Ưu tiên đẩy cái CÒN HÀNG lên trên
                        if (isItem1Available && !isItem2Available) return -1;
                        if (!isItem1Available && isItem2Available) return 1;

                        // 2. Nếu cùng còn hàng (hoặc cùng hết hàng) -> Máy nào THÊM MỚI NHẤT (ID to hơn) lên đầu
                        return item2.getId().compareTo(item1.getId());
                    })
                    .toList();
        } else {
            List<CartItem> items = new ArrayList<>();
            Map<Long, Integer> guestCart = (Map<Long, Integer>) session.getAttribute("guestCart");
            if (guestCart != null) {
                for (Map.Entry<Long, Integer> entry : guestCart.entrySet()) {
                    Laptop laptop = laptopRepository.findById(entry.getKey()).orElse(null);
                    if (laptop != null) { 
                        CartItem item = new CartItem();
                        item.setId(laptop.getId());
                        item.setLaptop(laptop);
                        item.setQuantity(entry.getValue());
                        items.add(item);
                    }
                }
                
                // Thuật toán sắp xếp y hệt cho Khách vãng lai
                items.sort((item1, item2) -> {
                    boolean isItem1Available = item1.getLaptop().isActive() && item1.getLaptop().getStockQuantity() > 0;
                    boolean isItem2Available = item2.getLaptop().isActive() && item2.getLaptop().getStockQuantity() > 0;
                    
                    if (isItem1Available && !isItem2Available) return -1;
                    if (!isItem1Available && isItem2Available) return 1;
                    
                    return item2.getId().compareTo(item1.getId());
                });
            }
            return items;
        }
    }

    // Thêm vào giỏ
    public void addToCart(Principal principal, Long laptopId, int quantity) {
        Laptop laptop = laptopRepository.findById(laptopId).orElse(null);
        if (laptop == null || !laptop.isActive() || laptop.getStockQuantity() <= 0) return;

        if (principal != null) {
            Cart cart = getCartByUser(getUser(principal));
            Optional<CartItem> existingItem = cart.getItems().stream()
                    .filter(item -> item.getLaptop().getId().equals(laptopId)).findFirst();

            if (existingItem.isPresent()) {
                CartItem item = existingItem.get();
                item.setQuantity(Math.min(item.getQuantity() + quantity, laptop.getStockQuantity()));
                cartItemRepository.save(item);
            } else {
                CartItem newItem = new CartItem();
                newItem.setCart(cart);
                newItem.setLaptop(laptop);
                newItem.setQuantity(Math.min(quantity, laptop.getStockQuantity()));
                cartItemRepository.save(newItem);
            }
        } else {
            Map<Long, Integer> guestCart = (Map<Long, Integer>) session.getAttribute("guestCart");
            if (guestCart == null) guestCart = new HashMap<>();
            
            int currentQty = guestCart.getOrDefault(laptopId, 0);
            guestCart.put(laptopId, Math.min(currentQty + quantity, laptop.getStockQuantity()));
            session.setAttribute("guestCart", guestCart);
        }
    }

    // Cập nhật số lượng và ném lỗi nếu quá tay
    public String updateQuantity(Principal principal, Long itemId, int quantity) {
        if (principal != null) {
            CartItem item = cartItemRepository.findById(itemId).orElse(null);
            if (item != null && item.getCart().getUser().getId().equals(getUser(principal).getId())) {
                
                if (!item.getLaptop().isActive() || item.getLaptop().getStockQuantity() <= 0) {
                    return "Sản phẩm này hiện không thể điều chỉnh số lượng.";
                }

                if (quantity <= 0) {
                    removeCartItem(principal, itemId); 
                    return null;
                } else {
                    int maxStock = item.getLaptop().getStockQuantity();
                    if (quantity > maxStock) {
                        item.setQuantity(maxStock);
                        cartItemRepository.save(item);
                        return "Số lượng vượt quá giới hạn. Chỉ còn " + maxStock + " sản phẩm trong kho!";
                    } else {
                        item.setQuantity(quantity);
                        cartItemRepository.save(item);
                        return null; 
                    }
                }
            }
        } else {
            Map<Long, Integer> guestCart = (Map<Long, Integer>) session.getAttribute("guestCart");
            if (guestCart != null) {
                Laptop laptop = laptopRepository.findById(itemId).orElse(null);
                if (laptop != null) {
                    if (!laptop.isActive() || laptop.getStockQuantity() <= 0) return "Sản phẩm lỗi.";

                    if (quantity <= 0) {
                        guestCart.remove(itemId);
                        session.setAttribute("guestCart", guestCart);
                        return null;
                    } else {
                        int maxStock = laptop.getStockQuantity();
                        if (quantity > maxStock) {
                            guestCart.put(itemId, maxStock);
                            session.setAttribute("guestCart", guestCart);
                            return "Chỉ còn " + maxStock + " sản phẩm trong kho!";
                        } else {
                            guestCart.put(itemId, quantity);
                            session.setAttribute("guestCart", guestCart);
                            return null;
                        }
                    }
                }
            }
        }
        return null;
    }

    public void removeCartItem(Principal principal, Long itemId) {
        if (principal != null) {
            Cart cart = getCartByUser(getUser(principal));
            CartItem itemToRemove = cart.getItems().stream()
                    .filter(item -> item.getId().equals(itemId))
                    .findFirst()
                    .orElse(null);
                    
            if (itemToRemove != null) {
                cart.getItems().remove(itemToRemove);
                cartItemRepository.delete(itemToRemove);
                cartRepository.save(cart); 
            }
        } else {
            Map<Long, Integer> guestCart = (Map<Long, Integer>) session.getAttribute("guestCart");
            if (guestCart != null) {
                guestCart.remove(itemId);
                session.setAttribute("guestCart", guestCart);
            }
        }
    }

    public void clearCart(Principal principal) {
        if (principal != null) {
            Cart cart = getCartByUser(getUser(principal));
            cartItemRepository.deleteAll(cart.getItems());
            cart.getItems().clear();
            cartRepository.save(cart);
        } else {
            session.removeAttribute("guestCart");
        }
    }
    
 // ==========================================
    // ĐÃ THÊM: Dọn dẹp chỉ các sản phẩm lỗi / hết hàng
    // ==========================================
    public void cleanupCart(Principal principal) {
        if (principal != null) {
            Cart cart = getCartByUser(getUser(principal));
            
            // Tìm ra danh sách các máy vi phạm (bị khóa hoặc hết hàng)
            List<CartItem> itemsToRemove = cart.getItems().stream()
                    .filter(item -> !item.getLaptop().isActive() || item.getLaptop().getStockQuantity() <= 0)
                    .toList();
                    
            if (!itemsToRemove.isEmpty()) {
                // Xóa khỏi danh sách giỏ
                cart.getItems().removeAll(itemsToRemove);
                // Xóa thực tế dưới Database
                cartItemRepository.deleteAll(itemsToRemove);
                cartRepository.save(cart);
            }
        } else {
            Map<Long, Integer> guestCart = (Map<Long, Integer>) session.getAttribute("guestCart");
            if (guestCart != null) {
                // Quét từng ID, check database xem nó có bị lỗi không, nếu lỗi thì xóa luôn
                guestCart.entrySet().removeIf(entry -> {
                    Laptop laptop = laptopRepository.findById(entry.getKey()).orElse(null);
                    return laptop == null || !laptop.isActive() || laptop.getStockQuantity() <= 0;
                });
                session.setAttribute("guestCart", guestCart);
            }
        }
    }
}