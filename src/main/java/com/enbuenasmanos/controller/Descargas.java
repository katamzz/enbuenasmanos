package com.enbuenasmanos.controller;

import com.enbuenasmanos.model.Documento;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Envía al navegador el archivo de un documento (PDF o imagen) para verlo.
 * Escribe directamente en la respuesta HTTP del servlet: no es un API, es la misma
 * página pidiendo un archivo al servidor (cliente-servidor).
 */
final class Descargas {

    private Descargas() { }

    static void ver(Documento d, HttpServletResponse respuesta) throws IOException {
        String nombre = URLEncoder.encode(d.getNombreArchivo(), StandardCharsets.UTF_8).replace("+", "%20");
        respuesta.setContentType(d.getContentType());
        respuesta.setHeader("Content-Disposition", "inline; filename*=UTF-8''" + nombre);
        respuesta.setContentLength(d.getDatos().length);
        respuesta.getOutputStream().write(d.getDatos());
        respuesta.flushBuffer();
    }
}
