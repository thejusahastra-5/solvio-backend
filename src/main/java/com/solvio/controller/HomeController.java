package com.solvio.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping("/api/home")
    public String home() {
        return "SOLVIO - Every Need, One Platform.";
    }

    @GetMapping("/healthz")
    public String health() {
        return "OK";
    }
}