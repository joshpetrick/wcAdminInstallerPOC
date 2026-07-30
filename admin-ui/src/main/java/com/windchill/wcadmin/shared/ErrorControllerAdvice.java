package com.windchill.wcadmin.shared;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.MDC;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class ErrorControllerAdvice {
    @ExceptionHandler({IllegalArgumentException.class})
    ModelAndView bad(Exception e) {
        return view("error/400", e.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ModelAndView conflict() {
        return view("error/409", "This record changed. Refresh and try again.");
    }

    private ModelAndView view(String n, String m) {
        var v = new ModelAndView(n);
        v.addObject("message", m);
        v.addObject("correlationId", MDC.get("correlationId"));
        return v;
    }
}
