package com.turf_management.turf_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.turf_management.turf_service.entity.Turf;

public interface TurfRepository
       extends JpaRepository<Turf, Long> {
}