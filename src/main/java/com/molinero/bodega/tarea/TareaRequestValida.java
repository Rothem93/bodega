package com.molinero.bodega.tarea;

import com.molinero.bodega.tarea.application.TareaRequestValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Comprueba en una {@link TareaRequest} los campos que exige su {@link TipoTarea}: barrica para las tareas sobre
 * barrica y los datos completos del embotellado. Cada campo que falta se informa como error de ese campo.
 */
@Documented
@Constraint(validatedBy = TareaRequestValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface TareaRequestValida {

    String message() default "La tarea no tiene los datos que requiere su tipo";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
