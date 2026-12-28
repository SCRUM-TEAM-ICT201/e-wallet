package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.service.report.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

/** Synthèses journalières et mensuelles (FR-10). */
@Controller
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/admin/rapports")
    public String afficherRapport(
            @RequestParam(defaultValue = "jour") String periode,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {

        LocalDate jour = date == null ? LocalDate.now() : date;
        boolean mensuel = "mois".equals(periode);
        LocalDate debut = mensuel ? jour.withDayOfMonth(1) : jour;
        LocalDate fin = mensuel ? jour.withDayOfMonth(jour.lengthOfMonth()) : jour;

        model.addAttribute("rapport", reportService.genererRapport(debut, fin));
        model.addAttribute("periode", mensuel ? "mois" : "jour");
        model.addAttribute("date", jour);
        model.addAttribute("precedent", mensuel ? jour.minusMonths(1) : jour.minusDays(1));
        model.addAttribute("suivant", mensuel ? jour.plusMonths(1) : jour.plusDays(1));
        return "admin/rapports";
    }
}
