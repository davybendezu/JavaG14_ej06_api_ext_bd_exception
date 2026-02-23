package com.demo.sunat.service;

import com.demo.sunat.clients.DecoletaRucFeignClient;
import com.demo.sunat.dto.CompanyResponse;
import com.demo.sunat.dto.ConsultaResponse;
import com.demo.sunat.dto.SunatRucResponse;
import com.demo.sunat.model.Company;
import com.demo.sunat.model.Consulta;
import com.demo.sunat.enums.CondicionDomicilio;
import com.demo.sunat.enums.EstadoContribuyente;
import com.demo.sunat.enums.ResultadoConsulta;
import com.demo.sunat.exception.ProviderException;
import com.demo.sunat.exception.RucInvalidoException;
import com.demo.sunat.mapper.CompanyMapper;
import com.demo.sunat.mapper.ConsultaMapper;
import com.demo.sunat.repository.CompanyRepository;
import com.demo.sunat.repository.ConsultaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SunatService {

    private final DecoletaRucFeignClient feignClient;
    private final CompanyRepository companyRepository;
    private final ConsultaRepository consultaRepository;
    private final CompanyMapper companyMapper;
    private final ConsultaMapper consultaMapper;
    private final AuditoriaService auditoriaService;

    @Value("${decoleta.token}")
    private String token;

    public SunatService(DecoletaRucFeignClient feignClient,
                        CompanyRepository companyRepository,
                        ConsultaRepository consultaRepository,
                        CompanyMapper companyMapper,
                        ConsultaMapper consultaMapper,
                        AuditoriaService auditoriaService) {
        this.feignClient = feignClient;
        this.companyRepository = companyRepository;
        this.consultaRepository = consultaRepository;
        this.companyMapper = companyMapper;
        this.consultaMapper = consultaMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional
    public CompanyResponse consultarYGuardar(String ruc) {
        Optional<Company> existente = companyRepository.findByRuc(ruc);
        if (existente.isPresent()) {
            Company company = existente.get();
            List<Consulta> historial = consultaRepository.findByRucConsultadoOrderByCreatedAtDesc(ruc);
            boolean enCache = historial.stream()
                    .filter(c -> c.getResultado() == ResultadoConsulta.SUCCESS)
                    .findFirst()
                    .map(c -> c.getCreatedAt().isAfter(LocalDateTime.now().minusMinutes(10)))
                    .orElse(false);

            if (enCache) {
                Consulta consultaCache = new Consulta();
                consultaCache.setRucConsultado(ruc);
                consultaCache.setResultado(ResultadoConsulta.SUCCESS);
                consultaCache.setProviderStatusCode(200);
                consultaCache.setMensajeError("cache");
                consultaCache.setCompany(company);
                consultaRepository.save(consultaCache);
                return companyMapper.toResponse(company);
            }
        }

        try {
            if (!ruc.matches("\\d{11}")) {
                throw new RucInvalidoException("RUC debe tener exactamente 11 dígitos", 400);
            }

            String auth = "Bearer " + token;
            SunatRucResponse dto = feignClient.consultarRuc(ruc, auth);

            Company company = existente
                    .map(c -> {
                        c.setRazonSocial(dto.razon_social());
                        c.setEstado(EstadoContribuyente.fromString(dto.estado()));
                        c.setCondicion(CondicionDomicilio.fromString(dto.condicion()));
                        c.setDireccion(dto.direccion());
                        c.setUbigeo(dto.ubigeo());
                        c.setDepartamento(dto.departamento());
                        c.setProvincia(dto.provincia());
                        c.setDistrito(dto.distrito());
                        c.setEsAgenteRetencion(dto.es_agente_retencion() != null ? dto.es_agente_retencion() : false);
                        c.setEsBuenContribuyente(dto.es_buen_contribuyente() != null ? dto.es_buen_contribuyente() : false);
                        return c;
                    })
                    .orElseGet(() -> companyMapper.toEntity(dto));

            company = companyRepository.save(company);

            Consulta consulta = new Consulta();
            consulta.setRucConsultado(ruc);
            consulta.setResultado(ResultadoConsulta.SUCCESS);
            consulta.setProviderStatusCode(200);
            consulta.setCompany(company);
            consultaRepository.save(consulta);

            return companyMapper.toResponse(company);

        } catch (ProviderException ex) {
            auditoriaService.registrarError(ruc, ex.getMessage(), ex.getStatusCode());
            throw ex;
        } catch (RucInvalidoException ex) {
            auditoriaService.registrarError(ruc, ex.getMessage(), ex.getStatusCode());
            throw ex;
        }
    }

    public List<ConsultaResponse> obtenerHistorial(String ruc) {
        return consultaRepository.findByRucConsultadoOrderByCreatedAtDesc(ruc)
                .stream()
                .map(consultaMapper::toResponse)
                .collect(Collectors.toList());
    }
}
