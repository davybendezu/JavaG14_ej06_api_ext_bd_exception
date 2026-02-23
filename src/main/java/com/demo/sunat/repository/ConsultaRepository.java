package com.demo.sunat.repository;

import com.demo.sunat.model.Consulta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {
    List<Consulta> findByRucConsultadoOrderByCreatedAtDesc(String rucConsultado);
}
