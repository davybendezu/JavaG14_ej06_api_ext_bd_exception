package com.demo.sunat.enums;

public enum EstadoContribuyente {
    ACTIVO, BAJA, SUSPENDIDO, DESCONOCIDO;

    public static EstadoContribuyente fromString(String value) {
        if (value == null) return DESCONOCIDO;
        try {
            return EstadoContribuyente.valueOf(value.toUpperCase().replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            return DESCONOCIDO;
        }
    }
}
