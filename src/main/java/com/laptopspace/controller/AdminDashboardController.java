package com.laptopspace.controller;

import com.laptopspace.entity.Laptop;
import com.laptopspace.entity.Order;
import com.laptopspace.repository.LaptopRepository;
import com.laptopspace.repository.OrderRepository;
import com.laptopspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class AdminDashboardController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LaptopRepository laptopRepository;

    // Map thẳng vào /admin để lúc vừa đăng nhập xong nó đập ngay vào mắt
    @GetMapping("/admin")
    public String dashboard(Model model) {
        
        List<Order> allOrders = orderRepository.findAll();

        // 1. Tính tổng doanh thu (Chỉ cộng tiền của những đơn "Hoàn thành")
        double totalRevenue = allOrders.stream()
                .filter(o -> "Hoàn thành".equalsIgnoreCase(o.getStatus()) || "HOÀN THÀNH".equalsIgnoreCase(o.getStatus()))
                .mapToDouble(Order::getTotalAmount)
                .sum();

        // 2. Tổng số đơn hàng trong hệ thống
        long totalOrders = allOrders.size();

        // 3. Tổng số khách hàng (Trừ đi 1 tài khoản Admin chính)
        long totalUsers = userRepository.count() > 0 ? userRepository.count() - 1 : 0;

        // 4. Tổng số sản phẩm đang bán
        long totalLaptops = laptopRepository.count();

        // 5. Lấy 5 đơn hàng gần nhất để hiện ra bảng thao tác nhanh
        List<Order> recentOrders = orderRepository.findAllByOrderByOrderDateDesc();
        if (recentOrders.size() > 5) {
            recentOrders = recentOrders.subList(0, 5);
        }

     // =====================================================================
        // TÍNH DOANH THU 12 THÁNG CỦA NĂM HIỆN TẠI (TỰ ĐỘNG THEO THỜI GIAN THỰC)
        // =====================================================================
        // Lấy năm hiện tại từ hệ thống (VD: 2026, sang năm tự nhảy 2027)
        int currentYear = java.time.LocalDate.now().getYear();

        // Tạo mảng 12 phần tử tương ứng với Tháng 1 -> Tháng 12
        List<Double> monthlyRevenue = new ArrayList<>(Arrays.asList(
                0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0
        ));

        for (Order o : allOrders) {
            if (("Hoàn thành".equalsIgnoreCase(o.getStatus()) || "HOÀN THÀNH".equalsIgnoreCase(o.getStatus())) 
                    && o.getOrderDate() != null) {
                
                int year = o.getOrderDate().getYear();
                int month = o.getOrderDate().getMonthValue();
                
                // Cứ đơn hàng nào thuộc NĂM HIỆN TẠI thì cộng tiền vào mảng
                if (year == currentYear) {
                    double currentMonthRev = monthlyRevenue.get(month - 1);
                    monthlyRevenue.set(month - 1, currentMonthRev + o.getTotalAmount());
                }
            }
        }
        
     // ... (Code tính doanh thu tháng của ông giữ nguyên ở trên) ...

        // =====================================================================
        // TÍNH NĂNG MỚI: TÌM TOP 5 LAPTOP BÁN CHẠY NHẤT
        // =====================================================================
        Map<Laptop, Integer> laptopSales = new HashMap<>();
        
        for (Order o : allOrders) {
            // Chỉ tính những đơn đã giao thành công
            if ("Hoàn thành".equalsIgnoreCase(o.getStatus()) || "HOÀN THÀNH".equalsIgnoreCase(o.getStatus())) {
                // Quét từng sản phẩm trong đơn hàng
                for (com.laptopspace.entity.OrderDetail detail : o.getOrderDetails()) {
                    Laptop laptop = detail.getLaptop();
                    int qty = detail.getQuantity();
                    
                    // Cộng dồn số lượng bán
                    laptopSales.put(laptop, laptopSales.getOrDefault(laptop, 0) + qty);
                }
            }
        }

        // Sắp xếp Map theo số lượng giảm dần và lấy 5 sản phẩm đứng đầu
        List<Map.Entry<Laptop, Integer>> topSellingLaptops = laptopSales.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(5)
                .collect(java.util.stream.Collectors.toList());

        // Đẩy danh sách Top 5 ra HTML
        model.addAttribute("topSellingLaptops", topSellingLaptops);
        // Đẩy hết sang giao diện
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalLaptops", totalLaptops);
        model.addAttribute("recentOrders", recentOrders);
        
        // Đẩy thêm mảng doanh thu và cái biến NĂM HIỆN TẠI ra giao diện
        model.addAttribute("monthlyRevenue", monthlyRevenue);
        model.addAttribute("currentYear", currentYear);

 

        // Đẩy hết sang giao diện
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalLaptops", totalLaptops);
        model.addAttribute("recentOrders", recentOrders);
        
        // Đẩy mảng doanh thu theo tháng ra HTML cho biểu đồ Chart.js hút dữ liệu
        model.addAttribute("monthlyRevenue", monthlyRevenue);

        return "admin/dashboard"; // Trỏ tới file dashboard.html
    }
}