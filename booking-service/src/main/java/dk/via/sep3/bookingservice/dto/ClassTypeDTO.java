package dk.via.sep3.bookingservice.dto;

// a class type, for example Yoga (active may be left out: a new class type is active, an edit keeps it)
public record ClassTypeDTO(Integer id, String name, String description, Boolean active) {
}
