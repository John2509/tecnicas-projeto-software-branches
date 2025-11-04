package com.pece.agencia.api.repository;

import com.pece.agencia.api.domain.ReservaVoo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ReservaVooRepository extends JpaRepository<ReservaVoo, UUID> {
}