package com.laptopspace.repository;

import com.laptopspace.entity.Laptop;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LaptopRepository extends JpaRepository<Laptop, Long> {
    
    // ======================================================
    // 1. DÀNH CHO TRANG KHÁCH HÀNG (Chỉ hiện máy đang bán & Còn hàng)
    // ======================================================
    @Query("SELECT l FROM Laptop l WHERE LOWER(l.name) LIKE LOWER(CONCAT('%', :keyword, '%')) AND l.active = true AND l.stockQuantity > 0")
    List<Laptop> findByNameContainingIgnoreCase(@Param("keyword") String keyword);
    
    @Query("SELECT l FROM Laptop l WHERE l.category.id = :categoryId AND l.active = true AND l.stockQuantity > 0")
    List<Laptop> findByCategoryId(@Param("categoryId") Long categoryId);
    
    @Query("SELECT l FROM Laptop l WHERE l.modelGroup = :modelGroup AND l.active = true AND l.stockQuantity > 0")
    List<Laptop> findByModelGroup(@Param("modelGroup") String modelGroup);
    
    List<Laptop> findByActiveTrueAndStockQuantityGreaterThan(int quantity);
    
    // ĐÃ NÂNG CẤP: Dùng LEFT JOIN để máy không có hãng (Brand = null) vẫn hiển thị bình thường
    @Query("SELECT l FROM Laptop l " +
           "LEFT JOIN l.category c " +
           "LEFT JOIN l.brand b " +
           "WHERE " +
           "(:keyword IS NULL OR :keyword = '' " +
           "   OR LOWER(l.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(l.keyFeatures) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(l.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
           "(:categoryId IS NULL OR c.id = :categoryId) AND " +
           "(:minPrice IS NULL OR l.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR l.price <= :maxPrice) AND " +
           "(:brandId IS NULL OR b.id = :brandId) AND " +
           "(:ram IS NULL OR :ram = '' OR LOWER(l.ram) LIKE LOWER(CONCAT('%', :ram, '%'))) AND " +
           "(:storage IS NULL OR :storage = '' OR LOWER(l.storage) LIKE LOWER(CONCAT('%', :storage, '%'))) AND " +
           "l.active = true AND l.stockQuantity > 0")
     Page<Laptop> filterLaptops(@Param("keyword") String keyword,
                                @Param("categoryId") Long categoryId,
                                @Param("minPrice") Double minPrice,
                                @Param("maxPrice") Double maxPrice,
                                @Param("brandId") Long brandId,
                                @Param("ram") String ram,
                                @Param("storage") String storage,
                                Pageable pageable);

    // ======================================================
    // 2. DÀNH CHO TRANG ADMIN (Hiện tất cả, để Admin còn quản lý)
    // ======================================================
    
    List<Laptop> findAllByNameContainingIgnoreCase(String keyword);
    
    List<Laptop> findAllByCategoryId(Long categoryId);
    
    List<Laptop> findAllByNameContainingIgnoreCaseAndCategoryId(String keyword, Long categoryId);
    
 // 1. Máy mới nhất (Cứ 8 máy mới nhất là lấy)
    List<Laptop> findTop8ByActiveTrueAndStockQuantityGreaterThanOrderByIdDesc(int quantity);

    // 2. Máy đang Flash Sale (Lấy dư ra 20 máy rẻ nhất để lát nữa code Java lọc trùng)
    List<Laptop> findTop20ByDiscountPriceIsNotNullAndActiveTrueAndStockQuantityGreaterThanOrderByDiscountPriceAsc(int quantity);

    // 3. Máy theo danh mục
    List<Laptop> findTop8ByCategoryIdAndActiveTrueAndStockQuantityGreaterThanOrderByIdDesc(Long categoryId, int quantity);
    
 // Thêm 2 hàm này để kiểm tra xem có Laptop nào thuộc Danh mục hoặc Hãng không
    boolean existsByCategoryId(Long categoryId);
    boolean existsByBrandId(Long brandId);
 // 1. Chỉ kiểm tra các Laptop CHƯA BỊ XÓA (active = true)
    boolean existsByCategoryIdAndActiveTrue(Long categoryId);
    boolean existsByBrandIdAndActiveTrue(Long brandId);

    // 2. Lệnh gỡ liên kết cho những máy ĐÃ BỊ XÓA MỀM (để tránh lỗi Database khi xóa Danh mục)
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Query("UPDATE Laptop l SET l.category = NULL WHERE l.category.id = :categoryId")
    void nullifyCategoryReferences(Long categoryId);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Query("UPDATE Laptop l SET l.brand = NULL WHERE l.brand.id = :brandId")
    void nullifyBrandReferences(Long brandId);
    
 // ======================================================
    // 2. DÀNH CHO TRANG ADMIN (Hiện tất cả kho hàng, CHỈ ẨN máy bị xóa mềm)
    // ======================================================
    
    // ĐÃ THÊM: Hàm này y hệt hàm filterLaptops của khách hàng, nhưng BỎ ĐI điều kiện l.stockQuantity > 0
    @Query("SELECT l FROM Laptop l " +
           "LEFT JOIN l.category c " +
           "LEFT JOIN l.brand b " +
           "WHERE " +
           "(:keyword IS NULL OR :keyword = '' " +
           "   OR LOWER(l.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(l.keyFeatures) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(l.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
           "(:categoryId IS NULL OR c.id = :categoryId) AND " +
           "(:minPrice IS NULL OR l.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR l.price <= :maxPrice) AND " +
           "(:brandId IS NULL OR b.id = :brandId) AND " +
           "(:ram IS NULL OR :ram = '' OR LOWER(l.ram) LIKE LOWER(CONCAT('%', :ram, '%'))) AND " +
           "(:storage IS NULL OR :storage = '' OR LOWER(l.storage) LIKE LOWER(CONCAT('%', :storage, '%'))) AND " +
           "l.active = true") // CHỈ KIỂM TRA active=true, KHÔNG KIỂM TRA stockQuantity
     Page<Laptop> filterLaptopsForAdmin(@Param("keyword") String keyword,
                                        @Param("categoryId") Long categoryId,
                                        @Param("minPrice") Double minPrice,
                                        @Param("maxPrice") Double maxPrice,
                                        @Param("brandId") Long brandId,
                                        @Param("ram") String ram,
                                        @Param("storage") String storage,
                                        Pageable pageable);
}