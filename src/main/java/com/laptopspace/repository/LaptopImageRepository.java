package com.laptopspace.repository;

import com.laptopspace.entity.LaptopImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LaptopImageRepository extends JpaRepository<LaptopImage, Long> {
}