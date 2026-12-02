package utils;

import org.bson.Document;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;

/**
 * Conversões entre os tipos do Java e os tipos BSON armazenados nos documentos.
 * As datas são gravadas como BSON Date à meia-noite UTC.
 */
public class Documentos {

    public static int inteiro(Document d, String campo) {
        Object v = d.get(campo);
        return v == null ? 0 : ((Number) v).intValue();
    }

    public static Double decimal(Document d, String campo) {
        Object v = d.get(campo);
        return v == null ? null : ((Number) v).doubleValue();
    }

    public static LocalDate data(Document d, String campo) {
        Object v = d.get(campo);
        return v == null ? null : paraLocalDate((Date) v);
    }

    public static Date paraDate(LocalDate data) {
        return data == null ? null : Date.from(data.atStartOfDay(ZoneOffset.UTC).toInstant());
    }

    public static LocalDate paraLocalDate(Date data) {
        return data == null ? null : data.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
    }

    public static String vazioParaNulo(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto;
    }
}
