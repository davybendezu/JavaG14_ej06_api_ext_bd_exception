package com.demo.sunat.service;

import com.demo.sunat.enums.ResultadoConsulta;
import com.demo.sunat.model.ConsultaAuditoria;
import com.demo.sunat.repository.ConsultaAuditoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditoriaService {

    private final ConsultaAuditoriaRepository auditoriaRepository;

    public AuditoriaService(ConsultaAuditoriaRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarError(String ruc, String mensajeError, Integer providerStatusCode) {
        ConsultaAuditoria auditoria = new ConsultaAuditoria();
        auditoria.setRucConsultado(ruc);
        auditoria.setResultado(ResultadoConsulta.ERROR);
        auditoria.setMensajeError(mensajeError);
        auditoria.setProviderStatusCode(providerStatusCode);
        auditoriaRepository.save(auditoria);
    }
}
