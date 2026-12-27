package com.scrumteam.ewallet.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Fournit le chemin courant, pour marquer la page active dans le menu. */
@ControllerAdvice(annotations = Controller.class)
public class NavigationAdvice {

    @ModelAttribute("chemin")
    public String chemin(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
