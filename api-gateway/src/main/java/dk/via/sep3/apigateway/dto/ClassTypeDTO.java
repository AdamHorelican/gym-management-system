package dk.via.sep3.apigateway.dto;

// active can be left out when editing, then it is not changed
public record ClassTypeDTO(Integer id, String name, String description, Boolean active) {
}
