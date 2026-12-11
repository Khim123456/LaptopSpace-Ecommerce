package com.laptopspace.repository;

import com.laptopspace.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    // Lấy tất cả đơn hàng, sắp xếp ngày tạo giảm dần (mới nhất lên trên)
    List<Order> findAllByOrderByOrderDateDesc();
    
    // Lấy toàn bộ đơn của user, sắp xếp mới nhất lên đầu
    List<Order> findByUserIdOrderByOrderDateDesc(Long userId);
    
    @Query("SELECT COUNT(o) FROM Order o JOIN o.orderDetails od WHERE o.user.id = :userId AND od.laptop.id = :laptopId AND UPPER(o.status) = 'HOÀN THÀNH'")
    long countPurchasedLaptop(@Param("userId") Long userId, @Param("laptopId") Long laptopId);

    // ======================================================
    // HÀM LỌC ĐƠN HÀNG CHO TRANG ADMIN (TÌM KIẾM, TRẠNG THÁI, NGÀY THÁNG)
    // ======================================================
    @Query("SELECT o FROM Order o WHERE " +
           "(:status IS NULL OR o.status = :status) AND " +
           "(:keyword IS NULL OR LOWER(o.customerName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR o.customerPhone LIKE CONCAT('%', :keyword, '%')) AND " +
           "(:startDate IS NULL OR o.orderDate >= :startDate) AND " +
           "(:endDate IS NULL OR o.orderDate <= :endDate)")
    Page<Order> filterOrdersForAdmin(@Param("keyword") String keyword,
                                     @Param("status") String status,
                                     @Param("startDate") LocalDateTime startDate,
                                     @Param("endDate") LocalDateTime endDate,
                                     Pageable pageable);
}