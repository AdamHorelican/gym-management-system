package dk.via.sep3.bookingservice.repository;

import dk.via.sep3.bookingservice.model.ClassType;
import org.springframework.data.jpa.repository.JpaRepository;

// class types (table class_type)
public interface ClassTypeRepository extends JpaRepository<ClassType, Integer> {

  // SELECT * FROM class_type WHERE upper(name) = upper(?)  (null if there is none)
  ClassType findByNameIgnoreCase(String name);
}
