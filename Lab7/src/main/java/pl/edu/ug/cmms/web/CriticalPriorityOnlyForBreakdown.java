package pl.edu.ug.cmms.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import pl.edu.ug.cmms.domain.WorkOrder;
import pl.edu.ug.cmms.web.WorkOrderController.NewWorkOrder;

@Target(ElementType.TYPE) // definiuje gdzie można postawić
@Retention(RetentionPolicy.RUNTIME) // jak długo ma istnieć - RUNTIME - podczas działania aplikacji
// mówi że to walidator i wskazuje klasę (Validator) która ma kod do sprawdzania
@Constraint(validatedBy = CriticalPriorityOnlyForBreakdown.Validator.class) 
public @interface CriticalPriorityOnlyForBreakdown {

    // domyślny komunikat błędu gdy reguła zostanie złamana
    String message() default "CRITICAL priority is allowed only for BREAKDOWN";

    // pozwala wybrać kiedy reguła ma działać
    Class<?>[] groups() default {};

    // pozwala doczepić do błędu dodatkową etykietę
    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<CriticalPriorityOnlyForBreakdown, NewWorkOrder> {

        @Override
        public boolean isValid(NewWorkOrder request, ConstraintValidatorContext context) {
            if (request == null
                    || request.type() == null
                    || request.priority() != WorkOrder.Priority.CRITICAL
                    || request.type() == WorkOrder.WorkOrderType.BREAKDOWN) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("priority")
                    .addConstraintViolation();
            return false;
        }
    }
}
