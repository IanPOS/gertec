package br.com.ianpos.gertec;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada da aplicacao gertec.
 *
 * Profiles disponiveis:
 *   dev          — MockTerminalDisplay + StubProductRepository (sem lib nativa)
 *   prod         — GertecTerminalDisplay + StubProductRepository (terminal fisico)
 *   prod,sankhya — GertecTerminalDisplay + SankhyaProductRepository (producao completa)
 */
@SpringBootApplication
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
