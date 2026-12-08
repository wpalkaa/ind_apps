package pl.edu.ug.cmms.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import pl.edu.ug.cmms.domain.WorkOrder.Priority;
import pl.edu.ug.cmms.domain.WorkOrder.WorkOrderType;
import pl.edu.ug.cmms.web.WorkOrderController.NewWorkOrder;

class CriticalPriorityOnlyForBreakdownTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    void nullRequestIsValidInConstraintValidator() {
        var constraintValidator = new CriticalPriorityOnlyForBreakdown.Validator();
        assertThat(constraintValidator.isValid(null, null)).isTrue();
    }

    @Test
    void nullTypeWithCriticalPriorityDoesNotTriggerClassLevelViolation() {
        NewWorkOrder request = new NewWorkOrder("M-01", null, Priority.CRITICAL);

        Set<ConstraintViolation<NewWorkOrder>> violations = validator.validate(request);

        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactly("type");
    }

    @Test
    void nonCriticalPriorityIsAllowedForNonBreakdown() {
        for (WorkOrderType type : new WorkOrderType[] { WorkOrderType.PREVENTIVE, WorkOrderType.INSPECTION }) {
            for (Priority priority : new Priority[] { Priority.LOW, Priority.NORMAL, Priority.HIGH }) {
                NewWorkOrder request = new NewWorkOrder("M-01", type, priority);
                assertThat(validator.validate(request)).isEmpty();
            }
        }
    }

    @Test
    void criticalPriorityIsAllowedForBreakdown() {
        NewWorkOrder request = new NewWorkOrder("M-01", WorkOrderType.BREAKDOWN, Priority.CRITICAL);

        Set<ConstraintViolation<NewWorkOrder>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    @Test
    void criticalPriorityIsRejectedForNonBreakdownOnPriorityProperty() {
        for (WorkOrderType type : new WorkOrderType[] { WorkOrderType.PREVENTIVE, WorkOrderType.INSPECTION }) {
            NewWorkOrder request = new NewWorkOrder("M-01", type, Priority.CRITICAL);

            Set<ConstraintViolation<NewWorkOrder>> violations = validator.validate(request);

            assertThat(violations).hasSize(1);
            ConstraintViolation<NewWorkOrder> violation = violations.iterator().next();
            assertThat(violation.getPropertyPath().toString()).isEqualTo("priority");
            assertThat(violation.getMessage()).isEqualTo("CRITICAL priority is allowed only for BREAKDOWN");
        }
    }
}
