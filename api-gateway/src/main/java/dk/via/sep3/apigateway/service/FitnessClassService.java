package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.dto.FitnessClassDTO;
import dk.via.sep3.apigateway.dto.ParticipantsDTO;
import dk.via.sep3.apigateway.dto.SaveFitnessClassDTO;
import dk.via.sep3.apigateway.security.CurrentUser;

import java.time.LocalDate;
import java.util.List;

public interface FitnessClassService {
  // classes between two dates; the filters can be null; for a member each class gets myStatus
  List<FitnessClassDTO> getClasses(LocalDate from, LocalDate to, Integer classTypeId, Integer trainerId,
      String status, CurrentUser user);

  FitnessClassDTO getClass(int id, CurrentUser user);

  List<FitnessClassDTO> getClassesOfTrainer(int trainerId);

  FitnessClassDTO addClass(SaveFitnessClassDTO fitnessClass, CurrentUser user);

  FitnessClassDTO updateClass(int id, SaveFitnessClassDTO fitnessClass, CurrentUser user);

  FitnessClassDTO cancelClass(int id, CurrentUser user);

  // a trainer only for their own classes, an admin for any class
  ParticipantsDTO getParticipants(int classId, CurrentUser user);
}
