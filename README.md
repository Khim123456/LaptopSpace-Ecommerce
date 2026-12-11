# LaptopSpace — E-Commerce Web Application

A full-stack laptop e-commerce web application built with Java Spring Boot, Spring Security, MySQL, and Thymeleaf, supporting customer shopping workflows, side-by-side laptop comparison, QR payment checkout, and an admin management dashboard.

## Tech Stack

- **Backend:** Java, Spring Boot, Spring MVC, Spring Security, Spring Data JPA (Hibernate)
- **Frontend:** Thymeleaf, HTML5, CSS3, JavaScript
- **Database:** MySQL
- **Build Tool:** Maven (`mvnw`)

## Features

### Customer Storefront
- **Catalog & Filtering:** Browse laptops by brand, category, and promotions (`ShopController`, `FrontendLaptopController`), view detailed specs and product galleries (`ProductController`).
- **Laptop Comparison:** Compare hardware specifications of multiple laptops side-by-side (`CompareController`).
- **Shopping Cart & Checkout:** Session/user cart management (`CartController`), order placement (`CheckoutController`), and QR payment flow (`PaymentController`).
- **Account & Orders:** Registration, login, forgot-password recovery (`AuthController`, `ForgotPasswordController`), profile updates, order history tracking (`UserOrderController`), and product reviews (`ReviewController`).

### Admin Dashboard
- **Catalog Management:** CRUD operations for laptops, product images, brands, categories, and promotions (`AdminLaptopController`, `AdminCategoryController`, `AdminPromotionController`).
- **Order & User Management:** View dashboard metrics, inspect/update order statuses, and manage customer accounts (`AdminDashboardController`, `AdminOrderController`, `AdminUserController`).

## Project Structure

    src/main/java/com/laptopspace/
    ├── config/         # SecurityConfig, WebConfig, GlobalControllerAdvice, DatabaseSeeder
    ├── controller/     # Storefront & Admin MVC controllers (Auth, Shop, Compare, Cart, Checkout, Admin*)
    ├── dto/            # Data transfer objects (CartItem)
    ├── entity/         # JPA entities (User, Laptop, LaptopImage, Brand, Category, Cart, Order, Review)
    ├── repository/     # Spring Data JPA repositories
    └── service/        # Business logic & CustomUserDetailService

    src/main/resources/
    ├── templates/      # Thymeleaf views (storefront, user account, admin dashboard, fragments)
    ├── static/         # CSS, JS, and laptop product images
    └── application.properties

## Setup & Run

1. **Clone the repository**

    git clone https://github.com/Khim123456/LaptopSpace-Ecommerce.git
    cd LaptopSpace-Ecommerce

2. **Configure MySQL**
   - Create an empty MySQL database (e.g., `laptopspace`).
   - Update `src/main/resources/application.properties` with your local MySQL username and password.

3. **Run the application**

    ./mvnw spring-boot:run

   - Open `http://localhost:8080` in your browser (`DatabaseSeeder` initializes sample data on startup).