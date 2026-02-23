package com.demo.sunat.controller;

import com.demo.sunat.dto.CompanyResponse;
import com.demo.sunat.dto.ConsultaResponse;
import com.demo.sunat.service.SunatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sunat")
public class SunatController {

    private final SunatService sunatService;

    public SunatController(SunatService sunatService) {
        this.sunatService = sunatService;
    }

    @GetMapping("/ruc/{ruc}")
    public CompanyResponse consultarRuc(@PathVariable String ruc) {
        return sunatService.consultarYGuardar(ruc);
    }

    @GetMapping("/ruc/{ruc}/consultas")
    public List<ConsultaResponse> historial(@PathVariable String ruc) {
        return sunatService.obtenerHistorial(ruc);
    }
}
