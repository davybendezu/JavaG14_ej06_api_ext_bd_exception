package com.demo.sunat.mapper;

import com.demo.sunat.dto.CompanyResponse;
import com.demo.sunat.dto.ConsultaResponse;
import com.demo.sunat.dto.SunatRucResponse;
import com.demo.sunat.model.Company;
import com.demo.sunat.enums.CondicionDomicilio;
import com.demo.sunat.enums.EstadoContribuyente;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class CompanyMapper {

    private final ConsultaMapper consultaMapper;

    public CompanyMapper(ConsultaMapper consultaMapper) {
        this.consultaMapper = consultaMapper;
    }

    public Company toEntity(SunatRucResponse dto) {
        Company company = new Company();
        company.setRuc(dto.numero_documento());
        company.setRazonSocial(dto.razon_social());
        company.setEstado(EstadoContribuyente.fromString(dto.estado()));
        company.setCondicion(CondicionDomicilio.fromString(dto.condicion()));
        company.setDireccion(dto.direccion());
        company.setUbigeo(dto.ubigeo());
        company.setDepartamento(dto.departamento());
        company.setProvincia(dto.provincia());
        company.setDistrito(dto.distrito());
        company.setEsAgenteRetencion(dto.es_agente_retencion() != null ? dto.es_agente_retencion() : false);
        company.setEsBuenContribuyente(dto.es_buen_contribuyente() != null ? dto.es_buen_contribuyente() : false);
        return company;
    }

    public CompanyResponse toResponse(Company company) {
        List<ConsultaResponse> consultas = company.getConsultas().stream()
                .map(consultaMapper::toResponse)
                .collect(Collectors.toList());

        return new CompanyResponse(
                company.getId(),
                company.getRuc(),
                company.getRazonSocial(),
                company.getEstado(),
                company.getCondicion(),
                company.getDireccion(),
                company.getUbigeo(),
                company.getDepartamento(),
                company.getProvincia(),
                company.getDistrito(),
                company.getEsAgenteRetencion(),
                company.getEsBuenContribuyente(),
                company.getCreatedAt(),
                consultas
        );
    }
}
