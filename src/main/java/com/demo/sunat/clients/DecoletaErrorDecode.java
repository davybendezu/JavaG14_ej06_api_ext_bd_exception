package com.demo.sunat.clients;

import com.demo.sunat.dto.ProviderErrorResponse;
import com.demo.sunat.exception.ProviderException;
import com.demo.sunat.exception.RucInvalidoException;
import feign.Response;
import feign.codec.ErrorDecoder;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class DecoletaErrorDecode implements ErrorDecoder {
    private final ObjectMapper objectMapper;
    private final ErrorDecoder defaulDecode = new Default();

    public DecoletaErrorDecode(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Exception decode(String s, Response response) {
        int status = response.status();
        try {
            if (response.body() != null){
                try( InputStream is = response.body().asInputStream() ){
                    byte[] bytes = is.readAllBytes();
                    String raw = new String(bytes, StandardCharsets.UTF_8);

                    ProviderErrorResponse error = objectMapper.readValue(raw, ProviderErrorResponse.class);

                    if(status == 422 && error.message() != null){
                        if (error.message().toLowerCase().contains("ruc")){
                            return new RucInvalidoException(error.message(), status);
                        }
                        return new ProviderException(error.message(), status);
                    }

                    if(status == 401){
                        return new ProviderException("Token invalido o expirado", status);
                    }
                    if(status >= 500){
                        return new ProviderException("Proveedor de SUNAT caido (5xx): " + error.message(), status);
                    }
                    return new ProviderException("Error proveedor: " + status + " mensaje: " + error.message(), status);
                }
            }
        } catch (Exception ignored) {
        }
        return defaulDecode.decode(s, response);
    }
}
