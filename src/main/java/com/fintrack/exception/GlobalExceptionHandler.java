package com.fintrack.exception;

import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.slf4j.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOG=LoggerFactory.getLogger(GlobalExceptionHandler.class);
    @ExceptionHandler(ConflictException.class) @ResponseStatus(HttpStatus.CONFLICT)
    ModelAndView conflict(ConflictException error) {return page(error.getMessage(),409);}
    @ExceptionHandler(DataIntegrityViolationException.class) @ResponseStatus(HttpStatus.CONFLICT)
    ModelAndView databaseConflict() {return page("This change conflicts with existing data. Review the record and try again.",409);}
    @ExceptionHandler(NotFoundException.class) @ResponseStatus(HttpStatus.NOT_FOUND)
    ModelAndView missing() {return page("The requested record could not be found.",404);}
    @ExceptionHandler(ForbiddenException.class) @ResponseStatus(HttpStatus.FORBIDDEN)
    ModelAndView forbidden() {return page("You do not have access to this record.",403);}
    @ExceptionHandler(BindException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
    ModelAndView validation(BindException error) {
        ModelAndView view=page("Check the form values and try again.",400);
        view.addObject("validationErrors",error.getAllErrors().stream().map(e->e.getDefaultMessage()).toList());
        return view;
    }
    @ExceptionHandler(ConstraintViolationException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
    ModelAndView serviceValidation() {return page("Check required fields, amount precision and date limits.",400);}
    @ExceptionHandler({IllegalArgumentException.class,org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
            org.springframework.web.bind.MissingServletRequestParameterException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ModelAndView invalid() {return page("Check the selected category, dates and amounts, then try again.",400);}
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class) @ResponseStatus(HttpStatus.NOT_FOUND)
    ModelAndView routeMissing() {return page("That page could not be found.",404);}
    @ExceptionHandler(Exception.class) @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    ModelAndView unexpected(Exception error) {
        LOG.error("Request failed with {}",error.getClass().getSimpleName());
        return page("An unexpected error occurred. Please try again.",500);
    }
    private ModelAndView page(String message,int status) {
        ModelAndView view=new ModelAndView("error");
        view.addObject("message",message);
        view.addObject("status",status);
        return view;
    }
}
