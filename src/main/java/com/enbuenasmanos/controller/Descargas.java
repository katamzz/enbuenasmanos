package com.enbuenasmanos.controller;

import com.enbuenasmanos.model.Documento;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.nio.charset.StandardCharsets;

/** Devuelve un documento para verlo en el navegador. */
final class Descargas {

    private Descargas() { }

    static ResponseEntity<byte[]> ver(Documento d) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(d.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(d.getNombreArchivo(), StandardCharsets.UTF_8).build().toString())
                .body(d.getDatos());
    }
}
