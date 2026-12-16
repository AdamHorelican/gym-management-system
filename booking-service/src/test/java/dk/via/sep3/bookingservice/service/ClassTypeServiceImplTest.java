package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.ClassTypeDTO;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.bookingservice.exception.RuleViolationException;
import dk.via.sep3.bookingservice.model.FitnessClass;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// White-box tests of ClassTypeServiceImpl: creating, renaming and deactivating class types.
// The tests are ordered with ZOMB+E: Zero, One, Many, Boundary, Exception.
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ClassTypeServiceImplTest extends ServiceTestBase {

  // ---------- Zero ----------

  @Test
  @Order(1)
  void withoutClassTypesTheListIsEmpty() {
    classTypeRepository.deleteAll();

    assertThat(classTypeService.getAllClassTypes()).isEmpty();
  }

  // ---------- One ----------

  @Test
  @Order(10)
  void adminCreatesAnActiveClassType() {
    ClassTypeDTO spinning = classTypeService.addClassType(new ClassTypeDTO(null, " Spinning ", "Indoor cycling", null));

    assertThat(spinning.id()).isNotNull();
    assertThat(spinning.name()).isEqualTo("Spinning");
    assertThat(spinning.active()).isTrue();
  }

  // ---------- Many ----------

  @Test
  @Order(20)
  void allClassTypesAreListedByName() {
    classTypeService.addClassType(new ClassTypeDTO(null, "Strength", "", null));
    classTypeService.addClassType(new ClassTypeDTO(null, "Spinning", "", null));

    assertThat(classTypeService.getAllClassTypes()).extracting(ClassTypeDTO::name)
        .containsExactly("Spinning", "Strength", "Yoga");
  }

  @Test
  @Order(21)
  void deactivatingAClassTypeKeepsItsScheduledClasses() {
    int yogaClass = newClass(day.atTime(10, 0), 10);

    ClassTypeDTO updated = classTypeService.updateClassType(yoga.getClassTypeId(),
        new ClassTypeDTO(null, "Yoga", "Breathing and balance", false));

    assertThat(updated.active()).isFalse();
    assertThat(fitnessClassService.getClassById(yogaClass).status()).isEqualTo(FitnessClass.SCHEDULED);
  }

  // ---------- Boundary ----------

  @Test
  @Order(30)
  void classTypeCanKeepItsOwnNameWhenEdited() {
    ClassTypeDTO updated = classTypeService.updateClassType(yoga.getClassTypeId(),
        new ClassTypeDTO(null, "YOGA", "New description", null));

    assertThat(updated.name()).isEqualTo("YOGA");
    assertThat(updated.active()).isTrue();                     // no active value given: it stays active
  }

  // ---------- Exception ----------

  @Test
  @Order(40)
  void emptyNameIsRefused() {
    assertThatThrownBy(() -> classTypeService.addClassType(new ClassTypeDTO(null, "  ", "", null)))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("Give the class type a name.");
  }

  @Test
  @Order(41)
  void duplicateNameIsRefusedInAnyCase() {
    assertThatThrownBy(() -> classTypeService.addClassType(new ClassTypeDTO(null, "yoga", "", null)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("A class type called yoga already exists.");
  }
}
